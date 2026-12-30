import type { NextConfig } from "next";

const productionApiBase = "https://api.edify.io.vn";

function resolveApiBase() {
  const configured = process.env.NEXT_PUBLIC_API_BASE_URL ?? process.env.NEXT_PUBLIC_API_URL;
  if (!configured) {
    return productionApiBase;
  }

  if (process.env.NODE_ENV === "production" && configured.includes("localhost")) {
    return productionApiBase;
  }

  return configured;
}

const apiBase = resolveApiBase();

// Build a Content-Security-Policy that allows self + the configured API origin.
// Inline styles are still required by Ant Design's runtime; report-only first
// in production until you confirm there are no regressions, then enforce.
function buildCsp(): string {
  let apiOrigin = "";
  try {
    apiOrigin = new URL(apiBase).origin;
  } catch {
    apiOrigin = "";
  }
  const connect = ["'self'", apiOrigin].filter(Boolean).join(" ");
  return [
    "default-src 'self'",
    "base-uri 'self'",
    "object-src 'none'",
    "frame-ancestors 'none'",
    "img-src 'self' data: blob: https:",
    "media-src 'self' https://res.cloudinary.com https:",
    "font-src 'self' data:",
    "style-src 'self' 'unsafe-inline'",
    // Next 16 + React 19 still needs unsafe-inline for hydration/dev. Keep tight in prod.
    "script-src 'self' 'unsafe-inline'",
    `connect-src ${connect}`,
    "form-action 'self'",
    "upgrade-insecure-requests",
  ].join("; ");
}

// Stricter candidate policy used in Report-Only mode (P1-07). Drops
// script-src 'unsafe-inline' to surface what would break before enforcing it (P2-09).
function buildStrictCsp(): string {
  let apiOrigin = "";
  try {
    apiOrigin = new URL(apiBase).origin;
  } catch {
    apiOrigin = "";
  }
  const connect = ["'self'", apiOrigin].filter(Boolean).join(" ");
  return [
    "default-src 'self'",
    "base-uri 'self'",
    "object-src 'none'",
    "frame-ancestors 'none'",
    "img-src 'self' data: blob: https:",
    "media-src 'self' https://res.cloudinary.com https:",
    "font-src 'self' data:",
    "style-src 'self' 'unsafe-inline'",
    "script-src 'self'",
    `connect-src ${connect}`,
    "form-action 'self'",
    "upgrade-insecure-requests",
  ].join("; ");
}

const securityHeaders = [
  { key: "Strict-Transport-Security", value: "max-age=31536000; includeSubDomains; preload" },
  { key: "X-Content-Type-Options", value: "nosniff" },
  { key: "X-Frame-Options", value: "DENY" },
  { key: "Referrer-Policy", value: "no-referrer" },
  { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=(), payment=()" },
  { key: "Cross-Origin-Opener-Policy", value: "same-origin" },
  { key: "Cross-Origin-Resource-Policy", value: "same-site" },
  { key: "Content-Security-Policy", value: buildCsp() },
  // Report-only: a stricter policy WITHOUT script-src 'unsafe-inline'. Violations
  // are reported (browser console / report endpoint) without blocking, so we can
  // confirm the app works under the tighter policy before enforcing it (P2-09).
  { key: "Content-Security-Policy-Report-Only", value: buildStrictCsp() },
];

const nextConfig: NextConfig = {
  // Standalone output enables minimal Docker images (`node server.js`) without copying node_modules.
  output: "standalone",
  poweredByHeader: false,
  reactStrictMode: true,
  devIndicators: false,
  productionBrowserSourceMaps: false,
  async headers() {
    return [
      {
        source: "/:path*",
        headers: securityHeaders,
      },
    ];
  },
};

export default nextConfig;
