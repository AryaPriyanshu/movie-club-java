package com.movieclub.api.club;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "clubs")
public class Club {
    public static final String VISIBILITY_PUBLIC = "PUBLIC";
    public static final String VISIBILITY_INVITE_ONLY = "INVITE_ONLY";
    public static final String ROOM_MEMBERS = "MEMBERS";
    public static final String ROOM_INVITE_ONLY = "INVITE_ONLY";

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String name;
    @Column(nullable = false, unique = true, length = 120)
    private String slug;
    @Column(nullable = false, length = 1000)
    private String description;
    @Column(name = "created_by", nullable = false)
    private Long createdBy;
    @Column(nullable = false, length = 20)
    private String visibility = VISIBILITY_PUBLIC;
    @Column(name = "watch_room_access", nullable = false, length = 20)
    private String watchRoomAccess = ROOM_MEMBERS;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Club() {}

    public Club(String name, String slug, String description, Long createdBy, String visibility, String watchRoomAccess) {
        this.name = name;
        this.slug = slug;
        this.description = description;
        this.createdBy = createdBy;
        this.visibility = visibility;
        this.watchRoomAccess = watchRoomAccess;
    }

    public void update(String name, String description, String visibility, String watchRoomAccess) {
        this.name = name;
        this.description = description;
        this.visibility = visibility;
        this.watchRoomAccess = watchRoomAccess;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getDescription() { return description; }
    public Long getCreatedBy() { return createdBy; }
    public String getVisibility() { return visibility; }
    public String getWatchRoomAccess() { return watchRoomAccess; }
    public Instant getCreatedAt() { return createdAt; }
}
