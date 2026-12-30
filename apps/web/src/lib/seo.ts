import type { Metadata } from "next";

export const SITE_NAME = "EDIFY";
export const SITE_URL = process.env.NEXT_PUBLIC_SITE_URL ?? "https://www.edify.io.vn";
export const DEFAULT_DESCRIPTION =
  "Học từ vựng, ngữ pháp, nghe và đọc tiếng Anh qua nhiệm vụ tương tác, lộ trình cá nhân hóa và phần thưởng cùng EDIFY.";

type PublicMetadataOptions = {
  title: string;
  description: string;
  path: string;
  keywords?: string[];
};

export function createPublicMetadata({
  title,
  description,
  path,
  keywords,
}: PublicMetadataOptions): Metadata {
  const canonicalPath = path === "/" ? "/" : path.replace(/\/$/, "");

  return {
    title,
    description,
    keywords,
    alternates: { canonical: canonicalPath },
    robots: {
      index: true,
      follow: true,
      googleBot: {
        index: true,
        follow: true,
        "max-image-preview": "large",
        "max-snippet": -1,
        "max-video-preview": -1,
      },
    },
    openGraph: {
      type: "website",
      locale: "vi_VN",
      url: canonicalPath,
      siteName: SITE_NAME,
      title,
      description,
      images: [
        {
          url: "/opengraph-image",
          width: 1200,
          height: 630,
          alt: `${SITE_NAME} - Học tiếng Anh qua nhiệm vụ tương tác`,
        },
      ],
    },
    twitter: {
      card: "summary_large_image",
      title,
      description,
      images: ["/opengraph-image"],
    },
  };
}
