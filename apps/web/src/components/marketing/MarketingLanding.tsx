import type { LucideIcon } from "lucide-react";
import { ArrowRight, CheckCircle2 } from "lucide-react";
import Link from "next/link";

import { BrandLogo } from "@/components/brand/BrandLogo";

type Feature = {
  title: string;
  description: string;
  icon: LucideIcon;
};

type MarketingLandingProps = {
  eyebrow: string;
  title: string;
  introduction: string;
  features: Feature[];
  steps: string[];
};

export function MarketingLanding({ eyebrow, title, introduction, features, steps }: MarketingLandingProps) {
  return (
    <main className="edify-marketing-page">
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

      <header className="edify-marketing-hero">
        <p className="edify-marketing-eyebrow">{eyebrow}</p>
        <h1>{title}</h1>
        <p>{introduction}</p>
        <Link href="/register" className="edify-marketing-button is-primary">
          Bắt đầu học miễn phí <ArrowRight size={18} aria-hidden="true" />
        </Link>
      </header>

      <section className="edify-marketing-section" aria-labelledby="benefits-heading">
        <div className="edify-marketing-section-heading">
          <div>
            <p className="edify-marketing-eyebrow">Học có định hướng</p>
            <h2 id="benefits-heading">Những gì bạn nhận được</h2>
          </div>
        </div>
        <div className="edify-marketing-card-grid">
          {features.map(({ title: featureTitle, description, icon: Icon }) => (
            <article className="edify-marketing-card is-static" key={featureTitle}>
              <Icon size={28} aria-hidden="true" />
              <h3>{featureTitle}</h3>
              <p>{description}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="edify-marketing-section edify-marketing-steps" aria-labelledby="steps-heading">
        <div className="edify-marketing-section-heading">
          <div>
            <p className="edify-marketing-eyebrow">Bắt đầu đơn giản</p>
            <h2 id="steps-heading">Một buổi học trên EDIFY</h2>
          </div>
        </div>
        <ol>
          {steps.map((step) => (
            <li key={step}><CheckCircle2 size={22} aria-hidden="true" /><span>{step}</span></li>
          ))}
        </ol>
      </section>

      <section className="edify-marketing-cta">
        <h2>Sẵn sàng cho nhiệm vụ đầu tiên?</h2>
        <p>Tạo tài khoản, chọn mục tiêu và bắt đầu với một bài học vừa sức.</p>
        <Link href="/register" className="edify-marketing-button is-primary">Tạo tài khoản miễn phí</Link>
      </section>

      <footer className="edify-marketing-footer">
        <span>© {new Date().getFullYear()} EDIFY</span>
        <Link href="/">Trang chủ</Link>
        <Link href="/about">Về chúng tôi</Link>
      </footer>
    </main>
  );
}
