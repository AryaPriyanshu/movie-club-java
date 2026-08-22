"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";

export default function VerifyEmailPage() {
  const router = useRouter();
  const [state, setState] = useState<"loading" | "success" | "error">("loading");
  const [message, setMessage] = useState("Verifying your email…");

  useEffect(() => {
    const token = new URLSearchParams(window.location.search).get("token") || "";
    if (!token) {
      const timer = window.setTimeout(() => {
        setState("error");
        setMessage("This verification link is missing its token.");
      }, 0);
      return () => window.clearTimeout(timer);
    }

    fetch(`/backend/api/v1/auth/verify-email?token=${encodeURIComponent(token)}`, {
      method: "POST",
      cache: "no-store",
    })
      .then(async (response) => {
        const result = await response.json().catch(() => null);
        if (!response.ok) throw new Error(result?.message || result?.detail || `Verification failed (${response.status})`);
        return result;
      })
      .then((result) => {
        setState("success");
        setMessage(result?.message || "Email verified. You can now log in.");
      })
      .catch((error) => {
        setState("error");
        setMessage(error instanceof Error ? error.message : "Could not verify this email.");
      });
  }, []);

  return (
    <main className="verificationPage">
      <section className="verificationPageCard">
        <span className="brandMark">M</span>
        <div className="eyebrow">MOVIE CLUB</div>
        <div className={`verificationPageIcon ${state}`}>{state === "loading" ? "…" : state === "success" ? "✓" : "!"}</div>
        <h1>{state === "loading" ? "Verifying email" : state === "success" ? "Email verified" : "Verification problem"}</h1>
        <p>{message}</p>
        <button className="authSubmit" onClick={() => router.push("/")}>{state === "success" ? "Continue to Movie Club" : "Back to Movie Club"}</button>
      </section>
    </main>
  );
}
