"use client";

import { useEffect } from "react";
import Link from "next/link";

export default function GlobalError({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    // Hand off to your error tracker here (Sentry, Datadog, etc.) when configured.
    if (typeof window !== "undefined") {
      console.error("Unhandled UI error", error);
    }
  }, [error]);

  return (
    <main
      style={{
        minHeight: "60vh",
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        justifyContent: "center",
        gap: 16,
        padding: 32,
        textAlign: "center",
      }}
    >
      <h1 style={{ fontSize: 28, margin: 0 }}>Something went wrong</h1>
      <p style={{ maxWidth: 480, color: "#5f574c" }}>
        We hit an unexpected error. The team has been notified. You can try again, or head back to
        your dashboard.
      </p>
      {error?.digest ? (
        <code style={{ fontSize: 12, color: "#888" }}>ref: {error.digest}</code>
      ) : null}
      <div style={{ display: "flex", gap: 12 }}>
        <button
          type="button"
          onClick={() => reset()}
          style={{
            padding: "10px 18px",
            borderRadius: 12,
            background: "#0a0a0a",
            color: "#fff",
            border: 0,
            cursor: "pointer",
          }}
        >
          Try again
        </button>
        <Link
          href="/dashboard"
          style={{
            padding: "10px 18px",
            borderRadius: 12,
            border: "1px solid #e5e5e5",
            color: "#0a0a0a",
            textDecoration: "none",
          }}
        >
          Go to dashboard
        </Link>
      </div>
    </main>
  );
}
