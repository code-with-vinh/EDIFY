import { ImageResponse } from "next/og";

export const alt = "EDIFY - Học tiếng Anh qua nhiệm vụ tương tác";
export const size = { width: 1200, height: 630 };
export const contentType = "image/png";

export default function OpenGraphImage() {
  return new ImageResponse(
    <div
      style={{
        width: "100%",
        height: "100%",
        display: "flex",
        flexDirection: "column",
        justifyContent: "center",
        padding: "72px 84px",
        background: "linear-gradient(135deg, #fffaf0 0%, #f6f1bc 52%, #f0a868 100%)",
        color: "#3e2818",
        fontFamily: "sans-serif",
      }}
    >
      <div style={{ display: "flex", alignItems: "center", gap: 20, fontSize: 34, fontWeight: 800 }}>
        <div
          style={{
            display: "flex",
            width: 70,
            height: 70,
            alignItems: "center",
            justifyContent: "center",
            border: "4px solid #3e2818",
            borderRadius: 12,
            background: "#788417",
            color: "white",
          }}
        >E</div>
        EDIFY
      </div>
      <div style={{ maxWidth: 960, marginTop: 48, fontSize: 72, fontWeight: 900, lineHeight: 1.08 }}>
        Học tiếng Anh qua nhiệm vụ tương tác
      </div>
      <div style={{ marginTop: 32, fontSize: 30, color: "#73360b" }}>
        Từ vựng · Ngữ pháp · Nghe · Đọc · Phần thưởng
      </div>
    </div>,
    size,
  );
}
