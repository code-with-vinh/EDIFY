import type { Metadata } from "next";
import Link from "next/link";

import { BrandLogo } from "@/components/brand/BrandLogo";
import { createPublicMetadata } from "@/lib/seo";

export const metadata: Metadata = createPublicMetadata({
  title: "Về EDIFY",
  description: "Tìm hiểu cách EDIFY giúp người học xây dựng thói quen và tiến bộ tiếng Anh qua những nhiệm vụ ngắn, rõ ràng và có động lực.",
  path: "/about",
});

export default function AboutPage() {
  return (
    <main className="edify-marketing-page">
      <nav className="edify-marketing-nav" aria-label="Điều hướng chính">
        <Link href="/" className="edify-brand"><BrandLogo /><strong>EDIFY</strong></Link>
        <div className="edify-marketing-nav-links"><Link href="/learn-english">Cách học</Link><Link href="/learn-vocabulary">Từ vựng</Link><Link href="/learn-grammar">Ngữ pháp</Link></div>
      </nav>
      <article className="edify-marketing-article">
        <p className="edify-marketing-eyebrow">Về EDIFY</p>
        <h1>Giúp việc học tiếng Anh trở thành một hành trình dễ bắt đầu</h1>
        <p>EDIFY được xây dựng cho người học muốn tiến bộ đều đặn nhưng không muốn bị choáng ngợp bởi những buổi học quá dài.</p>
        <h2>Học bằng hành động nhỏ</h2>
        <p>Mỗi buổi học tập trung vào một nhiệm vụ rõ ràng: học một nhóm từ, luyện một chủ điểm, nghe một đoạn ngắn hoặc trả lời vài câu hỏi.</p>
        <h2>Nhìn thấy tiến bộ</h2>
        <p>Tiến độ, chuỗi học và phần thưởng giúp bạn nhận ra những bước tiến nhỏ. Kết quả bài học được dùng để định hướng phần nên ôn tiếp theo.</p>
        <h2>Lấy người học làm trung tâm</h2>
        <p>EDIFY ưu tiên ngôn ngữ rõ ràng, thao tác đơn giản và trải nghiệm phù hợp trên máy tính lẫn thiết bị di động.</p>
        <Link href="/register" className="edify-marketing-button is-primary">Bắt đầu học miễn phí</Link>
      </article>
      <footer className="edify-marketing-footer"><span>© {new Date().getFullYear()} EDIFY</span><Link href="/">Trang chủ</Link></footer>
    </main>
  );
}
