import Link from "next/link";

export default function NotFound() {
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
      <h1 style={{ fontSize: 32, margin: 0 }}>404 — Not found</h1>
      <p style={{ maxWidth: 480, color: "#5f574c" }}>
        The page you are looking for does not exist or has been moved.
      </p>
      <Link
        href="/"
        style={{
          padding: "10px 18px",
          borderRadius: 12,
          background: "#0a0a0a",
          color: "#fff",
          textDecoration: "none",
        }}
      >
        Back to home
      </Link>
    </main>
  );
}
