package com.movieclub.api.club.watchnight;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="club_watch_night_ratings", uniqueConstraints=@UniqueConstraint(name="uk_watch_night_rating_user",columnNames={"watch_night_id","user_id"}))
public class ClubWatchNightRating {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="watch_night_id",nullable=false) private Long watchNightId;
    @Column(name="user_id",nullable=false) private Long userId;
    @Column(nullable=false) private int rating;
    @Column(length=20) private String reaction;
    @Column(name="created_at",nullable=false) private Instant createdAt=Instant.now();
    @Column(name="updated_at",nullable=false) private Instant updatedAt=Instant.now();
    protected ClubWatchNightRating(){}
    public ClubWatchNightRating(Long watchNightId,Long userId,int rating,String reaction){this.watchNightId=watchNightId;this.userId=userId;this.rating=rating;this.reaction=reaction;}
    public void update(int rating,String reaction){this.rating=rating;this.reaction=reaction;this.updatedAt=Instant.now();}
    public Long getId(){return id;} public Long getWatchNightId(){return watchNightId;} public Long getUserId(){return userId;} public int getRating(){return rating;} public String getReaction(){return reaction;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
