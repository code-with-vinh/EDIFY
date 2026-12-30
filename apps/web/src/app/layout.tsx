import type { Metadata } from "next";
import { Lexend } from "next/font/google";
import localFont from "next/font/local";
import "antd/dist/reset.css";
import "./globals.css";

import { DEFAULT_DESCRIPTION, SITE_NAME, SITE_URL } from "@/lib/seo";

const titleFont = localFont({
  src: "../../public/SVN-Determination Sans 1/SVN-Determination Sans.otf",
  variable: "--font-title",
  display: "swap",
});

const mainFont = Lexend({
  weight: ["300", "400", "500", "600", "700"],
  subsets: ["vietnamese", "latin"],
  variable: "--font-main",
  display: "swap",
});

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  applicationName: SITE_NAME,
  title: {
    default: "EDIFY – Học tiếng Anh qua nhiệm vụ tương tác",
    template: "%s | EDIFY",
  },
  description: DEFAULT_DESCRIPTION,
  category: "education",
  creator: SITE_NAME,
  publisher: SITE_NAME,
  verification: process.env.GOOGLE_SITE_VERIFICATION
    ? { google: process.env.GOOGLE_SITE_VERIFICATION }
    : undefined,
  formatDetection: {
    email: false,
    address: false,
    telephone: false,
  },
  icons: {
    icon: [
      { url: "/Logo.png", type: "image/png", sizes: "900x900" },
    ],
    shortcut: "/Logo.png",
    apple: [
      { url: "/Logo.png", type: "image/png", sizes: "900x900" },
    ],
  },
  // Protected application routes inherit noindex. Public landing pages explicitly opt in.
  robots: {
    index: false,
    follow: false,
    noarchive: true,
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="vi"
      className={`${titleFont.variable} ${mainFont.variable} h-full antialiased`}
    >
      <body className="min-h-full flex flex-col">{children}</body>
    </html>
  );
}
