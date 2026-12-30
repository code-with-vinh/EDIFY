import type { Metadata } from "next";
import { Brain, Layers3, RefreshCcw } from "lucide-react";

import { MarketingLanding } from "@/components/marketing/MarketingLanding";
import { createPublicMetadata } from "@/lib/seo";

export const metadata: Metadata = createPublicMetadata({
  title: "Học từ vựng tiếng Anh theo chủ đề",
  description: "Học từ vựng tiếng Anh theo chủ đề bằng flashcard, phát âm, câu đố và ôn tập có định hướng cùng EDIFY.",
  path: "/learn-vocabulary",
  keywords: ["học từ vựng tiếng Anh", "từ vựng tiếng Anh theo chủ đề", "flashcard tiếng Anh"],
});

export default function LearnVocabularyPage() {
  return (
    <MarketingLanding
      eyebrow="Học từ vựng tiếng Anh"
      title="Ghi nhớ từ vựng bằng ngữ cảnh, luyện tập và ôn lại"
      introduction="Thay vì đọc một danh sách dài, bạn học từ theo chủ đề, kiểm tra mức độ ghi nhớ và quay lại đúng những từ còn chưa chắc."
      features={[
        { title: "Chủ đề thực tế", description: "Tập trung vào nhóm từ phù hợp với mục tiêu học tập và giao tiếp.", icon: Layers3 },
        { title: "Flashcard chủ động", description: "Tự đánh giá đã biết hoặc chưa biết để buổi học sát với khả năng.", icon: Brain },
        { title: "Ôn tập có trọng tâm", description: "Luyện lại những từ khó qua câu hỏi ngắn thay vì bắt đầu lại từ đầu.", icon: RefreshCcw },
      ]}
      steps={[
        "Chọn chủ đề và số lượng từ phù hợp với thời gian của bạn.",
        "Học nghĩa, phát âm và phản hồi mức độ ghi nhớ trên flashcard.",
        "Làm câu đố ngắn rồi ôn lại các từ trả lời chưa đúng.",
      ]}
    />
  );
}
