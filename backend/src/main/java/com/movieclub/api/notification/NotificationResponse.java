package com.movieclub.api.notification;

import java.time.Instant;

public record NotificationResponse(Long id,String type,String title,String body,String href,boolean read,Instant createdAt) {
    public static NotificationResponse from(Notification n){return new NotificationResponse(n.getId(),n.getType(),n.getTitle(),n.getBody(),n.getHref(),n.getReadAt()!=null,n.getCreatedAt());}
}
