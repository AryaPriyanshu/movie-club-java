package com.movieclub.api.club.watchroom;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class WatchRoomWebSocketHandler extends TextWebSocketHandler {
    private final ObjectMapper mapper;
    private final WatchRoomService service;
    private final Map<Long,Set<WebSocketSession>> rooms=new ConcurrentHashMap<>();
    private final Map<String,Map<String,Boolean>> mediaStates=new ConcurrentHashMap<>();
    private final Set<Long> closingRooms=ConcurrentHashMap.newKeySet();

    public WatchRoomWebSocketHandler(ObjectMapper mapper,WatchRoomService service){this.mapper=mapper;this.service=service;}

    @Override public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long room=attrLong(session,"watchNightId");
        Long club=attrLong(session,"clubId");
        service.requireRoomAccess(club,room,attrLong(session,"userId"));
        rooms.computeIfAbsent(room,k->ConcurrentHashMap.newKeySet()).add(session);
        mediaStates.put(session.getId(),Map.of("mic",false,"camera",false,"sharing",false));
        sendMembers(room);
        broadcast(room,Map.of("type","system","body",attrString(session,"username")+" joined the room","createdAt",Instant.now().toString()));
    }

    @Override protected void handleTextMessage(WebSocketSession session,TextMessage message) throws Exception {
        JsonNode json=mapper.readTree(message.getPayload());
        String type=json.path("type").asText("");
        Long room=attrLong(session,"watchNightId");
        Long club=attrLong(session,"clubId");
        Long actor=attrLong(session,"userId");

        try {
            service.requireRoomAccess(club, room, actor);
        } catch (Exception e) {
            try { send(session, Map.of("type","removed","message",messageOf(e))); } catch (Exception ignored) {}
            try { session.close(CloseStatus.POLICY_VIOLATION.withReason("Room access changed")); } catch (Exception ignored) {}
            return;
        }

        if("chat".equals(type)){
            try{
                var saved=service.save(club,room,actor,json.path("body").asText(""));
                broadcast(room,Map.of("type","chat","id",saved.id(),"userId",saved.userId(),"username",saved.username(),"body",saved.body(),"createdAt",saved.createdAt().toString()));
            }catch(Exception e){send(session,Map.of("type","error","message",messageOf(e)));}
            return;
        }

        if("media".equals(type)){
            mediaStates.put(session.getId(),Map.of(
                    "mic",json.path("mic").asBoolean(false),
                    "camera",json.path("camera").asBoolean(false),
                    "sharing",json.path("sharing").asBoolean(false)));
            sendMembers(room);
            return;
        }

        if(Set.of("offer","answer","ice").contains(type)){
            String target=json.path("target").asText(""); if(target.isBlank())return;
            Map<String,Object> payload=new LinkedHashMap<>();
            payload.put("type",type);payload.put("from",session.getId());payload.put("username",attrString(session,"username"));
            if(json.has("sdp")) payload.put("sdp",mapper.convertValue(json.get("sdp"),Object.class));
            if(json.has("candidate")) payload.put("candidate",mapper.convertValue(json.get("candidate"),Object.class));
            findSession(room,target).ifPresent(s->{try{send(s,payload);}catch(Exception ignored){}});
            return;
        }

        if(Set.of("kick","ban","promote","demote").contains(type)){
            Long targetUser=json.path("userId").canConvertToLong()?json.path("userId").asLong():null;
            if(targetUser==null){send(session,Map.of("type","error","message","Member could not be identified"));return;}
            try{
                String targetName=usernameFor(room,targetUser);
                if("kick".equals(type)) service.validateModerationTarget(club,actor,targetUser);
                if("ban".equals(type)) service.ban(club,room,actor,targetUser,json.path("reason").asText(""));
                if("promote".equals(type)) service.setModerator(club,actor,targetUser,true);
                if("demote".equals(type)) service.setModerator(club,actor,targetUser,false);
                if("kick".equals(type)||"ban".equals(type)) disconnectUser(room,targetUser,"ban".equals(type)?"You were banned from this Watch Night room.":"You were removed from this Watch Night room.");
                String action=switch(type){case "kick"->"removed";case "ban"->"banned";case "promote"->"made a moderator";default->"returned to member";};
                broadcast(room,Map.of("type","system","body",targetName+" was "+action+" by "+attrString(session,"username"),"createdAt",Instant.now().toString()));
                sendMembers(room);
            }catch(Exception e){send(session,Map.of("type","error","message",messageOf(e)));}
        }
    }

    @Override public void afterConnectionClosed(WebSocketSession session,CloseStatus status) throws Exception {
        Long room=attrLong(session,"watchNightId");
        mediaStates.remove(session.getId());
        Set<WebSocketSession> set=rooms.get(room);
        if(set!=null){set.remove(session);if(set.isEmpty())rooms.remove(room);}
        if(!closingRooms.contains(room)&&set!=null&&!set.isEmpty()){
            broadcast(room,Map.of("type","system","body",attrString(session,"username")+" left the room","createdAt",Instant.now().toString()));
        }
        if(!closingRooms.contains(room))sendMembers(room);
    }

    public void closeWatchNight(Long watchNightId,String reason){
        Set<WebSocketSession> current=rooms.get(watchNightId);
        if(current==null||current.isEmpty())return;
        closingRooms.add(watchNightId);
        List<WebSocketSession> sessions=new ArrayList<>(current);
        for(WebSocketSession s:sessions){
            try{send(s,Map.of("type","room-ended","message",reason==null?"This Watch Night has ended.":reason));}catch(Exception ignored){}
        }
        for(WebSocketSession s:sessions){
            mediaStates.remove(s.getId());
            try{if(s.isOpen())s.close(CloseStatus.NORMAL.withReason("Watch Night ended"));}catch(Exception ignored){}
        }
        rooms.remove(watchNightId);
        closingRooms.remove(watchNightId);
    }

    private void disconnectUser(Long room,Long userId,String reason) throws IOException {
        for(WebSocketSession s:new ArrayList<>(rooms.getOrDefault(room,Set.of()))) if(s.isOpen()&&Objects.equals(attrLong(s,"userId"),userId)){
            try{send(s,Map.of("type","removed","message",reason));}catch(Exception ignored){}
            try{s.close(CloseStatus.POLICY_VIOLATION.withReason("Room moderation"));}catch(Exception ignored){}
        }
    }

    private String usernameFor(Long room,Long userId){return rooms.getOrDefault(room,Set.of()).stream().filter(s->Objects.equals(attrLong(s,"userId"),userId)).map(s->attrString(s,"username")).findFirst().orElse("A member");}

    private void sendMembers(Long room) throws IOException {
        List<Map<String,Object>> members=rooms.getOrDefault(room,Set.of()).stream().filter(WebSocketSession::isOpen).map(s->{
            Long club=attrLong(s,"clubId");
            Map<String,Object> m=new LinkedHashMap<>();
            m.put("sessionId",s.getId());m.put("userId",attrLong(s,"userId"));m.put("username",attrString(s,"username"));m.put("role",service.roleFor(club,attrLong(s,"userId")));
            Map<String,Boolean> media=mediaStates.getOrDefault(s.getId(),Map.of("mic",false,"camera",false,"sharing",false));
            m.put("mic",media.getOrDefault("mic",false));m.put("camera",media.getOrDefault("camera",false));m.put("sharing",media.getOrDefault("sharing",false));
            return m;
        }).sorted(Comparator.comparing(m->roleRank(String.valueOf(m.get("role"))))).toList();
        for(WebSocketSession s:rooms.getOrDefault(room,Set.of())) if(s.isOpen()) send(s,Map.of("type","members","self",s.getId(),"members",members));
    }

    private int roleRank(String role){return "HOST".equals(role)?0:"MODERATOR".equals(role)?1:2;}
    private Optional<WebSocketSession> findSession(Long room,String id){return rooms.getOrDefault(room,Set.of()).stream().filter(s->s.getId().equals(id)&&s.isOpen()).findFirst();}
    private void broadcast(Long room,Object payload) throws IOException {for(WebSocketSession s:rooms.getOrDefault(room,Set.of()))if(s.isOpen())send(s,payload);}
    private void send(WebSocketSession s,Object payload) throws IOException {synchronized(s){if(s.isOpen())s.sendMessage(new TextMessage(mapper.writeValueAsString(payload)));}}
    private Long attrLong(WebSocketSession s,String k){return (Long)s.getAttributes().get(k);}
    private String attrString(WebSocketSession s,String k){return String.valueOf(s.getAttributes().get(k));}

    private String messageOf(Exception e){
        Throwable t=e;
        while(t.getCause()!=null)t=t.getCause();
        if(t instanceof ResponseStatusException rse && rse.getReason()!=null)return rse.getReason();
        String message=t.getMessage();
        if(message==null||message.isBlank())return "Action could not be completed";
        return message.replaceFirst("^\\d{3} [A-Z_]+ \\\"?","").replaceFirst("\\\"$","");
    }
}
