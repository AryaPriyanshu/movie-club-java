package com.movieclub.api.notification;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(nullable = false, length = 40) private String type;
    @Column(nullable = false, length = 180) private String title;
    @Column(nullable = false, length = 600) private String body;
    @Column(length = 500) private String href;
    @Column(name = "read_at") private Instant readAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    protected Notification() {}
    public Notification(Long userId,String type,String title,String body,String href){this.userId=userId;this.type=type;this.title=title;this.body=body;this.href=href;}
    public Long getId(){return id;} public Long getUserId(){return userId;} public String getType(){return type;} public String getTitle(){return title;} public String getBody(){return body;} public String getHref(){return href;} public Instant getReadAt(){return readAt;} public Instant getCreatedAt(){return createdAt;}
    public void markRead(){if(readAt==null)readAt=Instant.now();}
}
