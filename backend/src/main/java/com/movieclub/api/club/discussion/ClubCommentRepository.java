package com.movieclub.api.club.discussion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClubCommentRepository extends JpaRepository<ClubComment, Long> {
    List<ClubComment> findByPostIdOrderByCreatedAtAsc(Long postId);
    long countByPostId(Long postId);
}
