package com.movieclub.api.club.watchnight;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "club_watch_nights")
public class ClubWatchNight {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "club_id", nullable = false) private Long clubId;
    @Column(name = "nomination_id", nullable = false) private Long nominationId;
    @Column(name = "scheduled_for", nullable = false) private Instant scheduledFor;
    @Column(name = "created_by", nullable = false) private Long createdBy;
    @Column(nullable = false, length = 20) private String status = "SCHEDULED";
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();
    @Column(name = "updated_at", nullable = false) private Instant updatedAt = Instant.now();
    @Column(name = "completed_at") private Instant completedAt;
    @Column(name = "reminder_sent_at") private Instant reminderSentAt;
    @Column(name = "live_started_at") private Instant liveStartedAt;

    protected ClubWatchNight() {}
    public ClubWatchNight(Long clubId, Long nominationId, Instant scheduledFor, Long createdBy) {
        this.clubId=clubId; this.nominationId=nominationId; this.scheduledFor=scheduledFor; this.createdBy=createdBy;
    }

    public Long getId(){return id;} public Long getClubId(){return clubId;} public Long getNominationId(){return nominationId;}
    public Instant getScheduledFor(){return scheduledFor;} public Long getCreatedBy(){return createdBy;} public String getStatus(){return status;}
    public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;} public Instant getCompletedAt(){return completedAt;}
    public Instant getReminderSentAt(){return reminderSentAt;} public Instant getLiveStartedAt(){return liveStartedAt;}
    public void markReminderSent(){this.reminderSentAt=Instant.now();this.updatedAt=this.reminderSentAt;}
    public void markLive(){if(!"SCHEDULED".equals(status))return;this.status="LIVE";this.liveStartedAt=Instant.now();this.updatedAt=this.liveStartedAt;}
    public void complete(){this.status="COMPLETED";this.completedAt=Instant.now();this.updatedAt=this.completedAt;}
    public void cancel(){this.status="CANCELLED";this.updatedAt=Instant.now();}
}
