"use client";

import { FormEvent, useEffect, useMemo, useRef, useState } from "react";
import MovieAutocomplete, {
  MovieSuggestion,
} from "../../../components/MovieAutocomplete";
import { useParams, useRouter } from "next/navigation";
import NotificationBell from "../../../components/NotificationBell";
import Image from "next/image";

type User = {
  id: number;
  username: string;
  email: string;
};

type Club = {
  id: number;
  name: string;
  slug: string;
  description: string;
  memberCount: number;
  createdBy: number;
  visibility: "PUBLIC" | "INVITE_ONLY";
  watchRoomAccess: "MEMBERS" | "INVITE_ONLY";
  createdAt: string;
};

type Post = {
  id: number;
  clubId: number;
  authorId: number;
  authorUsername: string;
  title: string;
  body: string;
  spoiler: boolean;
  commentCount: number;
  createdAt: string;
  updatedAt?: string | null;
};

type Comment = {
  id: number;
  postId: number;
  authorId: number;
  authorUsername: string;
  body: string;
  createdAt: string;
  updatedAt?: string | null;
};

type MovieCard = {
  tmdbId: number;
  title: string;
  overview: string;
  posterUrl: string | null;
  backdropUrl: string | null;
  releaseDate: string | null;
  tmdbRating: number | null;
  tmdbVoteCount: number | null;
  popularity: number | null;
};



type Nomination = {
  id: number;
  clubId: number;
  tmdbId: number;
  title: string;
  posterUrl: string | null;
  releaseDate: string | null;
  tmdbRating: number | null;
  nominatedBy: number;
  nominatedByUsername: string;
  voteCount: number;
  votedByCurrentUser: boolean;
  createdAt: string;
};

type WatchNight = {
  id: number;
  clubId: number;
  nominationId: number;
  tmdbId: number;
  title: string;
  posterUrl: string | null;
  releaseDate: string | null;
  tmdbRating: number | null;
  scheduledFor: string;
  createdBy: number;
  createdByUsername: string;
  status: string;
  createdAt: string;
};

type WatchHistory = {
  id:number; clubId:number; nominationId:number; tmdbId:number; title:string; posterUrl:string|null; releaseDate:string|null; tmdbRating:number|null; scheduledFor:string; completedAt:string|null; clubRating:number; ratingCount:number; currentUserRating:number|null; currentUserReaction:string|null;
};

type ClubInvite = { id:number; clubId:number; clubName:string; clubSlug:string; token:string; expiresAt:string; createdAt:string };


type MenuItem = { label:string; danger?:boolean; onClick:()=>void };
function ActionMenu({items,label="More actions"}:{items:MenuItem[];label?:string}) {
  const [open,setOpen]=useState(false);
  return <div className="actionMenu" onClick={e=>e.stopPropagation()}>
    <button className="actionMenuTrigger" aria-label={label} aria-expanded={open} onClick={()=>setOpen(v=>!v)}>•••</button>
    {open&&<div className="actionMenuPopover">{items.map(item=><button key={item.label} className={item.danger?"dangerText":""} onClick={()=>{setOpen(false);item.onClick()}}>{item.label}</button>)}</div>}
  </div>
}

