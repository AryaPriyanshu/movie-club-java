"use client";

import { FormEvent, useEffect, useMemo, useState } from "react";
import MovieAutocomplete, {
  MovieSuggestion,
} from "../components/MovieAutocomplete";
import NotificationBell from "../components/NotificationBell";
import { useRouter } from "next/navigation";
import Image from "next/image";

type Movie = {
  tmdbId: number;
  title: string;
  overview: string | null;
  posterUrl: string | null;
  backdropUrl: string | null;
  releaseDate: string | null;
  tmdbRating: number;
  tmdbVoteCount: number;
  popularity: number;
};

type MoviePage = {
  page: number;
  totalPages: number;
  totalResults: number;
  movies: Movie[];
};

type Feed = "popular" | "top-rated";

type User = {
  id: number;
  username: string;
  email: string;
  emailVerified?: boolean;
  accessToken?: string | null;
  tokenType?: string | null;
};

type Availability = { available: boolean; value: string; message: string };
type RegistrationInfo = {
  userId: number; username: string; email: string; emailVerificationRequired: boolean;
  verificationEmailSent: boolean; devVerificationUrl?: string | null; message: string;
};

type AuthMode = "login" | "register";

const fallbackPoster = "linear-gradient(145deg, #23242b, #101116)";

function year(date: string | null) {
  return date?.slice(0, 4) || "—";
}

function rating(value: number) {
  return Number.isFinite(value) ? value.toFixed(1) : "—";
}

