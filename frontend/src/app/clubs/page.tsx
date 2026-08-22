"use client";

import { FormEvent, useEffect, useMemo, useState } from "react";
import NotificationBell from "../../components/NotificationBell";
import { useRouter } from "next/navigation";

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

export default function ClubsPage() {
  const router = useRouter();
  const [clubs, setClubs] = useState<Club[]>([]);
  const [myClubs, setMyClubs] = useState<Club[]>([]);
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState("");
  const [loading, setLoading] = useState(true);
  const [creating, setCreating] = useState(false);
  const [createOpen, setCreateOpen] = useState(false);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [visibility, setVisibility] = useState<"PUBLIC"|"INVITE_ONLY">("PUBLIC");
  const [watchRoomAccess, setWatchRoomAccess] = useState<"MEMBERS"|"INVITE_ONLY">("MEMBERS");
  const [error, setError] = useState("");

  async function loadClubs() {
    try {
      const response = await fetch("/backend/api/v1/clubs", {
        cache: "no-store",
      });

      if (!response.ok) {
        throw new Error(`Could not load clubs (${response.status})`);
      }

      setClubs(await response.json());
    } catch (e) {
      setError(e instanceof Error ? e.message : "Could not load clubs");
    } finally {
      setLoading(false);
    }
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
    const timer = window.setTimeout(() => {
      void loadClubs();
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
          void loadMyClubs();
        })
        .catch(() => {
          setToken("");
          setUser(null);
          setMyClubs([]);
        });
    }, 0);

    return () => window.clearTimeout(timer);
  }, []);

  const joinedIds = useMemo(
    () => new Set(myClubs.map((club) => club.id)),
    [myClubs]
  );

  async function createClub(event: FormEvent) {
    event.preventDefault();

    if (!token) {
      router.push("/");
      return;
    }

    setError("");
    setCreating(true);

    try {
      const response = await fetch("/backend/api/v1/clubs", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          name: name.trim(),
          description: description.trim(),
          visibility,
          watchRoomAccess,
        }),
      });

      const result = await response.json().catch(() => null);

      if (!response.ok) {
        throw new Error(
          result?.message ||
          result?.detail ||
          `Could not create club (${response.status})`
        );
      }

      setName("");
      setDescription("");
      setVisibility("PUBLIC");
      setWatchRoomAccess("MEMBERS");
      setCreateOpen(false);

      await Promise.all([
        loadClubs(),
        loadMyClubs(),
      ]);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Could not create club");
    } finally {
      setCreating(false);
    }
  }

  async function joinClub(id: number) {
    if (!token) {
      router.push("/");
      return;
    }

    setError("");

    const response = await fetch(
      `/backend/api/v1/clubs/${id}/join`,
      {
        method: "POST",
      }
    );

    if (!response.ok) {
      const result = await response.json().catch(() => null);
      setError(result?.message || result?.detail || "Could not join this club.");
      return;
    }

    await Promise.all([
      loadClubs(),
      loadMyClubs(),
    ]);
  }

  async function leaveClub(id: number) {
    if (!token) return;

    setError("");

    const response = await fetch(
      `/backend/api/v1/clubs/${id}/membership`,
      {
        method: "DELETE",
      }
    );

    if (!response.ok) {
      const result = await response.json().catch(() => null);

      setError(
        result?.message ||
        result?.detail ||
        "Could not leave this club."
      );

      return;
    }

    await Promise.all([
      loadClubs(),
      loadMyClubs(),
    ]);
  }

  async function logout() {
    await fetch("/backend/api/v1/auth/logout", { method: "POST" }).catch(() => undefined);
    window.dispatchEvent(new Event("movieclub-auth-changed"));
    setToken("");
    setUser(null);
    setMyClubs([]);
  }

  return (
    <main className="clubsPage">
      <nav className="nav shell clubsNav">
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
          <div className="accountArea">
            <button type="button" className="profileBubble" aria-label="Open account menu" aria-haspopup="menu">
              {user.username.charAt(0).toUpperCase()}
            </button>

            <div className="accountCard">
              <strong>{user.username}</strong>
              <span>{user.email}</span>
              <span>{myClubs.length} clubs</span>
              <button onClick={() => router.push("/profile")}>Edit profile</button>
              <button onClick={logout}>Log out</button>
            </div>
          </div>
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

      <section className="clubsHero shell">
        <div>
          <div className="eyebrow">MOVIE CLUB COMMUNITIES</div>

          <h1>Movies are better when you have people to talk about them with.</h1>

          <p>
            Join communities around genres, directors, franchises and
            everything else you love about movies.
          </p>
        </div>

        <button
          className="primary createClubButton"
          onClick={() => {
            if (!user) {
              router.push("/");
              return;
            }

            setCreateOpen(true);
          }}
        >
          + Create a club
        </button>
      </section>

      {error && (
        <div className="shell clubsError">
          {error}
        </div>
      )}

      {user && myClubs.length > 0 && (
        <section className="shell clubsSection">
          <div className="sectionHead">
            <div>
              <div className="eyebrow">YOUR COMMUNITIES</div>
              <h2>My Clubs</h2>
            </div>
          </div>

          <div className="clubGrid">
            {myClubs.map((club) => (
              <article
                className="clubCard joinedClubCard clickableClub"
                key={club.id}
              >
                <button type="button" className="clubCardOpen" onClick={() => router.push(`/clubs/${club.slug}`)} aria-label={`Open ${club.name}`} />
                <div className="clubIcon">
                  {club.name.charAt(0).toUpperCase()}
                </div>

                <div className="clubCardBody">
                  <div className="clubTopLine">
                    <h3>{club.name}</h3>
                    <span className="joinedBadge">Joined</span>
                  </div>

                  <p>{club.description}</p>

                  <div className="clubMeta">
                    <span>♟ {club.memberCount} members</span>
                    <span>#{club.slug}</span>
                    <span className={`privacyBadge ${club.visibility === "INVITE_ONLY" ? "private" : "public"}`}>{club.visibility === "INVITE_ONLY" ? "🔒 Invite-only" : "◎ Public"}</span>
                  </div>

                  {club.createdBy === user.id ? (
                    <span className="ownerBadge">You own this club</span>
                  ) : (
                    <button
                      className="clubSecondary"
                      onClick={(e) => {
                        e.stopPropagation();
                        leaveClub(club.id);
                      }}
                    >
                      Leave club
                    </button>
                  )}
                </div>
              </article>
            ))}
          </div>
        </section>
      )}

      <section className="shell clubsSection">
        <div className="sectionHead">
          <div>
            <div className="eyebrow">DISCOVER PEOPLE WITH YOUR TASTE</div>
            <h2>Explore Clubs</h2>
          </div>
        </div>

        {loading ? (
          <div className="clubGrid">
            {Array.from({ length: 6 }).map((_, i) => (
              <div className="clubSkeleton" key={i} />
            ))}
          </div>
        ) : clubs.length === 0 ? (
          <div className="emptyClubs">
            <div className="emptyClubIcon">♟</div>
            <h2>Be the first to start a Movie Club.</h2>
            <p>
              Create a community for horror fans, Nolan devotees,
              international cinema, animation, or anything else.
            </p>

            <button
              className="primary"
              onClick={() => {
                if (!user) {
                  router.push("/");
                  return;
                }

                setCreateOpen(true);
              }}
            >
              Create the first club
            </button>
          </div>
        ) : (
          <div className="clubGrid">
            {clubs.map((club) => {
              const joined = joinedIds.has(club.id);

              return (
                <article
                  className="clubCard clickableClub"
                  key={club.id}
                >
                  <button type="button" className="clubCardOpen" onClick={() => router.push(`/clubs/${club.slug}`)} aria-label={`Open ${club.name}`} />
                  <div className="clubIcon">
                    {club.name.charAt(0).toUpperCase()}
                  </div>

                  <div className="clubCardBody">
                    <div className="clubTopLine">
                      <h3>{club.name}</h3>

                      {joined && (
                        <span className="joinedBadge">
                          Joined
                        </span>
                      )}
                    </div>

                    <p>{club.description}</p>

                    <div className="clubMeta">
                      <span>♟ {club.memberCount} members</span>
                      <span>#{club.slug}</span>
                    </div>

                    {!joined && (
                      <button
                        className="clubJoin"
                        onClick={(e) => {
                          e.stopPropagation();
                          joinClub(club.id);
                        }}
                      >
                        {user ? "Join club" : "Log in to join"}
                      </button>
                    )}
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </section>

      <footer className="shell footer">
        <span>Movie Club</span>
        <span>Find your people. Find your movies.</span>
      </footer>

      {createOpen && (
        <div
          className="modalBackdrop"
          onClick={() => setCreateOpen(false)}
        >
          <div
            className="authModal"
            onClick={(e) => e.stopPropagation()}
          >
            <button
              className="close"
              onClick={() => setCreateOpen(false)}
              aria-label="Close create club dialog"
            >
              ×
            </button>

            <div className="eyebrow">CREATE A COMMUNITY</div>
            <h2>Start a Movie Club.</h2>

            <p className="authIntro">
              Give movie lovers a place to discover, discuss and
              experience films together.
            </p>

            <form className="authForm" onSubmit={createClub}>
              <label>
                Club name
                <input
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="e.g. Midnight Horror Club"
                  minLength={3}
                  maxLength={100}
                  required
                />
              </label>

              <label>
                Description
                <textarea
                  className="clubTextarea"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="What kind of movies and conversations belong here?"
                  required
                />
              </label>

              <label>
                Club privacy
                <select value={visibility} onChange={e=>setVisibility(e.target.value as "PUBLIC"|"INVITE_ONLY")}>
                  <option value="PUBLIC">Public — listed in Explore Clubs</option>
                  <option value="INVITE_ONLY">Private / invite-only — hidden from Explore Clubs</option>
                </select>
              </label>

              <label>
                Watch Room access
                <select value={watchRoomAccess} onChange={e=>setWatchRoomAccess(e.target.value as "MEMBERS"|"INVITE_ONLY")}>
                  <option value="MEMBERS">All club members</option>
                  <option value="INVITE_ONLY">Invite-only members + moderators</option>
                </select>
                <span className="fieldHint">Invite-only members are people who joined through a club invite link.</span>
              </label>

              <button
                className="authSubmit"
                disabled={creating}
              >
                {creating ? "Creating…" : "Create club"}
              </button>
            </form>
          </div>
        </div>
      )}
    </main>
  );
}