function readableDate(value: string) {
  return new Intl.DateTimeFormat("en", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

export default function ClubDetailPage() {
  const params = useParams<{ slug: string }>();
  const router = useRouter();
  const slug = params.slug;

  const [club, setClub] = useState<Club | null>(null);
  const [posts, setPosts] = useState<Post[]>([]);
  const [myClubs, setMyClubs] = useState<Club[]>([]);
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState("");

  const [loading, setLoading] = useState(true);
  const [postOpen, setPostOpen] = useState(false);
  const [selectedPost, setSelectedPost] = useState<Post | null>(null);
  const [comments, setComments] = useState<Comment[]>([]);

  const [postTitle, setPostTitle] = useState("");
  const [postBody, setPostBody] = useState("");
  const [spoiler, setSpoiler] = useState(false);
  const [commentBody, setCommentBody] = useState("");

  const [revealedSpoilers, setRevealedSpoilers] =
    useState<Set<number>>(new Set());

  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);

  const [nominations, setNominations] = useState<Nomination[]>([]);
  const [nominateOpen, setNominateOpen] = useState(false);
  const [movieQuery, setMovieQuery] = useState("");
  const [selectedMovie, setSelectedMovie] =
    useState<MovieSuggestion | null>(null);
  const [nominationBusy, setNominationBusy] = useState<number | null>(null);

  const [watchNight, setWatchNight] = useState<WatchNight | null>(null);
  const [watchNightCanComplete, setWatchNightCanComplete] = useState(false);
  const watchNightReadyTimerRef = useRef<number | null>(null);
  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [scheduleNominationId, setScheduleNominationId] = useState("");
  const [scheduleDate, setScheduleDate] = useState("");
  const [scheduleTime, setScheduleTime] = useState("");
  const [scheduleBusy, setScheduleBusy] = useState(false);
  const [aiSummary, setAiSummary] = useState("");
  const [aiSummaryBusy, setAiSummaryBusy] = useState(false);
  const [aiSuggestions,setAiSuggestions]=useState<MovieCard[]>([]);
  const [aiSuggestionsBusy,setAiSuggestionsBusy]=useState(false);
  const [aiSuggestionsNote,setAiSuggestionsNote]=useState("");
  const [watchHistory,setWatchHistory]=useState<WatchHistory[]>([]);
  const [ratingBusy,setRatingBusy]=useState<number|null>(null);
  const [inviteOpen,setInviteOpen]=useState(false);
  const [invite,setInvite]=useState<ClubInvite|null>(null);
  const [inviteBusy,setInviteBusy]=useState(false);
  const [inviteCopied,setInviteCopied]=useState(false);
  const [clubSettingsOpen,setClubSettingsOpen]=useState(false);
  const [clubSettingsName,setClubSettingsName]=useState("");
  const [clubSettingsDescription,setClubSettingsDescription]=useState("");
  const [clubSettingsVisibility,setClubSettingsVisibility]=useState<"PUBLIC"|"INVITE_ONLY">("PUBLIC");
  const [clubSettingsRoomAccess,setClubSettingsRoomAccess]=useState<"MEMBERS"|"INVITE_ONLY">("MEMBERS");
  const [clubSettingsBusy,setClubSettingsBusy]=useState(false);

  async function loadClub() {
    const response = await fetch(
      `/backend/api/v1/clubs/slug/${encodeURIComponent(slug)}`,
      { cache: "no-store" }
    );

    if (!response.ok) {
      throw new Error(`Club could not be loaded (${response.status})`);
    }

    const result: Club = await response.json();
    setClub(result);

    return result;
  }

  async function loadPosts(clubId: number) {
    const response = await fetch(
      `/backend/api/v1/clubs/${clubId}/posts`,
      { cache: "no-store" }
    );

    if (!response.ok) {
      throw new Error(`Discussions could not be loaded (${response.status})`);
    }

    setPosts(await response.json());
  }

  async function loadWatchNight(clubId: number) {
    const response = await fetch(
      `/backend/api/v1/clubs/${clubId}/watch-night/event`,
      { cache: "no-store" }
    );

    if (watchNightReadyTimerRef.current !== null) {
      window.clearTimeout(watchNightReadyTimerRef.current);
      watchNightReadyTimerRef.current = null;
    }

    if (response.status === 204) {
      setWatchNight(null);
      setWatchNightCanComplete(false);
      void loadNominations(clubId).catch(() => undefined);
      void loadWatchHistory(clubId).catch(() => undefined);
      return;
    }

    if (!response.ok) {
      throw new Error(
        `Watch Night event could not be loaded (${response.status})`
      );
    }

    const result: WatchNight = await response.json();
    setWatchNight(result);

    const scheduledAt = new Date(result.scheduledFor).getTime();
    const remaining = scheduledAt - Date.now();
    const isLive = result.status === "LIVE";
    setWatchNightCanComplete(isLive || remaining <= 0);
    if (isLive) void loadNominations(clubId).catch(() => undefined);

    const refreshState = () => {
      watchNightReadyTimerRef.current = null;
      void loadWatchNight(clubId).catch(() => undefined);
    };

    if (isLive) {
      watchNightReadyTimerRef.current = window.setTimeout(refreshState, 60_000);
    } else if (remaining > 0) {
      watchNightReadyTimerRef.current = window.setTimeout(refreshState, Math.min(remaining + 250, 60_000));
    } else {
      watchNightReadyTimerRef.current = window.setTimeout(refreshState, 5_000);
    }
  }

  async function loadWatchHistory(clubId:number){
    const response=await fetch(`/backend/api/v1/clubs/${clubId}/watch-night/history`,{cache:"no-store"});
    if(response.ok)setWatchHistory(await response.json());
  }

  async function loadNominations(clubId: number) {
    const response = await fetch(
      `/backend/api/v1/clubs/${clubId}/watch-night/nominations`,
      { cache: "no-store" }
    );

    if (!response.ok) {
      throw new Error(
        `Watch Night could not be loaded (${response.status})`
      );
    }

    const result: Nomination[] = await response.json();
    setNominations(result);
  }

  async function loadMyClubs() {
    const response = await fetch("/backend/api/v1/me/clubs", {
      cache: "no-store",
    });

    if (response.ok) {
      setMyClubs(await response.json());
    }
  }

  useEffect(() => {
    let cancelled = false;

    async function start() {
      try {
        setLoading(true);
        localStorage.removeItem("movieclub-token");
        const loadedClub = await loadClub();

        if (cancelled) return;

        await Promise.all([
          loadPosts(loadedClub.id),
          loadNominations(loadedClub.id),
          loadWatchNight(loadedClub.id),
          loadWatchHistory(loadedClub.id),
        ]);

        if (cancelled) return;

        const response = await fetch("/backend/api/v1/me", {
          cache: "no-store",
        });

        if (!response.ok) return;
        const me: User = await response.json();
        if (cancelled) return;

        setToken("cookie-session");
        setUser(me);
        await loadMyClubs();
      } catch (e) {
        if (!cancelled) {
          setError(e instanceof Error ? e.message : "Could not load club");
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    start();
    return () => {
      cancelled = true;
      if (watchNightReadyTimerRef.current !== null) {
        window.clearTimeout(watchNightReadyTimerRef.current);
        watchNightReadyTimerRef.current = null;
      }
    };
  // load helpers close over the current slug; rerun only when the slug changes.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [slug]);

  const joined = useMemo(() => {
    if (!club) return false;
    return myClubs.some((item) => item.id === club.id);
  }, [club, myClubs]);

  async function openNominationModal() {
    setNominateOpen(true);
    if (!club || !token || !joined) return;

    setAiSuggestionsBusy(true);
    setAiSuggestionsNote("");
    try {
      const response = await fetch(
        `/backend/api/v1/ai/clubs/${club.id}/watch-night-suggestions`,
        {
          cache: "no-store",
        }
      );
      const result = await response.json().catch(() => null);
      if (!response.ok) {
        throw new Error(
          result?.message ||
          result?.detail ||
          `AI suggestions failed (${response.status})`
        );
      }
      setAiSuggestions(result?.movies || []);
      setAiSuggestionsNote(result?.explanation || "");
    } catch (e) {
      setAiSuggestions([]);
      setAiSuggestionsNote(
        e instanceof Error ? e.message : "AI suggestions unavailable"
      );
    } finally {
      setAiSuggestionsBusy(false);
    }
  }

  const historyAverage = useMemo(() => { const rated=watchHistory.filter(item=>item.ratingCount>0); return rated.length ? rated.reduce((sum,item)=>sum+item.clubRating,0)/rated.length : 0; }, [watchHistory]);
  const historyFavorite = useMemo(() => watchHistory.filter(item=>item.ratingCount>0).sort((a,b)=>b.clubRating-a.clubRating)[0] || null, [watchHistory]);

  const isOwner =
    Boolean(club && user && club.createdBy === user.id);

  const watchNightIsLive = watchNight?.status === "LIVE";
  const watchNightIsScheduled = watchNight?.status === "SCHEDULED";

  function editClub() {
    if (!club || !token || !isOwner) return;
    setClubSettingsName(club.name);
    setClubSettingsDescription(club.description);
    setClubSettingsVisibility(club.visibility);
    setClubSettingsRoomAccess(club.watchRoomAccess);
    setClubSettingsOpen(true);
  }

  async function saveClubSettings(event: FormEvent) {
    event.preventDefault();
    if (!club || !token || !isOwner) return;
    setClubSettingsBusy(true); setError("");
    try {
      const response = await fetch(`/backend/api/v1/clubs/${club.id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          name: clubSettingsName.trim(),
          description: clubSettingsDescription.trim(),
          visibility: clubSettingsVisibility,
          watchRoomAccess: clubSettingsRoomAccess,
        }),
      });
      const result = await response.json().catch(() => null);
      if (!response.ok) throw new Error(result?.message || result?.detail || `Could not update club (${response.status})`);
      setClub(result); setClubSettingsOpen(false);
      await loadMyClubs();
    } catch (e) { setError(e instanceof Error ? e.message : "Could not update club"); }
    finally { setClubSettingsBusy(false); }
  }

  async function deleteClub() {
    if (!club || !token || !isOwner) return;
    if (!window.confirm(`Delete ${club.name}? This permanently removes its discussions, Watch Nights, and room history.`)) return;
    const response = await fetch(`/backend/api/v1/clubs/${club.id}`, { method: "DELETE" });
    if (!response.ok) { const result = await response.json().catch(() => null); setError(result?.message || result?.detail || `Could not delete club (${response.status})`); return; }
    router.push("/clubs");
  }

  async function editPost(post: Post) {
    if (!club || !token || !user || post.authorId !== user.id) return;
    const title = window.prompt("Discussion title", post.title); if (title == null) return;
    const body = window.prompt("Discussion text", post.body); if (body == null) return;
    const response = await fetch(`/backend/api/v1/clubs/${club.id}/posts/${post.id}`, { method: "PUT", headers: { "Content-Type":"application/json" }, body: JSON.stringify({ title:title.trim(), body:body.trim(), spoiler:post.spoiler }) });
    const result = await response.json().catch(()=>null);
    if(!response.ok){setError(result?.message||result?.detail||`Could not edit discussion (${response.status})`);return;}
    setPosts(current=>current.map(item=>item.id===post.id?result:item)); setSelectedPost(current=>current?.id===post.id?result:current);
  }

  async function deletePost(post: Post) {
    if(!club||!token)return; if(!window.confirm("Delete this discussion and all of its comments?"))return;
    const response=await fetch(`/backend/api/v1/clubs/${club.id}/posts/${post.id}`,{method:"DELETE"});
    if(!response.ok){const result=await response.json().catch(()=>null);setError(result?.message||result?.detail||`Could not delete discussion (${response.status})`);return;}
    setPosts(current=>current.filter(item=>item.id!==post.id)); if(selectedPost?.id===post.id)setSelectedPost(null);
  }

  async function editComment(comment: Comment) {
    if(!club||!selectedPost||!token||!user||comment.authorId!==user.id)return; const body=window.prompt("Edit comment",comment.body); if(body==null)return;
    const response=await fetch(`/backend/api/v1/clubs/${club.id}/posts/${selectedPost.id}/comments/${comment.id}`,{method:"PUT",headers:{"Content-Type":"application/json"},body:JSON.stringify({body:body.trim()})});
    const result=await response.json().catch(()=>null); if(!response.ok){setError(result?.message||result?.detail||`Could not edit comment (${response.status})`);return;}
    setComments(current=>current.map(item=>item.id===comment.id?result:item));
  }

  async function deleteComment(comment: Comment) {
    if(!club||!selectedPost||!token)return; if(!window.confirm("Delete this comment?"))return;
    const response=await fetch(`/backend/api/v1/clubs/${club.id}/posts/${selectedPost.id}/comments/${comment.id}`,{method:"DELETE"});
    if(!response.ok){const result=await response.json().catch(()=>null);setError(result?.message||result?.detail||`Could not delete comment (${response.status})`);return;}
    setComments(current=>current.filter(item=>item.id!==comment.id)); setPosts(current=>current.map(post=>post.id===selectedPost.id?{...post,commentCount:Math.max(0,post.commentCount-1)}:post));
  }

  async function summarizeDiscussion() {
    if(!club||!selectedPost||!token)return; setAiSummaryBusy(true);setAiSummary("");
    try{const response=await fetch(`/backend/api/v1/clubs/${club.id}/posts/${selectedPost.id}/ai-summary`,{method:"POST"});const result=await response.json().catch(()=>null);if(!response.ok)throw new Error(result?.message||result?.detail||`AI summary failed (${response.status})`);setAiSummary(result?.summary||"No summary returned.");}catch(e){setAiSummary(e instanceof Error?e.message:"AI summary failed")}finally{setAiSummaryBusy(false)}
  }

  async function joinClub() {
    if (!club) return;

    if (!token) {
      router.push("/");
      return;
    }

    const response = await fetch(
      `/backend/api/v1/clubs/${club.id}/join`,
      {
        method: "POST",
      }
    );

    if (!response.ok) {
      setError(`Could not join club (${response.status})`);
      return;
    }

    await Promise.all([
      loadClub(),
      loadMyClubs(),
    ]);
  }

  async function createPost(event: FormEvent) {
    event.preventDefault();

    if (!club || !token) return;

    setSubmitting(true);
    setError("");

    try {
      const response = await fetch(
        `/backend/api/v1/clubs/${club.id}/posts`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            title: postTitle.trim(),
            body: postBody.trim(),
            spoiler,
          }),
        }
      );

      const result = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(
          result?.message ||
          result?.detail ||
          `Could not create discussion (${response.status})`
        );
      }

      setPostTitle("");
      setPostBody("");
      setSpoiler(false);
      setPostOpen(false);

      await loadPosts(club.id);
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "Could not create discussion"
      );
    } finally {
      setSubmitting(false);
    }
  }

  async function openPost(post: Post) {
    if (!club) return;

    setSelectedPost(post);
    setComments([]);
    setCommentBody("");

    const response = await fetch(
      `/backend/api/v1/clubs/${club.id}/posts/${post.id}/comments`,
      { cache: "no-store" }
    );

    if (response.ok) {
      setComments(await response.json());
    }
  }

  async function createComment(event: FormEvent) {
    event.preventDefault();

    if (!club || !selectedPost || !token) return;

    const value = commentBody.trim();
    if (!value) return;

    setSubmitting(true);

    try {
      const response = await fetch(
        `/backend/api/v1/clubs/${club.id}/posts/${selectedPost.id}/comments`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            body: value,
          }),
        }
      );

      if (!response.ok) {
        const result = await response.json().catch(() => null);
        throw new Error(result?.message || result?.detail || `Could not post comment (${response.status})`);
      }

      const newComment: Comment = await response.json();

      setComments((current) => [...current, newComment]);
      setCommentBody("");

      setPosts((current) =>
        current.map((post) =>
          post.id === selectedPost.id
            ? {
                ...post,
                commentCount: post.commentCount + 1,
              }
            : post
        )
      );
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "Could not post comment"
      );
    } finally {
      setSubmitting(false);
    }
  }

  async function scheduleWatchNight(event: FormEvent) {
    event.preventDefault();

    if (!club || !token) return;

    if (!scheduleNominationId || !scheduleDate || !scheduleTime) {
      setError("Choose a movie, date, and time first.");
      return;
    }

    setScheduleBusy(true);
    setError("");

    try {
      const localDate = new Date(
        `${scheduleDate}T${scheduleTime}`
      );

      if (Number.isNaN(localDate.getTime())) {
        throw new Error("Please choose a valid date and time.");
      }

      const response = await fetch(
        `/backend/api/v1/clubs/${club.id}/watch-night/event`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            nominationId: Number(scheduleNominationId),
            scheduledFor: localDate.toISOString(),
          }),
        }
      );

      const result = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(
          result?.message ||
          result?.detail ||
          `Could not schedule Watch Night (${response.status})`
        );
      }

      setWatchNight(result);
      setScheduleOpen(false);
      setScheduleNominationId("");
      setScheduleDate("");
      setScheduleTime("");
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "Could not schedule Watch Night"
      );
    } finally {
      setScheduleBusy(false);
    }
  }

  async function cancelWatchNight() {
    if (!club || !token) return;

    const confirmed = window.confirm(
      "Cancel the currently scheduled Watch Night?"
    );

    if (!confirmed) return;

    setScheduleBusy(true);
    setError("");

    try {
      const response = await fetch(
        `/backend/api/v1/clubs/${club.id}/watch-night/event`,
        {
          method: "DELETE",
        }
      );

      if (!response.ok) {
        const result = await response.json().catch(() => null);

        throw new Error(
          result?.message ||
          result?.detail ||
          `Could not cancel Watch Night (${response.status})`
        );
      }

      setWatchNight(null);
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "Could not cancel Watch Night"
      );
    } finally {
      setScheduleBusy(false);
    }
  }

  async function createInvite(){
    if(!club||!token)return;setInviteBusy(true);setError("");setInviteCopied(false);
    try{const r=await fetch(`/backend/api/v1/clubs/${club.id}/invites`,{method:"POST"});const j=await r.json().catch(()=>null);if(!r.ok)throw new Error(j?.message||j?.detail||`Could not create invite (${r.status})`);setInvite(j);setInviteOpen(true);}catch(e){setError(e instanceof Error?e.message:"Could not create invite")}finally{setInviteBusy(false)}
  }

  async function copyInvite(){if(!invite)return;const url=`${window.location.origin}/invite/${invite.token}`;try{await navigator.clipboard.writeText(url);setInviteCopied(true);setTimeout(()=>setInviteCopied(false),1800);}catch{window.prompt("Copy this invite link",url)}}
  async function revokeInvite(){if(!club||!token||!invite||!window.confirm("Revoke this invite link? Anyone who has not joined yet will no longer be able to use it."))return;setInviteBusy(true);setError("");try{const r=await fetch(`/backend/api/v1/clubs/${club.id}/invites/${invite.id}`,{method:"DELETE"});if(!r.ok){const j=await r.json().catch(()=>null);throw new Error(j?.message||j?.detail||`Could not revoke invite (${r.status})`)}setInvite(null);setInviteOpen(false);}catch(e){setError(e instanceof Error?e.message:"Could not revoke invite")}finally{setInviteBusy(false)}}

  async function completeWatchNight(){
    if(!club||!token||!watchNight)return;if(!window.confirm(`Mark ${watchNight.title} as watched and move it to club history?`))return;setScheduleBusy(true);setError("");
    try{const r=await fetch(`/backend/api/v1/clubs/${club.id}/watch-night/event/complete`,{method:"POST"});const j=await r.json().catch(()=>null);if(!r.ok)throw new Error(j?.message||j?.detail||`Could not complete Watch Night (${r.status})`);setWatchNight(null);await Promise.all([loadWatchHistory(club.id),loadNominations(club.id)]);}catch(e){setError(e instanceof Error?e.message:"Could not complete Watch Night")}finally{setScheduleBusy(false)}
  }

  async function rateWatchNight(item:WatchHistory,rating:number,reaction?:string|null){
    if(!club||!token||!joined)return;setRatingBusy(item.id);setError("");
    try{const r=await fetch(`/backend/api/v1/clubs/${club.id}/watch-night/history/${item.id}/rating`,{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({rating,reaction:reaction??item.currentUserReaction})});const j=await r.json().catch(()=>null);if(!r.ok)throw new Error(j?.message||j?.detail||`Rating failed (${r.status})`);setWatchHistory(current=>current.map(x=>x.id===item.id?j:x));}catch(e){setError(e instanceof Error?e.message:"Could not save rating")}finally{setRatingBusy(null)}
  }

  async function nominateMovie(movie: MovieCard) {
    if (!club || !token) {
      router.push("/");
      return;
    }

    if (!joined) {
      setError("Join this club before nominating a movie.");
      return;
    }

    setNominationBusy(movie.tmdbId);
    setError("");

    try {
      const response = await fetch(
        `/backend/api/v1/clubs/${club.id}/watch-night/nominations/${movie.tmdbId}`,
        {
          method: "POST",
        }
      );

      const result = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(
          result?.message ||
          result?.detail ||
          `Could not nominate movie (${response.status})`
        );
      }

      await loadNominations(club.id);
      setNominateOpen(false);
      setMovieQuery("");
      setSelectedMovie(null);
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "Could not nominate movie"
      );
    } finally {
      setNominationBusy(null);
    }
  }

  async function toggleVote(nomination: Nomination) {
    if (!club || !token) {
      router.push("/");
      return;
    }

    if (!joined) {
      setError("Join this club before voting.");
      return;
    }

    setNominationBusy(nomination.id);
    setError("");

    try {
      const response = await fetch(
        `/backend/api/v1/clubs/${club.id}/watch-night/nominations/${nomination.id}/vote`,
        {
          method: nomination.votedByCurrentUser
            ? "DELETE"
            : "POST",
        }
      );

      if (!response.ok) {
        const result = await response.json().catch(() => null);

        throw new Error(
          result?.message ||
          result?.detail ||
          `Vote failed (${response.status})`
        );
      }

      await loadNominations(club.id);
    } catch (e) {
      setError(
        e instanceof Error
          ? e.message
          : "Could not update vote"
      );
    } finally {
      setNominationBusy(null);
    }
  }

  function revealSpoiler(id: number) {
    setRevealedSpoilers((current) => {
      const next = new Set(current);
      next.add(id);
      return next;
    });
  }

  if (loading) {
    return (
      <main className="clubDetailPage">
        <div className="shell clubDetailLoading">
          Loading club…
        </div>
      </main>
    );
  }

  if (!club) {
    return (
      <main className="clubDetailPage">
        <div className="shell emptyClubs">
          <h2>Club not found.</h2>
          <button
            className="primary"
            onClick={() => router.push("/clubs")}
          >
            Back to Clubs
          </button>
        </div>
      </main>
    );
  }

  return (
    <main className="clubDetailPage">
      <nav className="nav shell clubDetailNav">
        <button
          className="brand"
          onClick={() => router.push("/")}
        >
          <span className="brandMark">M</span>
          <span>Movie Club</span>
        </button>

        <div className="navLinks">
          <button onClick={() => router.push("/")}>
            Discover
          </button>

          <button
            className="active"
            onClick={() => router.push("/clubs")}
          >
            Clubs
          </button>
        </div>

        <div className="navUserTools">
          <NotificationBell />
          {user ? (
          <button className="profileBubble" onClick={() => router.push("/profile")} title="Edit profile">
            {user.username.charAt(0).toUpperCase()}
          </button>
        ) : (
          <button
            className="loginButton"
            onClick={() => router.push("/")}
          >
            Log in
          </button>
          )}
        </div>
      </nav>

      <section className="shell clubDetailHero">
        <button
          className="backToClubs"
          onClick={() => router.push("/clubs")}
        >
          ← All Clubs
        </button>

        <div className="clubDetailHeroGrid">
          <div className="clubDetailIdentity">
            <div className="clubDetailIcon">
              {club.name.charAt(0).toUpperCase()}
            </div>

            <div>
              <div className="eyebrow">
                MOVIE CLUB COMMUNITY
              </div>

              <h1>{club.name}</h1>

              <p>{club.description}</p>

              <div className="clubDetailMeta">
                <span>♟ {club.memberCount} members</span>
                <span>#{club.slug}</span>
                <span className={`privacyBadge ${club.visibility === "INVITE_ONLY" ? "private" : "public"}`}>{club.visibility === "INVITE_ONLY" ? "🔒 Invite-only" : "◎ Public"}</span>
                <span className={`privacyBadge ${club.watchRoomAccess === "INVITE_ONLY" ? "private" : "public"}`}>Room: {club.watchRoomAccess === "INVITE_ONLY" ? "Invite-only" : "Members"}</span>
              </div>
            </div>
          </div>

          <div className="clubHeroActions">
            {isOwner && <button className="clubSecondary inviteMembersButton" disabled={inviteBusy} onClick={createInvite}>✦ Invite members</button>}
            {isOwner && <ActionMenu label="Club actions" items={[{label:"Edit club",onClick:editClub},{label:"Delete club",danger:true,onClick:deleteClub}]}/>}
            {!joined ? (
              <button className="primary" onClick={joinClub}>
                {user ? "Join Club" : "Log in to join"}
              </button>
            ) : (
              <span className="clubMemberStatus">
                ✓ You&apos;re a member
              </span>
            )}
          </div>
        </div>
      </section>

      {error && (
        <div className="shell clubsError">
          {error}
        </div>
      )}

      <section className="shell discussionLayout">
        <div className="discussionMain">
          <div className="sectionHead">
            <div>
              <div className="eyebrow">COMMUNITY</div>
              <h2>Discussions</h2>
            </div>

            {joined && (
              <button
                className="primary"
                onClick={() => setPostOpen(true)}
              >
                + Start discussion
              </button>
            )}
          </div>

          {posts.length === 0 ? (
            <div className="discussionEmpty">
              <div className="emptyClubIcon">◌</div>

              <h2>No discussions yet.</h2>

              <p>
                {joined
                  ? "Start the first conversation in this community."
                  : "Join the club to start conversations with other members."}
              </p>

              {joined && (
                <button
                  className="primary"
                  onClick={() => setPostOpen(true)}
                >
                  Start the first discussion
                </button>
              )}
            </div>
          ) : (
            <div className="discussionList">
              {posts.map((post) => {
                const hidden =
                  post.spoiler &&
                  !revealedSpoilers.has(post.id);

                return (
                  <article
                    className="discussionCard"
                    key={post.id}
                    onClick={() => openPost(post)}
                  >
                    <div className="discussionCardHeader">
                      <div>
                        <strong>{post.authorUsername}</strong>
                        <span>
                          {readableDate(post.createdAt)}
                        </span>
                      </div>

                      {user && (post.authorId === user.id || isOwner) && <ActionMenu label="Discussion actions" items={[...(post.authorId===user.id?[{label:"Edit discussion",onClick:()=>editPost(post)}]:[]),{label:"Delete discussion",danger:true,onClick:()=>deletePost(post)}]}/>}

                      {post.spoiler && (
                        <span className="spoilerBadge">
                          SPOILER
                        </span>
                      )}
                    </div>

                    <h3>{post.title}</h3>

                    {hidden ? (
                      <div
                        className="spoilerCover"
                        onClick={(e) => {
                          e.stopPropagation();
                          revealSpoiler(post.id);
                        }}
                      >
                        <strong>Spoiler hidden</strong>
                        <span>Click to reveal this discussion</span>
                      </div>
                    ) : (
                      <p className="discussionPreview">
                        {post.body}
                      </p>
                    )}

                    <div className="discussionFooter">
                      <span>
                        ◌ {post.commentCount} comments
                      </span>

                      <span>Open discussion →</span>
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </div>

        <aside className="clubSidebar">
          <div className="sidebarCard">
            <div className="eyebrow">ABOUT THIS CLUB</div>

            <h3>{club.name}</h3>

            <p>{club.description}</p>

            <div className="sidebarStat">
              <strong>{club.memberCount}</strong>
              <span>Members</span>
            </div>
          </div>

          <div className="sidebarCard watchNightSidebar">
            <div className="eyebrow">CLUB WATCH NIGHT</div>

            {watchNight ? (
              <>
                <h3>{watchNightIsLive ? "Live Watch Night" : "Upcoming Watch Night"}</h3>

                <div className="scheduledWatchMini">
                  {watchNight.posterUrl ? (
                    <Image
                      src={watchNight.posterUrl}
                      alt={watchNight.title}
                      width={52}
                      height={76}
                    />
                  ) : (
                    <div className="watchNightPosterFallback">M</div>
                  )}

                  <div>
                    <strong>{watchNight.title}</strong>
                    <span>
                      {readableDate(watchNight.scheduledFor)}
                    </span>
                  </div>
                </div>

                <p>
                  Scheduled by {watchNight.createdByUsername}.
                </p>

                {isOwner && !watchNightIsLive && (
                  <div className="watchNightOwnerActions">
                    <button
                      className="clubJoin"
                      onClick={() => {
                        setScheduleNominationId(
                          String(watchNight.nominationId)
                        );
                        setScheduleOpen(true);
                      }}
                    >
                      Reschedule
                    </button>

                    <button
                      className="clubSecondary"
                      disabled={scheduleBusy}
                      onClick={cancelWatchNight}
                    >
                      Cancel
                    </button>
                  </div>
                )}
              </>
            ) : (
              <>
                <h3>
                  {nominations.length > 0
                    ? "Voting is open"
                    : "Choose what to watch next"}
                </h3>

                {nominations.length > 0 ? (
                  <>
                    <p>
                      Members are voting on the club&apos;s next movie.
                      The current leader is:
                    </p>

                    <div className="watchNightLeader">
                      {nominations[0].posterUrl ? (
                        <Image
                          src={nominations[0].posterUrl}
                          alt={nominations[0].title}
                          width={48}
                          height={68}
                        />
                      ) : (
                        <div className="watchNightPosterFallback">M</div>
                      )}

                      <div>
                        <strong>{nominations[0].title}</strong>
                        <span>
                          {nominations[0].voteCount}{" "}
                          {nominations[0].voteCount === 1
                            ? "vote"
                            : "votes"}
                        </span>
                      </div>
                    </div>
                  </>
                ) : (
                  <p>
                    Nominate movies and let the club vote on what
                    everyone should watch next.
                  </p>
                )}

                {joined && (
                  <button
                    className="clubJoin watchNightNominateSmall"
                    onClick={openNominationModal}
                  >
                    + Nominate a movie
                  </button>
                )}

                {isOwner && nominations.length > 0 && (
                  <button
                    className="primary watchNightScheduleSmall"
                    onClick={() => {
                      setScheduleNominationId(
                        String(nominations[0].id)
                      );
                      setScheduleOpen(true);
                    }}
                  >
                    Schedule Watch Night
                  </button>
                )}
              </>
            )}
          </div>
        </aside>
      </section>

      <section className="shell watchNightSection">
        <div className="watchNightHeading">
          <div>
            <div className="eyebrow">CLUB WATCH NIGHT</div>
            <h2>{watchNightIsScheduled ? "Watch Night scheduled" : watchNightIsLive ? "Choose the next Watch Night" : "What should we watch next?"}</h2>

            <p>
              {watchNightIsScheduled
                ? "Voting is closed for this event. The chosen movie and schedule are confirmed below."
                : watchNightIsLive
                ? "The current Watch Night ballot is closed. Start nominating movies for the club's next event."
                : "Nominate a movie and vote with the rest of the club. The highest-ranked movie leads the next Watch Night."}
            </p>
          </div>

          <div className="watchNightHeaderActions">
            {joined && !watchNightIsScheduled && (
              <button
                className="clubJoin"
                onClick={openNominationModal}
              >
                + Nominate movie
              </button>
            )}

            {isOwner && nominations.length > 0 && !watchNight && (
              <button
                className="primary"
                onClick={() => {
                  setScheduleNominationId(
                    String(nominations[0].id)
                  );
                  setScheduleOpen(true);
                }}
              >
                Schedule Watch Night
              </button>
            )}
          </div>
        </div>

        {watchNight && (
          <div className={`upcomingWatchNight ${watchNightIsLive ? "liveWatchNight" : ""}`}>
            <div className="upcomingWatchPoster">
              {watchNight.posterUrl ? (
                <Image
                  src={watchNight.posterUrl}
                  alt={watchNight.title}
                  width={500}
                  height={750}
                  sizes="(max-width: 700px) 100vw, 260px"
                />
              ) : (
                <div className="nominationFallback">M</div>
              )}
            </div>

            <div className="upcomingWatchContent">
              <div className="eyebrow">{watchNightIsLive ? "LIVE NOW" : "UPCOMING EVENT"}</div>

              <h3>{watchNight.title}</h3>

              <div className="upcomingWatchDate">
                {readableDate(watchNight.scheduledFor)}
              </div>

              <p>
                {watchNightIsLive
                  ? "The Watch Night is live now. Join the room to chat, talk, and watch together."
                  : "The club has chosen its next movie. Come back at Watch Night and join the conversation."}
              </p>

              {joined && <button className="watchRoomEnter" onClick={() => router.push(`/clubs/${club.slug}/watch-room`)}>◉ {watchNightIsLive ? "Enter Live Watch Room" : "Enter Watch Room"}</button>}

              <div className="upcomingWatchMeta">
                <span>
                  Scheduled by {watchNight.createdByUsername}
                </span>

                {watchNight.tmdbRating != null && (
                  <span>
                    ★ {watchNight.tmdbRating.toFixed(1)}
                  </span>
                )}
              </div>

              {isOwner && (
                <div className="watchNightOwnerActions">
                  {watchNightIsLive ? (
                    <button className="endWatchNightButton" disabled={scheduleBusy} onClick={completeWatchNight}>✓ End Watch Night</button>
                  ) : (<>
                    <button className="primary" onClick={() => { setScheduleNominationId(String(watchNight.nominationId)); setScheduleOpen(true); }}>Reschedule</button>
                    {watchNightCanComplete && <button className="clubSecondary completeWatchButton" disabled={scheduleBusy} onClick={completeWatchNight}>✓ Mark watched</button>}
                    <button className="clubSecondary" disabled={scheduleBusy} onClick={cancelWatchNight}>Cancel event</button>
                  </>)}
                </div>
              )}
            </div>
          </div>
        )}

        {!watchNightIsScheduled && (nominations.length === 0 ? (
          <div className="watchNightEmpty">
            <div className="watchNightEmptyIcon">▶</div>
            <h3>No movies have been nominated yet.</h3>

            <p>
              {joined
                ? "Be the first member to put a movie on the ballot."
                : "Join the club to nominate and vote for movies."}
            </p>

            {joined && (
              <button
                className="primary"
                onClick={openNominationModal}
              >
                Nominate the first movie
              </button>
            )}
          </div>
        ) : (
          <div className="nominationGrid">
            {nominations.map((nomination, index) => (
              <article
                className={`nominationCard ${
                  index === 0 ? "nominationLeader" : ""
                }`}
                key={nomination.id}
              >
                <div className="nominationPosterWrap">
                  {nomination.posterUrl ? (
                    <Image
                      className="nominationPoster"
                      src={nomination.posterUrl}
                      alt={nomination.title}
                      width={500}
                      height={750}
                      sizes="(max-width: 760px) 100vw, 25vw"
                    />
                  ) : (
                    <div className="nominationPoster nominationFallback">
                      M
                    </div>
                  )}

                  {index === 0 && (
                    <span className="leaderBadge">
                      #1 CURRENT LEADER
                    </span>
                  )}

                  {nomination.tmdbRating != null && (
                    <span className="nominationRating">
                      ★ {nomination.tmdbRating.toFixed(1)}
                    </span>
                  )}
                </div>

                <div className="nominationBody">
                  <h3>{nomination.title}</h3>

                  <div className="nominationMeta">
                    <span>
                      {nomination.releaseDate
                        ? nomination.releaseDate.slice(0, 4)
                        : "Year unknown"}
                    </span>

                    <span>
                      Nominated by {nomination.nominatedByUsername}
                    </span>
                  </div>

                  <div className="voteRow">
                    <div className="voteCount">
                      <strong>{nomination.voteCount}</strong>
                      <span>
                        {nomination.voteCount === 1
                          ? "vote"
                          : "votes"}
                      </span>
                    </div>

                    {joined ? (
                      <button
                        className={
                          nomination.votedByCurrentUser
                            ? "voteButton voted"
                            : "voteButton"
                        }
                        disabled={nominationBusy === nomination.id}
                        onClick={() => toggleVote(nomination)}
                      >
                        {nominationBusy === nomination.id
                          ? "…"
                          : nomination.votedByCurrentUser
                            ? "✓ Voted"
                            : "Vote"}
                      </button>
                    ) : (
                      <span className="joinVoteHint">
                        Join to vote
                      </span>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </div>
        ))}
      </section>


      <section className="shell watchHistorySection" id="watch-history">
        <div className="watchHistoryHead"><div><div className="eyebrow">PAST WATCH NIGHTS</div><h2>Club watch history</h2><p>Remember what the club watched and build better recommendations together.</p></div><div className="watchHistoryStats"><span><strong>{watchHistory.length}</strong> watched</span><span><strong>{historyAverage?historyAverage.toFixed(1):"—"}</strong> avg rating</span>{historyFavorite&&<span className="historyFavorite"><strong>★ {historyFavorite.clubRating.toFixed(1)}</strong> {historyFavorite.title}</span>}</div></div>
        {watchHistory.length===0?<div className="watchHistoryEmpty">Completed Watch Nights will appear here.</div>:<div className="watchHistoryGrid">{watchHistory.map(item=><article className="watchHistoryCard" key={item.id}>{item.posterUrl?<Image src={item.posterUrl} alt={item.title} width={216} height={324}/>:<div className="watchHistoryPosterFallback">M</div>}<div className="watchHistoryBody"><div><h3>{item.title}</h3><span>{new Date(item.scheduledFor).toLocaleDateString([], {dateStyle:"medium"})}</span></div><div className="clubRatingSummary"><strong>{item.ratingCount?`★ ${item.clubRating.toFixed(1)}`:"Not rated yet"}</strong><span>{item.ratingCount} {item.ratingCount===1?"rating":"ratings"}</span></div>{joined&&<div className="myWatchRating"><span>Your rating</span><div className="starPicker" aria-label={`Rate ${item.title}`}>{[1,2,3,4,5].map(star=><button type="button" key={star} disabled={ratingBusy===item.id} className={(item.currentUserRating||0)>=star?"selected":""} onClick={()=>rateWatchNight(item,star)}>★</button>)}</div><select value={item.currentUserReaction||""} disabled={!item.currentUserRating||ratingBusy===item.id} onChange={e=>rateWatchNight(item,item.currentUserRating||5,e.target.value||null)}><option value="">Quick reaction</option><option value="LOVED">😍 Loved it</option><option value="GOOD">👍 Good</option><option value="MEH">😐 Meh</option><option value="NOT_FOR_ME">👎 Not for me</option></select></div>}</div></article>)}</div>}
      </section>

      {inviteOpen&&invite&&<div className="modalBackdrop" onClick={()=>setInviteOpen(false)}><div className="inviteModal" onClick={e=>e.stopPropagation()}><button className="close" onClick={()=>setInviteOpen(false)}>×</button><div className="eyebrow">INVITE TO {club.name.toUpperCase()}</div><h2>Bring movie friends in</h2><p className="authIntro">Anyone with this link can join the club after signing in. The link expires in 7 days.</p><div className="inviteLinkBox"><code>{`${typeof window!=="undefined"?window.location.origin:""}/invite/${invite.token}`}</code><button className="primary" onClick={copyInvite}>{inviteCopied?"Copied ✓":"Copy link"}</button></div><div className="inviteManagementRow"><small className="inviteExpiry">Expires {readableDate(invite.expiresAt)}</small><button className="dangerButton" disabled={inviteBusy} onClick={revokeInvite}>{inviteBusy?"Revoking…":"Revoke link"}</button></div></div></div>}

      {postOpen && (
        <div
          className="modalBackdrop"
          onClick={() => setPostOpen(false)}
        >
          <div
            className="authModal discussionComposer"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              className="close"
              onClick={() => setPostOpen(false)}
            >
              ×
            </button>

            <div className="eyebrow">START A CONVERSATION</div>
            <h2>New discussion</h2>

            <form className="authForm" onSubmit={createPost}>
              <label>
                Title
                <input
                  value={postTitle}
                  onChange={(e) => setPostTitle(e.target.value)}
                  placeholder="What do you want to talk about?"
                  maxLength={180}
                  required
                />
              </label>

              <label>
                Your thoughts
                <textarea
                  className="clubTextarea postTextarea"
                  value={postBody}
                  onChange={(e) => setPostBody(e.target.value)}
                  placeholder="Share something with the club…"
                  required
                />
              </label>

              <label className="spoilerToggle">
                <input
                  type="checkbox"
                  checked={spoiler}
                  onChange={(e) => setSpoiler(e.target.checked)}
                />

                <span>
                  <strong>This discussion contains spoilers</strong>
                  <small>
                    Movie Club will hide the body until readers
                    choose to reveal it.
                  </small>
                </span>
              </label>

              <button
                className="authSubmit"
                disabled={submitting}
              >
                {submitting ? "Posting…" : "Post discussion"}
              </button>
            </form>
          </div>
        </div>
      )}

      {scheduleOpen && (
        <div
          className="modalBackdrop"
          onClick={() => setScheduleOpen(false)}
        >
          <div
            className="scheduleWatchModal"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              className="close"
              onClick={() => setScheduleOpen(false)}
            >
              ×
            </button>

            <div className="eyebrow">CLUB WATCH NIGHT</div>
            <h2>
              {watchNight
                ? "Reschedule Watch Night"
                : "Schedule Watch Night"}
            </h2>

            <p className="authIntro">
              Choose one of the club&apos;s nominated movies and
              set the date and time for everyone to watch together.
            </p>

            <form
              className="authForm"
              onSubmit={scheduleWatchNight}
            >
              <label>
                Movie
                <select
                  className="watchNightSelect"
                  value={scheduleNominationId}
                  onChange={(e) =>
                    setScheduleNominationId(e.target.value)
                  }
                  required
                >
                  <option value="">
                    Choose a nominated movie
                  </option>

                  {nominations.map((nomination) => (
                    <option
                      key={nomination.id}
                      value={nomination.id}
                    >
                      {nomination.title} · {nomination.voteCount}{" "}
                      {nomination.voteCount === 1
                        ? "vote"
                        : "votes"}
                    </option>
                  ))}
                </select>
              </label>

              <div className="scheduleDateTimeGrid">
                <label>
                  Date
                  <input
                    type="date"
                    value={scheduleDate}
                    onChange={(e) =>
                      setScheduleDate(e.target.value)
                    }
                    required
                  />
                </label>

                <label>
                  Time
                  <input
                    type="time"
                    value={scheduleTime}
                    onChange={(e) =>
                      setScheduleTime(e.target.value)
                    }
                    step="60"
                    required
                  />
                </label>
              </div>

              <div className="scheduleHint">
                The time is entered in your local timezone and will
                be stored safely as UTC.
              </div>

              <button
                className="authSubmit"
                disabled={scheduleBusy}
              >
                {scheduleBusy
                  ? "Saving…"
                  : watchNight
                    ? "Update Watch Night"
                    : "Schedule Watch Night"}
              </button>
            </form>
          </div>
        </div>
      )}

      {clubSettingsOpen && club && (
        <div className="modalBackdrop" onClick={() => setClubSettingsOpen(false)}>
          <div className="clubSettingsModal" onClick={(e) => e.stopPropagation()}>
            <button className="close" onClick={() => setClubSettingsOpen(false)}>×</button>
            <div className="eyebrow">CLUB SETTINGS</div>
            <h2>Edit {club.name}</h2>
            <form className="authForm" onSubmit={saveClubSettings}>
              <label>Club name<input value={clubSettingsName} onChange={e=>setClubSettingsName(e.target.value)} minLength={3} maxLength={100} required/></label>
              <label>Description<textarea className="clubTextarea" value={clubSettingsDescription} onChange={e=>setClubSettingsDescription(e.target.value)} maxLength={1000} required/></label>
              <label>Club privacy<select value={clubSettingsVisibility} onChange={e=>setClubSettingsVisibility(e.target.value as "PUBLIC"|"INVITE_ONLY")}><option value="PUBLIC">Public — discoverable and anyone can join</option><option value="INVITE_ONLY">Private / invite-only — hidden from Explore Clubs</option></select></label>
              <label>Watch Room access<select value={clubSettingsRoomAccess} onChange={e=>setClubSettingsRoomAccess(e.target.value as "MEMBERS"|"INVITE_ONLY")}><option value="MEMBERS">All club members</option><option value="INVITE_ONLY">Invite-only members + moderators</option></select><span className="fieldHint">Invite-only room access is granted to the host, moderators, and members who joined through a club invite link. Existing regular members can unlock access by opening a fresh invite link.</span></label>
              <button className="authSubmit" disabled={clubSettingsBusy}>{clubSettingsBusy?"Saving…":"Save club settings"}</button>
            </form>
          </div>
        </div>
      )}

      {nominateOpen && (
        <div
          className="modalBackdrop"
          onClick={() => setNominateOpen(false)}
        >
          <div
            className="nominationModal"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              className="close"
              onClick={() => setNominateOpen(false)}
            >
              ×
            </button>

            <div className="eyebrow">CLUB WATCH NIGHT</div>
            <h2>Nominate a movie</h2>

            <p className="authIntro">
              Search the live TMDB catalog and put a movie on the
              ballot for {club.name}.
            </p>

            <div className="movieNominationSearch">
              <MovieAutocomplete
                value={movieQuery}
                onChange={(value) => {
                  setMovieQuery(value);

                  if (
                    selectedMovie &&
                    value !== selectedMovie.title
                  ) {
                    setSelectedMovie(null);
                  }
                }}
                onSelect={(movie) => {
                  setMovieQuery(movie.title);
                  setSelectedMovie(movie);
                }}
                placeholder="Search for Interstellar, Alien, Dune…"
                ariaLabel="Search for a movie to nominate"
              />
            </div>

            <section className="aiClubSuggestions">
              <div className="aiClubSuggestionsHead"><div><span className="eyebrow">✦ AI PICKS</span><strong>Suggested for {club.name}</strong></div>{aiSuggestionsBusy&&<span className="aiLoadingLabel">Thinking…</span>}</div>
              {aiSuggestionsNote&&<p>{aiSuggestionsNote}</p>}
              {!aiSuggestionsBusy&&aiSuggestions.length>0&&<div className="aiSuggestionStrip">{aiSuggestions.map(movie=>{const already=nominations.some(n=>n.tmdbId===movie.tmdbId);return <button type="button" className="aiSuggestionCard" key={movie.tmdbId} disabled={already||nominationBusy===movie.tmdbId} onClick={()=>nominateMovie(movie)}>{movie.posterUrl?<Image src={movie.posterUrl} alt="" width={84} height={120}/>:<div className="movieSearchPosterFallback">M</div>}<span><strong>{movie.title}</strong><small>{already?"Already nominated":"Click to nominate"}</small></span></button>})}</div>}
            </section>

            <div className="movieNominationResults">
              {selectedMovie &&
                (() => {
                  const movie = selectedMovie;

                  const alreadyNominated = nominations.some(
                    (item) => item.tmdbId === movie.tmdbId
                  );

                  return (
                    <div
                      className="movieNominationResult"
                      key={movie.tmdbId}
                    >
                      {movie.posterUrl ? (
                        <Image
                          src={movie.posterUrl}
                          alt={movie.title}
                          width={116}
                          height={172}
                        />
                      ) : (
                        <div className="movieSearchPosterFallback">
                          M
                        </div>
                      )}

                      <div className="movieNominationInfo">
                        <strong>{movie.title}</strong>

                        <span>
                          {movie.releaseDate
                            ? movie.releaseDate.slice(0, 4)
                            : "Year unknown"}

                          {movie.tmdbRating != null &&
                            ` · ★ ${movie.tmdbRating.toFixed(1)}`}
                        </span>

                        <p>
                          {movie.overview ||
                            "No overview available."}
                        </p>
                      </div>

                      <button
                        className={
                          alreadyNominated
                            ? "nominateResultButton nominated"
                            : "nominateResultButton"
                        }
                        type="button"
                        disabled={
                          alreadyNominated ||
                          nominationBusy === movie.tmdbId
                        }
                        onClick={() => nominateMovie(movie)}
                      >
                        {alreadyNominated
                          ? "Nominated"
                          : nominationBusy === movie.tmdbId
                            ? "Adding…"
                            : "Nominate"}
                      </button>
                    </div>
                  );
                })()}

              {!selectedMovie && movieQuery && (
                <div className="movieSearchHint">
                  Choose a movie from the suggestions above.
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {selectedPost && (
        <div
          className="modalBackdrop"
          onClick={() => setSelectedPost(null)}
        >
          <div
            className="threadModal"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              className="close"
              onClick={() => setSelectedPost(null)}
            >
              ×
            </button>

            <div className="threadHeader">
              <div className="eyebrow">
                {selectedPost.spoiler
                  ? "SPOILER DISCUSSION"
                  : "CLUB DISCUSSION"}
              </div>

              <h2>{selectedPost.title}</h2>

              <div className="threadAuthor">
                {selectedPost.authorUsername} ·{" "}
                {readableDate(selectedPost.createdAt)}{selectedPost.updatedAt ? " · edited" : ""}
              </div>
              <div className="threadActions">
                {joined && <button className="aiThreadButton" disabled={aiSummaryBusy} onClick={summarizeDiscussion}>{aiSummaryBusy ? "Summarizing…" : "✦ AI summary"}</button>}
                {user && (selectedPost.authorId === user.id || isOwner) && <ActionMenu label="Discussion actions" items={[...(selectedPost.authorId===user.id?[{label:"Edit discussion",onClick:()=>editPost(selectedPost)}]:[]),{label:"Delete discussion",danger:true,onClick:()=>deletePost(selectedPost)}]}/>}
              </div>
              {aiSummary && <div className="aiThreadSummary"><strong>Gemini summary</strong><p>{aiSummary}</p></div>}
            </div>

            {selectedPost.spoiler &&
            !revealedSpoilers.has(selectedPost.id) ? (
              <div
                className="spoilerCover largeSpoiler"
                onClick={() => revealSpoiler(selectedPost.id)}
              >
                <strong>This discussion contains spoilers</strong>
                <span>Click to reveal</span>
              </div>
            ) : (
              <div className="threadBody">
                {selectedPost.body}
              </div>
            )}

            <div className="commentSection">
              <h3>
                Comments
                <span>{comments.length}</span>
              </h3>

              {comments.length === 0 ? (
                <p className="noComments">
                  No comments yet. Start the conversation.
                </p>
              ) : (
                <div className="commentList">
                  {comments.map((comment) => (
                    <div className="comment" key={comment.id}>
                      <div className="commentAvatar">
                        {comment.authorUsername
                          .charAt(0)
                          .toUpperCase()}
                      </div>

                      <div>
                        <div className="commentMeta">
                          <strong>
                            {comment.authorUsername}
                          </strong>

                          <span>
                            {readableDate(comment.createdAt)}{comment.updatedAt ? " · edited" : ""}
                          </span>
                          {user && (comment.authorId === user.id || isOwner) && <ActionMenu label="Comment actions" items={[...(comment.authorId===user.id?[{label:"Edit comment",onClick:()=>editComment(comment)}]:[]),{label:"Delete comment",danger:true,onClick:()=>deleteComment(comment)}]}/>}
                        </div>

                        <p>{comment.body}</p>
                      </div>
                    </div>
                  ))}
                </div>
              )}

              {joined ? (
                <form
                  className="commentComposer"
                  onSubmit={createComment}
                >
                  <textarea
                    value={commentBody}
                    onChange={(e) =>
                      setCommentBody(e.target.value)
                    }
                    placeholder="Add to the discussion…"
                    required
                  />

                  <button
                    className="primary"
                    disabled={submitting}
                  >
                    Comment
                  </button>
                </form>
              ) : (
                <div className="joinToComment">
                  Join this club to participate in the discussion.
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </main>
  );
}
