# EDIFY

> Đây là bản công khai của một dự án nhóm. Dự án được phát triển trong repo gốc của nhóm
> với khoảng 60 commit, hoàn thành tháng 7/2026. Lịch sử commit không được đưa sang,
> nên repo này chỉ chứa mã nguồn ở phiên bản cuối.

Nền tảng học tiếng Anh theo phong cách game hóa. Người học làm bài kiểm tra đầu vào, nhận lộ trình phù hợp với trình độ, luyện từng kỹ năng qua các nhiệm vụ ngắn và tích điểm để đổi trang phục cho nhân vật.

Trang web: https://www.edify.io.vn

## Tính năng

**Người học**

- Kiểm tra trình độ thích ứng: độ khó câu hỏi thay đổi theo câu trả lời, kết quả xếp theo thang A1 đến C2 cho từng kỹ năng
- Luyện từ vựng (flashcard, quiz, ôn tập), ngữ pháp, nghe và đọc
- Dashboard pixel-art hiển thị tiến độ, chuỗi ngày học và mục tiêu trong tuần
- Bảng xếp hạng, thành tựu, kết bạn
- Cửa hàng trang phục cho avatar, mua bằng tiền thưởng trong ứng dụng
- Gói thuê bao, thanh toán chuyển khoản qua SePay

**Quản trị**

- Soạn, duyệt và xuất bản nội dung học theo vai trò STAFF và ADMIN
- Nhập nội dung hàng loạt từ file, có bước xem trước và báo lỗi từng dòng
- Quản lý thanh toán, câu hỏi kiểm tra đầu vào, vật phẩm avatar và báo cáo

## Công nghệ

| Phần | Công nghệ |
|---|---|
| Frontend | Next.js 16, React 19, TypeScript, Ant Design, Tailwind CSS 4 |
| Backend | Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Flyway |
| Cơ sở dữ liệu | PostgreSQL 16 |
| Dịch vụ ngoài | SePay (thanh toán), Cloudinary (ảnh avatar), SMTP (email) |
| Kiểm thử | JUnit, Vitest, Testing Library, fast-check, Playwright |

## Cấu trúc

```text
apps/
  api/    REST API (Spring Boot)
  web/    Giao diện (Next.js)
```

## Chạy trên máy

Cần có Docker và Node.js.

1. Khởi động PostgreSQL, Mailpit và API:

   ```bash
   docker compose up -d --build
   ```

   API chạy tại http://localhost:6060. Email gửi đi hiện trong Mailpit tại http://localhost:8025.

2. Tạo file `apps/web/.env.local` để giao diện gọi API trên máy. Nếu bỏ qua bước này, giao diện sẽ gọi API đang chạy thật.

   ```properties
   NEXT_PUBLIC_API_URL=http://localhost:6060
   ```

3. Chạy giao diện tại http://localhost:3000:

   ```bash
   cd apps/web
   npm ci
   npm run dev
   ```

Các biến môi trường khác nằm trong `.env.example`.

## Kiểm thử

```bash
cd apps/api && ./mvnw test
cd apps/web && npm test
```
