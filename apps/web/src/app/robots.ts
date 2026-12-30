import type { MetadataRoute } from "next";

import { SITE_URL } from "@/lib/seo";

export default function robots(): MetadataRoute.Robots {
  return {
    rules: {
      userAgent: "*",
      allow: ["/", "/learn-english", "/learn-vocabulary", "/learn-grammar", "/about"],
      disallow: [
        "/account/",
        "/admin/",
        "/api/",
        "/avatar/",
        "/bookmarks/",
        "/dashboard/",
        "/friends/",
        "/leaderboard/",
        "/onboarding/",
        "/preferences/",
        "/progress/",
        "/quiz/",
        "/subscription/checkout",
        "/vocabulary/learn/",
        "/vocabulary/quiz-practice/",
        "/vocabulary-review/",
      ],
    },
    sitemap: `${SITE_URL}/sitemap.xml`,
    host: SITE_URL,
  };
}
