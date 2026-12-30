import type { Metadata } from "next";
import Link from "next/link";
import { ArrowRight, BookOpenText, Headphones, Mic2, RotateCcw, UserPlus } from "lucide-react";

import { BrandLogo } from "@/components/brand/BrandLogo";
import { HomeRedirect } from "@/components/home/HomeRedirect";
import { createPublicMetadata, DEFAULT_DESCRIPTION, SITE_NAME, SITE_URL } from "@/lib/seo";

export const metadata: Metadata = createPublicMetadata({
  title: "EDIFY – Học tiếng Anh qua nhiệm vụ tương tác",
  description: DEFAULT_DESCRIPTION,
  path: "/",
  keywords: [
    "học tiếng Anh online",
    "học từ vựng tiếng Anh",
    "luyện nghe tiếng Anh",
    "luyện ngữ pháp tiếng Anh",
  ],
});

const jsonLd = {
  "@context": "https://schema.org",
  "@graph": [
    {
      "@type": "Organization",
      "@id": `${SITE_URL}/#organization`,
      name: SITE_NAME,
      url: SITE_URL,
      logo: `${SITE_URL}/Logo.png`,
    },
    {
      "@type": "WebSite",
      "@id": `${SITE_URL}/#website`,
      url: SITE_URL,
      name: SITE_NAME,
      description: DEFAULT_DESCRIPTION,
      inLanguage: "vi-VN",
      publisher: { "@id": `${SITE_URL}/#organization` },
    },
    {
      "@type": "SoftwareApplication",
      name: SITE_NAME,
      applicationCategory: "EducationalApplication",
      operatingSystem: "Web",
      url: SITE_URL,
      description: DEFAULT_DESCRIPTION,
      offers: {
        "@type": "Offer",
        price: "0",
        priceCurrency: "VND",
      },
    },
  ],
};

const learningLinks = [
  {
    href: "/learn-vocabulary",
    title: "Học từ vựng",
    description: "Ghi nhớ từ theo chủ đề bằng flashcard, ôn tập và câu đố ngắn.",
  },
  {
    href: "/learn-grammar",
    title: "Học ngữ pháp",
    description: "Nắm cấu trúc quan trọng qua giải thích ngắn và bài luyện thực tế.",
  },
  {
    href: "/learn-english",
    title: "Lộ trình tiếng Anh",
    description: "Kết hợp từ vựng, nghe, đọc và ngữ pháp theo nhịp học của bạn.",
  },
];

export default function Home() {
  return (
    <main className="edify-home-page">
      <HomeRedirect />
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd).replace(/</g, "\\u003c") }}
      />

      <nav className="edify-marketing-nav" aria-label="Điều hướng chính">
        <Link href="/" className="edify-brand" aria-label="EDIFY - Trang chủ">
          <BrandLogo />
          <strong>EDIFY</strong>
        </Link>
        <div className="edify-marketing-nav-links">
          <Link href="/learn-english">Cách học</Link>
          <Link href="/learn-vocabulary">Từ vựng</Link>
          <Link href="/learn-grammar">Ngữ pháp</Link>
          <Link href="/about">Về EDIFY</Link>
        </div>
      </nav>

      <section className="edify-home-panel">
        <div className="edify-home-copy">
          <p className="edify-marketing-eyebrow">Học mỗi ngày · Tiến bộ từng nhiệm vụ</p>
          <h1 className="edify-home-title">Học tiếng Anh như đang khám phá một thành phố.</h1>
          <p className="edify-home-subtitle">
            EDIFY biến từ vựng, nghe, đọc và ngữ pháp thành những nhiệm vụ ngắn, dễ bắt đầu. Bạn xây dựng
            thói quen học, theo dõi tiến độ và nhận phần thưởng cho từng bước tiến bộ.
          </p>
          <div className="edify-home-ctas">
            <Link href="/register" className="edify-marketing-button is-primary">
              <UserPlus size={18} aria-hidden="true" /> Bắt đầu miễn phí
            </Link>
            <Link href="/login" className="edify-marketing-button">
              Đăng nhập <ArrowRight size={18} aria-hidden="true" />
            </Link>
          </div>
        </div>
        <div className="edify-home-preview" aria-label="Các tính năng học tập nổi bật">
          {[
            { word: "Thành phố kỹ năng", icon: Headphones, copy: "Chọn một kỹ năng và bắt đầu nhiệm vụ" },
            { word: "Phần thưởng avatar", icon: Mic2, copy: "Dùng Bánh Mì kiếm được để tùy chỉnh nhân vật" },
            { word: "Chuỗi học mỗi ngày", icon: RotateCcw, copy: "Giữ nhịp học bằng các bài luyện vừa sức" },
          ].map(({ word, icon: Icon, copy }) => (
            <article className="edify-home-preview-row" key={word}>
              <span className="edify-home-preview-icon"><Icon size={18} aria-hidden="true" /></span>
              <div><strong>{word}</strong><p>{copy}</p></div>
            </article>
          ))}
        </div>
      </section>

      <section className="edify-marketing-section" aria-labelledby="learning-heading">
        <div className="edify-marketing-section-heading">
          <BookOpenText size={28} aria-hidden="true" />
          <div>
            <p className="edify-marketing-eyebrow">Một nơi cho bốn kỹ năng</p>
            <h2 id="learning-heading">Chọn cách học phù hợp với mục tiêu của bạn</h2>
          </div>
        </div>
        <div className="edify-marketing-card-grid">
          {learningLinks.map((item) => (
            <Link href={item.href} className="edify-marketing-card" key={item.href}>
              <h3>{item.title}</h3><p>{item.description}</p><span>Tìm hiểu thêm →</span>
            </Link>
          ))}
        </div>
      </section>

      <footer className="edify-marketing-footer">
        <span>© {new Date().getFullYear()} EDIFY</span>
        <Link href="/about">Về chúng tôi</Link>
      </footer>
    </main>
  );
}
