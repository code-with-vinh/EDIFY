import { NextRequest, NextResponse } from "next/server";

const learnerRoutes = [
  "/account",
  "/achievements",
  "/avatar",
  "/bookmarks",
  "/dashboard",
  "/friends",
  "/grammar",
  "/leaderboard",
  "/listening",
  "/onboarding",
  "/preferences",
  "/progress",
  "/quiz",
  "/reading",
  "/subscription/checkout",
  "/vocabulary",
  "/vocabulary-review",
];

const staffRoutes = ["/admin/content"];
const adminRoutes = ["/admin/avatar-items", "/admin/payments", "/admin/placement"];
const authRoutes = ["/login", "/register"];

function startsWithAny(pathname: string, routes: string[]) {
  return routes.some((route) => pathname === route || pathname.startsWith(`${route}/`));
}

function rolesFromRequest(request: NextRequest) {
  const raw = request.cookies.get("edify.roles")?.value ?? "";
  return new Set(raw.split(",").filter(Boolean));
}

export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl;
  const signedIn = request.cookies.get("edify.session")?.value === "signed-in";
  const roles = rolesFromRequest(request);

  if (signedIn && startsWithAny(pathname, authRoutes)) {
    return NextResponse.redirect(new URL(roles.has("STAFF") || roles.has("ADMIN") ? "/admin/content" : "/dashboard", request.url));
  }

  const needsLearner = startsWithAny(pathname, learnerRoutes);
  const needsStaff = startsWithAny(pathname, staffRoutes);
  const needsAdmin = startsWithAny(pathname, adminRoutes);

  if (
    (needsLearner && !roles.has("STUDENT")) ||
    (needsStaff && !roles.has("STAFF") && !roles.has("ADMIN")) ||
    (needsAdmin && !roles.has("ADMIN"))
  ) {
    const loginUrl = new URL("/login", request.url);
    loginUrl.searchParams.set("next", pathname);
    return NextResponse.redirect(loginUrl);
  }

  return NextResponse.next();
}

export const config = {
  matcher: ["/((?!api|_next/static|_next/image|favicon.ico|.*\\.(?:png|jpg|jpeg|gif|webp|svg|ico|css|js|map|txt)$).*)"],
};
