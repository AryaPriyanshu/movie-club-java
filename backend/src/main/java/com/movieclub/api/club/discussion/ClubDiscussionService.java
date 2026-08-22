package com.movieclub.api.club.discussion;

import com.movieclub.api.ai.GeminiService;
import com.movieclub.api.auth.User;
import com.movieclub.api.auth.UserRepository;
import com.movieclub.api.club.Club;
import com.movieclub.api.club.ClubMemberRepository;
import com.movieclub.api.club.ClubRepository;
import com.movieclub.api.moderation.ContentModerationService;
import com.movieclub.api.notification.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ClubDiscussionService {
    private final ClubRepository clubRepository;
    private final ClubMemberRepository memberRepository;
    private final ClubPostRepository postRepository;
    private final ClubCommentRepository commentRepository;
    private final UserRepository userRepository;
    private final ContentModerationService moderationService;
    private final GeminiService geminiService;
    private final NotificationService notifications;

    public ClubDiscussionService(ClubRepository clubRepository, ClubMemberRepository memberRepository,
                                 ClubPostRepository postRepository, ClubCommentRepository commentRepository,
                                 UserRepository userRepository, ContentModerationService moderationService,
                                 GeminiService geminiService, NotificationService notifications) {
        this.clubRepository = clubRepository; this.memberRepository = memberRepository;
        this.postRepository = postRepository; this.commentRepository = commentRepository;
        this.userRepository = userRepository; this.moderationService = moderationService; this.geminiService = geminiService; this.notifications = notifications;
    }

    public List<PostResponse> listPosts(Long clubId, Long viewerId) {
        requireCanView(clubId, viewerId);
        return postRepository.findByClubIdOrderByCreatedAtDesc(clubId).stream().map(this::toPostResponse).toList();
    }

    @Transactional
    public PostResponse createPost(Long userId, Long clubId, CreatePostRequest request) {
        ensureClubExists(clubId); ensureMember(clubId, userId);
        String title = clean(request.title()); String body = clean(request.body()); validatePost(title, body);
        moderationService.requireAllowed(title + "\n" + body);
        return toPostResponse(postRepository.save(new ClubPost(clubId, userId, title, body, request.spoiler())));
    }

    @Transactional
    public PostResponse updatePost(Long userId, Long clubId, Long postId, UpdatePostRequest request) {
        ensureMember(clubId, userId);
        ClubPost post = findPostInClub(clubId, postId);
        if (!post.getUserId().equals(userId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the discussion author can edit it");
        String title = clean(request.title()); String body = clean(request.body()); validatePost(title, body);
        moderationService.requireAllowed(title + "\n" + body);
        post.update(title, body, request.spoiler());
        return toPostResponse(postRepository.save(post));
    }

    @Transactional
    public void deletePost(Long userId, Long clubId, Long postId) {
        ClubPost post = findPostInClub(clubId, postId);
        Club club = findClub(clubId);
        if (!post.getUserId().equals(userId) && !club.getCreatedBy().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the author or club owner can delete this discussion");
        }
        postRepository.delete(post);
    }

    public List<CommentResponse> listComments(Long clubId, Long postId, Long viewerId) {
        requireCanView(clubId, viewerId);
        findPostInClub(clubId, postId);
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId).stream().map(this::toCommentResponse).toList();
    }

    @Transactional
    public CommentResponse createComment(Long userId, Long clubId, Long postId, CreateCommentRequest request) {
        ensureMember(clubId, userId);
        ClubPost post = findPostInClub(clubId, postId);
        String body = clean(request.body()); validateComment(body); moderationService.requireAllowed(body);
        CommentResponse saved = toCommentResponse(commentRepository.save(new ClubComment(postId, userId, body)));
        if (!post.getUserId().equals(userId)) {
            Club club = findClub(clubId);
            String replier = findUser(userId).getUsername();
            notifications.notifyUser(post.getUserId(), "DISCUSSION_REPLY", replier + " replied to your discussion", post.getTitle(), "/clubs/" + club.getSlug());
        }
        return saved;
    }

    @Transactional
    public CommentResponse updateComment(Long userId, Long clubId, Long postId, Long commentId, UpdateCommentRequest request) {
        ensureMember(clubId, userId); findPostInClub(clubId, postId);
        ClubComment comment = findComment(postId, commentId);
        if (!comment.getUserId().equals(userId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the comment author can edit it");
        String body = clean(request.body()); validateComment(body); moderationService.requireAllowed(body);
        comment.update(body);
        return toCommentResponse(commentRepository.save(comment));
    }

    @Transactional
    public void deleteComment(Long userId, Long clubId, Long postId, Long commentId) {
        findPostInClub(clubId, postId);
        ClubComment comment = findComment(postId, commentId);
        Club club = findClub(clubId);
        if (!comment.getUserId().equals(userId) && !club.getCreatedBy().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the author or club owner can delete this comment");
        }
        commentRepository.delete(comment);
    }

    public String summarize(Long userId, Long clubId, Long postId) {
        ensureMember(clubId, userId);
        ClubPost post = findPostInClub(clubId, postId);
        List<String> comments = commentRepository.findByPostIdOrderByCreatedAtAsc(postId).stream().map(ClubComment::getBody).toList();
        return geminiService.summarizeDiscussion(post.getTitle(), post.getBody(), comments);
    }

    private void validatePost(String title, String body) {
        if (title.length() < 3 || title.length() > 180) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Post title must be between 3 and 180 characters");
        if (body.length() < 2 || body.length() > 10000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Post body must be between 2 and 10000 characters");
    }
    private void validateComment(String body) {
        if (body.isBlank() || body.length() > 4000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment must be between 1 and 4000 characters");
    }
    private String clean(String value) { return value == null ? "" : value.trim(); }
    private void requireCanView(Long clubId, Long userId) {
        Club club = findClub(clubId);
        if (Club.VISIBILITY_PUBLIC.equals(club.getVisibility())) return;
        if (userId != null && memberRepository.existsByClubIdAndUserId(clubId, userId)) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This club is private and invite-only");
    }
    private void ensureClubExists(Long clubId) { if (!clubRepository.existsById(clubId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found"); }
    private void ensureMember(Long clubId, Long userId) { ensureClubExists(clubId); if (!memberRepository.existsByClubIdAndUserId(clubId, userId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Join this club before participating in discussions"); }
    private Club findClub(Long clubId) { return clubRepository.findById(clubId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Club not found")); }
    private ClubPost findPostInClub(Long clubId, Long postId) { ClubPost post = postRepository.findById(postId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Discussion not found")); if (!post.getClubId().equals(clubId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Discussion not found"); return post; }
    private ClubComment findComment(Long postId, Long commentId) { ClubComment comment = commentRepository.findById(commentId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found")); if (!comment.getPostId().equals(postId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comment not found"); return comment; }
    private User findUser(Long userId) { return userRepository.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")); }
    private PostResponse toPostResponse(ClubPost post) { User author = findUser(post.getUserId()); return new PostResponse(post.getId(), post.getClubId(), author.getId(), author.getUsername(), post.getTitle(), post.getBody(), post.isSpoiler(), commentRepository.countByPostId(post.getId()), post.getCreatedAt(), post.getUpdatedAt()); }
    private CommentResponse toCommentResponse(ClubComment comment) { User author = findUser(comment.getUserId()); return new CommentResponse(comment.getId(), comment.getPostId(), author.getId(), author.getUsername(), comment.getBody(), comment.getCreatedAt(), comment.getUpdatedAt()); }
}
