package com.movieclub.api.club.watchroom;

import com.movieclub.api.auth.UserRepository;
import com.movieclub.api.auth.SessionCookieService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;
import java.util.Map;

@Component
public class WatchRoomHandshakeInterceptor implements HandshakeInterceptor {
    private final JwtDecoder jwtDecoder;
    private final UserRepository users;
    private final WatchRoomService rooms;
    private final SessionCookieService sessionCookies;

    public WatchRoomHandshakeInterceptor(JwtDecoder jwtDecoder,UserRepository users,WatchRoomService rooms,
                                         SessionCookieService sessionCookies){
        this.jwtDecoder=jwtDecoder;this.users=users;this.rooms=rooms;this.sessionCookies=sessionCookies;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String,Object> attributes){
        try{
            MultiValueMap<String,String> q= UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams();
            String token=tokenFromCookies(request);
            String club=q.getFirst("clubId");
            String watchNight=q.getFirst("watchNightId");
            if(token==null||club==null||watchNight==null)return false;
            Jwt jwt=jwtDecoder.decode(token);
            Long userId=Long.valueOf(jwt.getSubject());
            Long clubId=Long.valueOf(club);
            Long watchNightId=Long.valueOf(watchNight);
            rooms.requireRoomAccess(clubId,watchNightId,userId);
            String username=users.findById(userId).map(u->u.getUsername()).orElse("Member");
            attributes.put("userId",userId);
            attributes.put("clubId",clubId);
            attributes.put("watchNightId",watchNightId);
            attributes.put("username",username);
            return true;
        }catch(Exception e){return false;}
    }

    private String tokenFromCookies(ServerHttpRequest request) {
        for (String header : request.getHeaders().getOrEmpty(HttpHeaders.COOKIE)) {
            for (String part : header.split(";")) {
                String[] pair = part.trim().split("=", 2);
                if (pair.length == 2 && sessionCookies.cookieName().equals(pair[0])) return pair[1];
            }
        }
        return null;
    }

    @Override public void afterHandshake(ServerHttpRequest request,ServerHttpResponse response,WebSocketHandler wsHandler,Exception exception){}
}
