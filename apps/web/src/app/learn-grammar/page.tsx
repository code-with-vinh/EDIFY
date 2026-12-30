import type { Metadata } from "next";
import { BookOpenCheck, ListChecks, Puzzle } from "lucide-react";

import { MarketingLanding } from "@/components/marketing/MarketingLanding";
import { createPublicMetadata } from "@/lib/seo";

export const metadata: Metadata = createPublicMetadata({
  title: "Học ngữ pháp tiếng Anh dễ hiểu",
  description: "Học ngữ pháp tiếng Anh qua giải thích ngắn gọn, ví dụ dễ hiểu và bài luyện thực hành theo trình độ trên EDIFY.",
  path: "/learn-grammar",
  keywords: ["học ngữ pháp tiếng Anh", "ngữ pháp tiếng Anh cơ bản", "bài tập ngữ pháp tiếng Anh"],
});

export default function LearnGrammarPage() {
  return (
    <MarketingLanding
      eyebrow="Học ngữ pháp tiếng Anh"
      title="Hiểu cấu trúc ngữ pháp và dùng được trong tình huống thực tế"
      introduction="Mỗi chủ điểm được chia thành phần giải thích cô đọng, ví dụ rõ ràng và câu hỏi thực hành để bạn học đến đâu dùng được đến đó."
      features={[
        { title: "Giải thích dễ hiểu", description: "Nắm quy tắc cốt lõi mà không phải đọc quá nhiều lý thuyết.", icon: BookOpenCheck },
        { title: "Ví dụ theo ngữ cảnh", description: "Quan sát cách cấu trúc xuất hiện trong câu và tình huống quen thuộc.", icon: Puzzle },
        { title: "Luyện tập ngay", description: "Trả lời câu hỏi ngắn để kiểm tra hiểu biết và củng cố kiến thức.", icon: ListChecks },
      ]}
      steps={[
        "Chọn chủ điểm ngữ pháp phù hợp với trình độ hiện tại.",
        "Đọc giải thích và quan sát các ví dụ trong ngữ cảnh.",
        "Hoàn thành bài luyện, xem kết quả và học lại phần còn nhầm lẫn.",
      ]}
    />
  );
}
