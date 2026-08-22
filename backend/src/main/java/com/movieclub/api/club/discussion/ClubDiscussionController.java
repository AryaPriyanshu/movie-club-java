package com.movieclub.api.club.discussion;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/clubs/{clubId}/posts")
public class ClubDiscussionController {
    private final ClubDiscussionService service;
    public ClubDiscussionController(ClubDiscussionService service) { this.service = service; }
    private Long uid(Jwt jwt){return Long.valueOf(jwt.getSubject());}
    private Long optionalUid(Jwt jwt){return jwt==null?null:uid(jwt);}

    @GetMapping
    public List<PostResponse> posts(@PathVariable Long clubId,@AuthenticationPrincipal Jwt jwt) { return service.listPosts(clubId,optionalUid(jwt)); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public PostResponse createPost(@AuthenticationPrincipal Jwt jwt, @PathVariable Long clubId, @RequestBody CreatePostRequest request) {
        return service.createPost(uid(jwt), clubId, request);
    }

    @PutMapping("/{postId}")
    public PostResponse updatePost(@AuthenticationPrincipal Jwt jwt, @PathVariable Long clubId,
                                   @PathVariable Long postId, @RequestBody UpdatePostRequest request) {
        return service.updatePost(uid(jwt), clubId, postId, request);
    }

    @DeleteMapping("/{postId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePost(@AuthenticationPrincipal Jwt jwt, @PathVariable Long clubId, @PathVariable Long postId) {
        service.deletePost(uid(jwt), clubId, postId);
    }

    @GetMapping("/{postId}/comments")
    public List<CommentResponse> comments(@PathVariable Long clubId, @PathVariable Long postId,@AuthenticationPrincipal Jwt jwt) {
        return service.listComments(clubId, postId, optionalUid(jwt));
    }

    @PostMapping("/{postId}/comments") @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse createComment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long clubId,
                                         @PathVariable Long postId, @RequestBody CreateCommentRequest request) {
        return service.createComment(uid(jwt), clubId, postId, request);
    }

    @PutMapping("/{postId}/comments/{commentId}")
    public CommentResponse updateComment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long clubId,
                                         @PathVariable Long postId, @PathVariable Long commentId,
                                         @RequestBody UpdateCommentRequest request) {
        return service.updateComment(uid(jwt), clubId, postId, commentId, request);
    }

    @DeleteMapping("/{postId}/comments/{commentId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long clubId,
                              @PathVariable Long postId, @PathVariable Long commentId) {
        service.deleteComment(uid(jwt), clubId, postId, commentId);
    }

    @PostMapping("/{postId}/ai-summary")
    public Map<String, String> summarize(@AuthenticationPrincipal Jwt jwt, @PathVariable Long clubId, @PathVariable Long postId) {
        return Map.of("summary", service.summarize(uid(jwt), clubId, postId));
    }
}
