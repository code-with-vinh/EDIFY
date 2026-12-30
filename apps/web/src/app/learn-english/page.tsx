import type { Metadata } from "next";
import { ChartNoAxesColumnIncreasing, Map, Trophy } from "lucide-react";

import { MarketingLanding } from "@/components/marketing/MarketingLanding";
import { createPublicMetadata } from "@/lib/seo";

export const metadata: Metadata = createPublicMetadata({
  title: "Học tiếng Anh online theo lộ trình",
  description: "Học tiếng Anh online theo lộ trình cá nhân với bài luyện từ vựng, nghe, đọc và ngữ pháp ngắn gọn trên EDIFY.",
  path: "/learn-english",
  keywords: ["học tiếng Anh online", "lộ trình học tiếng Anh", "ứng dụng học tiếng Anh"],
});

export default function LearnEnglishPage() {
  return (
    <MarketingLanding
      eyebrow="Lộ trình học tiếng Anh"
      title="Tiến bộ đều đặn bằng những nhiệm vụ tiếng Anh vừa sức"
      introduction="EDIFY kết hợp các kỹ năng trong một lộ trình rõ ràng, giúp bạn biết nên học gì tiếp theo và nhìn thấy tiến bộ sau mỗi buổi học."
      features={[
        { title: "Lộ trình rõ ràng", description: "Chọn kỹ năng và tiếp tục từ đúng nơi bạn đã dừng lại.", icon: Map },
        { title: "Tiến độ dễ theo dõi", description: "Xem hoạt động, kết quả và chuỗi học để duy trì nhịp độ.", icon: ChartNoAxesColumnIncreasing },
        { title: "Động lực mỗi ngày", description: "Hoàn thành nhiệm vụ, nhận Bánh Mì và mở khóa phần thưởng avatar.", icon: Trophy },
      ]}
      steps={[
        "Chọn mục tiêu và kỹ năng bạn muốn cải thiện.",
        "Hoàn thành một nhiệm vụ học ngắn trong ngày.",
        "Xem kết quả, ôn lại phần chưa chắc và tiếp tục lộ trình.",
      ]}
    />
  );
}