export default function Home() {
  const router = useRouter();
  const [feed, setFeed] = useState<Feed>("popular");
  const [data, setData] = useState<MoviePage | null>(null);
  const [query, setQuery] = useState("");
  const [activeQuery, setActiveQuery] = useState("");
  const [selected, setSelected] = useState<Movie | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [catalogReloadKey, setCatalogReloadKey] = useState(0);
  const [watchlist, setWatchlist] = useState<number[]>([]);
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState("");
  const [authOpen, setAuthOpen] = useState(false);
  const [authMode, setAuthMode] = useState<AuthMode>("login");
  const [authEmail, setAuthEmail] = useState("");
  const [authUsername, setAuthUsername] = useState("");
  const [authPassword, setAuthPassword] = useState("");
  const [authError, setAuthError] = useState("");
  const [authLoading, setAuthLoading] = useState(false);
  const [usernameAvailability, setUsernameAvailability] = useState<Availability | null>(null);
  const [emailAvailability, setEmailAvailability] = useState<Availability | null>(null);
  const [checkingUsername, setCheckingUsername] = useState(false);
  const [checkingEmail, setCheckingEmail] = useState(false);
  const [registrationInfo, setRegistrationInfo] = useState<RegistrationInfo | null>(null);
  const [resendBusy, setResendBusy] = useState(false);
  const [aiOpen, setAiOpen] = useState(false);
  const [aiPrompt, setAiPrompt] = useState("");
  const [aiLoading, setAiLoading] = useState(false);
  const [aiExplanation, setAiExplanation] = useState("");
  const [aiMovies, setAiMovies] = useState<Movie[]>([]);


  useEffect(() => {
    if (authMode !== "register" || registrationInfo) return;
    const value = authUsername.trim();
    if (value.length < 3) return;
    const timer = window.setTimeout(() => {
      setCheckingUsername(true);
      fetch(`/backend/api/v1/auth/availability/username?username=${encodeURIComponent(value)}`, { cache: "no-store" })
        .then(async r => { if (!r.ok) throw new Error(); return r.json(); })
        .then((result: Availability) => setUsernameAvailability(result))
        .catch(() => setUsernameAvailability(null))
        .finally(() => setCheckingUsername(false));
    }, 350);
    return () => { window.clearTimeout(timer); setCheckingUsername(false); };
  }, [authUsername, authMode, registrationInfo]);

  useEffect(() => {
    if (authMode !== "register" || registrationInfo) return;
    const value = authEmail.trim();
    if (!value.includes("@")) return;
    const timer = window.setTimeout(() => {
      setCheckingEmail(true);
      fetch(`/backend/api/v1/auth/availability/email?email=${encodeURIComponent(value)}`, { cache: "no-store" })
        .then(async r => { if (!r.ok) throw new Error(); return r.json(); })
        .then((result: Availability) => setEmailAvailability(result))
        .catch(() => setEmailAvailability(null))
        .finally(() => setCheckingEmail(false));
    }, 450);
    return () => { window.clearTimeout(timer); setCheckingEmail(false); };
  }, [authEmail, authMode, registrationInfo]);

  const passwordStrength = useMemo(() => {
    if (!authPassword) return { score: 0, label: "Use at least 8 characters" };
    let score = authPassword.length >= 8 ? 1 : 0;
    if (authPassword.length >= 12) score++;
    if (/[a-z]/.test(authPassword) && /[A-Z]/.test(authPassword)) score++;
    if (/\d/.test(authPassword) || /[^A-Za-z0-9]/.test(authPassword)) score++;
    const label = authPassword.length < 8 ? `${authPassword.length}/8 characters` : score >= 4 ? "Strong password" : score >= 2 ? "Good password" : "Password meets the minimum";
    return { score, label };
  }, [authPassword]);

  useEffect(() => {
    localStorage.removeItem("movieclub-token");
    fetch("/backend/api/v1/me", {
      cache: "no-store",
    })
      .then(async (response) => {
        if (!response.ok) throw new Error("Session expired");
        return response.json();
      })
      .then((me: User) => {
        setToken("cookie-session");
        setUser(me);
      })
      .catch(() => {
        setToken("");
        setUser(null);
        setWatchlist([]);
      });
  }, []);

  useEffect(() => {
    if (!user || !token) return;

    fetch("/backend/api/v1/me/watchlist", {
      cache: "no-store",
    })
      .then(async (response) => {
        if (!response.ok) throw new Error(`Watchlist failed (${response.status})`);
        return response.json();
      })
      .then((items: { tmdbId: number }[]) => {
        setWatchlist(items.map((item) => item.tmdbId));
      })
      .catch(() => setWatchlist([]));
  }, [user, token]);

  useEffect(() => {
    let cancelled = false;
    async function load() {
      setLoading(true);
      setError("");
      const endpoint = activeQuery
        ? `/backend/api/v1/catalog/search?query=${encodeURIComponent(activeQuery)}`
        : `/backend/api/v1/catalog/${feed}`;
      try {
        const response = await fetch(endpoint, { cache: "no-store" });
        if (!response.ok) {
          const result = await response.json().catch(() => null);
          throw new Error(
            response.status === 502
              ? "The movie catalog is temporarily unavailable."
              : result?.message || "Movies could not be loaded right now."
          );
        }
        const result: MoviePage = await response.json();
        if (!cancelled) setData(result);
      } catch (e) {
        if (!cancelled) setError(e instanceof Error ? e.message : "Could not load movies");
      } finally {
        if (!cancelled) setLoading(false);
      }
    }
    load();
    return () => { cancelled = true; };
  }, [feed, activeQuery, catalogReloadKey]);

  const movies = useMemo(() => data?.movies ?? [], [data]);
  const hero = useMemo(() => movies.find((m) => m.backdropUrl) ?? movies[0], [movies]);

  function submitSearch(event: FormEvent) {
    event.preventDefault();
    const value = query.trim();
    setActiveQuery(value);
  }

  function selectSearchSuggestion(movie: MovieSuggestion) {
    setQuery(movie.title);
    setActiveQuery(movie.title);
    setSelected(movie as Movie);
  }

  function resetDiscovery(nextFeed: Feed) {
    setFeed(nextFeed);
    setActiveQuery("");
    setQuery("");
  }

  async function submitAuth(event: FormEvent) {
    event.preventDefault();
    setAuthError("");
    if (authMode === "register") {
      if (authPassword.length < 8) { setAuthError("Password must be at least 8 characters."); return; }
      if (usernameAvailability && !usernameAvailability.available) { setAuthError(usernameAvailability.message); return; }
      if (emailAvailability && !emailAvailability.available) { setAuthError(emailAvailability.message); return; }
    }
    setAuthLoading(true);

    try {
      const endpoint =
        authMode === "login"
          ? "/backend/api/v1/auth/login"
          : "/backend/api/v1/auth/register";

      const body =
        authMode === "login"
          ? {
              identifier: authEmail.trim(),
              password: authPassword,
            }
          : {
              username: authUsername.trim(),
              email: authEmail.trim(),
              password: authPassword,
            };

      const response = await fetch(endpoint, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });

      const result = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(
          result?.message ||
          result?.detail ||
          result?.error ||
          `${authMode === "login" ? "Login" : "Registration"} failed (${response.status})`
        );
      }

      if (authMode === "register") {
        setRegistrationInfo(result as RegistrationInfo);
        setAuthPassword("");
        setAuthError("");
        return;
      }

      window.dispatchEvent(new Event("movieclub-auth-changed"));
      setToken("cookie-session");

      const meResponse = await fetch("/backend/api/v1/me", {
        cache: "no-store",
      });

      if (!meResponse.ok) {
        throw new Error(`Could not load profile (${meResponse.status})`);
      }

      const me: User = await meResponse.json();
      setUser(me);
      setAuthOpen(false);
      setAuthPassword("");
      const pendingInvite = localStorage.getItem("movieclub-pending-invite");
      if (pendingInvite) { router.push(`/invite/${encodeURIComponent(pendingInvite)}`); return; }
    } catch (e) {
      setAuthError(e instanceof Error ? e.message : "Authentication failed");
    } finally {
      setAuthLoading(false);
    }
  }

  async function getAiPicks(event: FormEvent) {
    event.preventDefault();
    if (!token) { openAuth("login"); return; }
    if (!aiPrompt.trim()) return;
    setAiLoading(true); setAiExplanation(""); setAiMovies([]);
    try {
      const response = await fetch("/backend/api/v1/ai/recommendations", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ prompt: aiPrompt.trim() })
      });
      const result = await response.json().catch(() => null);
      if (!response.ok) throw new Error(result?.message || result?.detail || `AI request failed (${response.status})`);
      setAiExplanation(result?.explanation || ""); setAiMovies(result?.movies || []);
    } catch (e) { setAiExplanation(e instanceof Error ? e.message : "AI recommendations failed"); }
    finally { setAiLoading(false); }
  }

  async function logout() {
    await fetch("/backend/api/v1/auth/logout", { method: "POST" }).catch(() => undefined);
    window.dispatchEvent(new Event("movieclub-auth-changed"));
    setToken("");
    setUser(null);
    setWatchlist([]);
  }

  function openAuth(mode: AuthMode) {
    setAuthMode(mode);
    setAuthError("");
    setRegistrationInfo(null);
    setUsernameAvailability(null);
    setEmailAvailability(null);
    setAuthOpen(true);
  }

  async function resendVerification() {
    const email = registrationInfo?.email || authEmail.trim();
    if (!email) return;
    setResendBusy(true); setAuthError("");
    try {
      const response = await fetch("/backend/api/v1/auth/resend-verification", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ email })
      });
      const result = await response.json().catch(() => null);
      if (!response.ok) throw new Error(result?.message || result?.detail || `Could not resend verification (${response.status})`);
      setRegistrationInfo(current => current ? { ...current, verificationEmailSent: Boolean(result?.emailSent), devVerificationUrl: result?.devVerificationUrl || null, message: result?.message || "Verification sent." } : current);
    } catch (e) { setAuthError(e instanceof Error ? e.message : "Could not resend verification"); }
    finally { setResendBusy(false); }
  }

  async function toggleWatchlist(id: number) {
    if (!user || !token) {
      openAuth("login");
      return;
    }

    const alreadySaved = watchlist.includes(id);

    // Optimistic update: UI responds immediately.
    setWatchlist((current) =>
      alreadySaved
        ? current.filter((movieId) => movieId !== id)
        : [...current, id]
    );

    try {
      const response = await fetch(
        `/backend/api/v1/me/watchlist/${id}`,
        {
          method: alreadySaved ? "DELETE" : "POST",
        }
      );

      if (!response.ok) {
        throw new Error(`Watchlist update failed (${response.status})`);
      }
    } catch {
      // Roll back if the server request fails.
      setWatchlist((current) =>
        alreadySaved
          ? [...current, id]
          : current.filter((movieId) => movieId !== id)
      );
    }
  }

  return (
    <main>
      <nav className="nav shell">
        <button className="brand" onClick={() => resetDiscovery("popular")} aria-label="Movie Club home">
          <span className="brandMark">M</span><span>Movie Club</span>
        </button>
        <div className="navLinks">
          <button className={!activeQuery && feed === "popular" ? "active" : ""} onClick={() => resetDiscovery("popular")}>Discover</button>
          <button className={!activeQuery && feed === "top-rated" ? "active" : ""} onClick={() => resetDiscovery("top-rated")}>Top Rated</button>
          <button onClick={() => router.push("/clubs")}>Clubs</button>
        </div>
        <div className="navUserTools">
          <NotificationBell />
          {user ? (
          <div className="accountArea">
            <button
              type="button"
              className="profileBubble"
              title={user.email}
              aria-label="Open account menu"
              aria-haspopup="menu"
            >
              {(user.username || user.email || "U").charAt(0).toUpperCase()}
            </button>

            <div className="accountCard">
              <strong>{user.username}</strong>
              <span>{user.email}</span>
              <span>{watchlist.length} saved movies</span>
              <button onClick={() => router.push("/profile")}>Edit profile</button>
              <button onClick={logout}>Log out</button>
            </div>
          </div>
        ) : (
          <button className="loginButton" onClick={() => openAuth("login")}>
            Log in
          </button>
          )}
        </div>
      </nav>

      <section
        className="hero"
        style={hero?.backdropUrl ? { backgroundImage: `linear-gradient(90deg, rgba(9,10,14,.98) 5%, rgba(9,10,14,.76) 48%, rgba(9,10,14,.34) 100%), linear-gradient(0deg, #090a0e 0%, transparent 45%), url(${hero.backdropUrl})` } : undefined}
      >
        <div className="shell heroInner">
          <div className="eyebrow">YOUR MOVIE UNIVERSE</div>
          <h1>{activeQuery ? `Search: ${activeQuery}` : hero?.title ?? "Find your next favorite movie"}</h1>
          <p>{activeQuery ? `${data?.totalResults ?? 0} results from the live movie catalog.` : hero?.overview || "Discover films, save what matters, and build a movie identity that is yours."}</p>
          <form className="search" onSubmit={submitSearch}>
            <span aria-hidden="true">⌕</span>
            <MovieAutocomplete
              value={query}
              onChange={setQuery}
              onSelect={selectSearchSuggestion}
              placeholder="Search any movie…"
              ariaLabel="Search movies"
              className="heroMovieAutocomplete"
            />
            <button type="submit">Search</button>
          </form>
          <div className="heroAiRow"><button type="button" className="aiPickButton" onClick={() => user ? setAiOpen(true) : openAuth("login")}>✦ Ask AI what to watch</button></div>
          {!activeQuery && <div className="heroMeta"><span>★ {hero ? rating(hero.tmdbRating) : "—"}</span><span>{hero ? year(hero.releaseDate) : "—"}</span><span>Live catalog via TMDB</span></div>}
        </div>
      </section>

      <section className="shell content">
        <div className="sectionHead">
          <div>
            <div className="eyebrow">EXPLORE</div>
            <h2>{activeQuery ? `Results for “${activeQuery}”` : feed === "popular" ? "Popular right now" : "All-time favorites"}</h2>
          </div>
          {!activeQuery && <div className="segmented"><button className={feed === "popular" ? "selected" : ""} onClick={() => setFeed("popular")}>Popular</button><button className={feed === "top-rated" ? "selected" : ""} onClick={() => setFeed("top-rated")}>Top Rated</button></div>}
        </div>

        {error && <div className="errorBox"><strong>Couldn’t load the catalog.</strong><span>{error}</span><button type="button" className="errorRetry" onClick={() => setCatalogReloadKey((value) => value + 1)}>Try again</button></div>}

        {loading ? (
          <div className="movieGrid">{Array.from({ length: 10 }).map((_, i) => <div className="skeleton" key={i} />)}</div>
        ) : (
          <div className="movieGrid">
            {movies.map((movie) => (
              <article className="card" key={movie.tmdbId}>
                <button type="button" className="cardOpen" onClick={() => setSelected(movie)} aria-label={`Open details for ${movie.title}`} />
                <div className="poster" style={movie.posterUrl ? { backgroundImage: `url(${movie.posterUrl})` } : { background: fallbackPoster }}>
                  <button className={`save ${watchlist.includes(movie.tmdbId) ? "saved" : ""}`} onClick={(e) => { e.stopPropagation(); toggleWatchlist(movie.tmdbId); }} aria-label="Toggle watchlist">{watchlist.includes(movie.tmdbId) ? "✓" : "+"}</button>
                  <div className="rating">★ {rating(movie.tmdbRating)}</div>
                </div>
                <h3>{movie.title}</h3>
                <p>{year(movie.releaseDate)}</p>
              </article>
            ))}
          </div>
        )}
      </section>

      <section className="shell identityPanel">
        <div><div className="eyebrow">WHAT MAKES MOVIE CLUB DIFFERENT</div><h2>Your taste becomes part of the product.</h2></div>
        <div className="featurePills"><span>◉ Movie diary</span><span>♡ Shared watchlists</span><span>◌ Taste matching</span><span>♟ Movie clubs</span><span>▣ Spoiler-safe discussions</span></div>
      </section>

      <footer className="shell footer"><span>Movie Club</span><span>Built as a social layer for movie lovers · Movie data provided by TMDB</span></footer>

      {authOpen && (
        <div className="modalBackdrop" onClick={() => setAuthOpen(false)}>
          <div className="authModal" onClick={(e) => e.stopPropagation()}>
            <button className="close" onClick={() => setAuthOpen(false)} aria-label="Close login dialog">×</button>

            <div className="authLogo">
              <span className="brandMark">M</span>
            </div>

            <div className="eyebrow">MOVIE CLUB</div>

            <h2>
              {authMode === "login"
                ? "Welcome back."
                : "Join the club."}
            </h2>

            <p className="authIntro">
              {authMode === "login"
                ? "Log in to continue building your movie identity."
                : "Create your account and make Movie Club yours."}
            </p>

            {registrationInfo ? (
              <div className="verificationSuccessCard">
                <div className="verificationIcon">✓</div>
                <h3>Verify your email</h3>
                <p>{registrationInfo.message}</p>
                <strong>{registrationInfo.email}</strong>
                {registrationInfo.devVerificationUrl && (
                  <a className="authSubmit devVerifyLink" href={registrationInfo.devVerificationUrl}>Verify this local test account</a>
                )}
                <div className="verificationActions">
                  <button type="button" className="clubSecondary" onClick={resendVerification} disabled={resendBusy}>{resendBusy ? "Sending…" : "Resend verification"}</button>
                  <button type="button" className="authSubmit" onClick={() => { setRegistrationInfo(null); setAuthMode("login"); setAuthError(""); }}>Go to login</button>
                </div>
                {authError && <div className="authError">{authError}</div>}
              </div>
            ) : (<>
              <form className="authForm" onSubmit={submitAuth}>
                {authMode === "register" && (
                  <label>
                    Username
                    <input value={authUsername} onChange={(e) => { setAuthUsername(e.target.value); setUsernameAvailability(null); }} placeholder="Your username" minLength={3} maxLength={50} pattern="[A-Za-z0-9._-]+" required />
                    <span className={`fieldHint ${usernameAvailability ? (usernameAvailability.available ? "available" : "unavailable") : ""}`}>
                      {checkingUsername ? "Checking availability…" : usernameAvailability?.message || "3–50 letters, numbers, dots, underscores or hyphens"}
                    </span>
                  </label>
                )}

                <label>
                  {authMode === "login" ? "Username or email" : "Email"}
                  <input
                    type={authMode === "login" ? "text" : "email"}
                    value={authEmail}
                    onChange={(e) => { setAuthEmail(e.target.value); setEmailAvailability(null); }}
                    placeholder={authMode === "login" ? "Username or you@example.com" : "you@example.com"}
                    autoComplete={authMode === "login" ? "username" : "email"}
                    maxLength={255}
                    required
                  />
                  {authMode === "register" && <span className={`fieldHint ${emailAvailability ? (emailAvailability.available ? "available" : "unavailable") : ""}`}>
                    {checkingEmail ? "Checking email…" : emailAvailability?.message || "We'll send a verification link to this address"}
                  </span>}
                </label>

                <label>
                  Password
                  <input type="password" value={authPassword} onChange={(e) => setAuthPassword(e.target.value)} placeholder="••••••••" minLength={authMode === "register" ? 8 : undefined} maxLength={128} required />
                  {authMode === "register" && <div className="passwordStrength"><div className={`passwordStrengthBar score${Math.min(4,passwordStrength.score)}`}><span /></div><small>{passwordStrength.label}</small></div>}
                </label>

                {authError && <div className="authError">{authError}</div>}

                <button className="authSubmit" disabled={authLoading || (authMode === "register" && (authPassword.length < 8 || usernameAvailability?.available === false || emailAvailability?.available === false))}>
                  {authLoading ? "Please wait…" : authMode === "login" ? "Log in" : "Create account"}
                </button>
              </form>

              <div className="authSwitch">
                {authMode === "login" ? "New to Movie Club?" : "Already have an account?"}
                <button type="button" onClick={() => { setAuthMode(authMode === "login" ? "register" : "login"); setAuthError(""); setRegistrationInfo(null); }}>
                  {authMode === "login" ? "Create account" : "Log in"}
                </button>
              </div>
            </>)}
          </div>
        </div>
      )}


      {aiOpen && (
        <div className="modalBackdrop" onClick={() => setAiOpen(false)}>
          <div className="aiModal" onClick={(e) => e.stopPropagation()}>
            <button className="close" onClick={() => setAiOpen(false)} aria-label="Close AI recommendations">×</button>
            <div className="eyebrow">GEMINI + TMDB</div><h2>AI Movie Concierge</h2>
            <p className="authIntro">Describe your mood, genre, runtime, era, or the kind of movie you want. AI understands the request and TMDB verifies the actual movies.</p><div className="aiPersonalizedHint">✦ Personalized with your watchlist and past Watch Night ratings when available.</div>
            <form className="aiPromptForm" onSubmit={getAiPicks}><textarea value={aiPrompt} onChange={(e)=>setAiPrompt(e.target.value)} placeholder="Something like Interstellar, but easier to follow and great for a group…" required/><button className="primary" disabled={aiLoading}>{aiLoading ? "Thinking…" : "Find my movies"}</button></form>
            {aiExplanation && <p className="aiExplanation">{aiExplanation}</p>}
            {aiMovies.length > 0 && <div className="aiMovieGrid">{aiMovies.map(movie => <button type="button" className="aiMoviePick" key={movie.tmdbId} onClick={()=>{setSelected(movie);setAiOpen(false)}}>{movie.posterUrl?<Image src={movie.posterUrl} alt="" width={58} height={84}/>:<div className="nominationFallback">M</div>}<span><strong>{movie.title}</strong><small>{year(movie.releaseDate)} · ★ {rating(movie.tmdbRating)}</small></span></button>)}</div>}
          </div>
        </div>
      )}

      {selected && (
        <div className="modalBackdrop" onClick={() => setSelected(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <button className="close" onClick={() => setSelected(null)} aria-label="Close movie details">×</button>
            <div className="modalBackdropImage" style={selected.backdropUrl ? { backgroundImage: `linear-gradient(0deg, #13141a 0%, transparent 70%), url(${selected.backdropUrl})` } : undefined} />
            <div className="modalBody">
              <div className="eyebrow">{year(selected.releaseDate)} · ★ {rating(selected.tmdbRating)}</div>
              <h2>{selected.title}</h2>
              <p>{selected.overview || "No overview is available for this title."}</p>
              <button className="primary" onClick={() => toggleWatchlist(selected.tmdbId)}>{watchlist.includes(selected.tmdbId) ? "✓ In your watchlist" : "+ Add to watchlist"}</button>
              <div className="modalHint">Save it to your watchlist, bring it into a club discussion, or nominate it for a Watch Night.</div>
            </div>
          </div>
        </div>
      )}
    </main>
  );
}
