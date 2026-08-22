package com.movieclub.api.notification;

import com.movieclub.api.club.ClubMemberRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository repository;
    private final ClubMemberRepository members;
    public NotificationService(NotificationRepository repository, ClubMemberRepository members){this.repository=repository;this.members=members;}

    public void notifyUser(Long userId,String type,String title,String body,String href){
        if(userId!=null) repository.save(new Notification(userId,type,trim(title,180),trim(body,600),trimNullable(href,500)));
    }
    public void notifyClub(Long clubId,Long actorId,String type,String title,String body,String href){
        members.findByClubIdOrderByJoinedAtAsc(clubId).stream().map(m->m.getUserId()).filter(id->actorId==null||!id.equals(actorId)).distinct()
                .forEach(id->notifyUser(id,type,title,body,href));
    }
    public List<NotificationResponse> list(Long userId){return repository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream().map(NotificationResponse::from).toList();}
    public long unread(Long userId){return repository.countByUserIdAndReadAtIsNull(userId);}
    @Transactional public void markRead(Long userId,Long id){Notification n=repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Notification not found"));if(!n.getUserId().equals(userId))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Notification not found");n.markRead();repository.save(n);}
    @Transactional public void markAllRead(Long userId){repository.findByUserIdAndReadAtIsNull(userId).forEach(n->{n.markRead();repository.save(n);});}
    private String trim(String s,int max){String v=s==null?"":s.trim();return v.length()>max?v.substring(0,max):v;}
    private String trimNullable(String s,int max){if(s==null)return null;return trim(s,max);}
}
