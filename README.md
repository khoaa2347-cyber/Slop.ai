# Gia Sư AI — Trợ lý học tập Trực tuyến & Ngoại tuyến (Android)

**Gia Sư AI** là ứng dụng chatbot học tập cho học sinh Việt Nam: **mở lên là dùng ngay không cần đăng nhập hay cài đặt**, hỗ trợ **công thức & bàn phím chuẩn máy tính Casio (Natural-V.P.A.M.)**, tra cứu trực tuyến qua Wi-Fi, giải toán từng bước, quét ảnh bài tập (ML Kit OCR) và kho kiến thức Toán · Lý · Hóa · Sinh · Mẹo vặt chạy 100% ngoại tuyến.

---

## Tải APK 1 chạm (Cài thẳng trên Android, không cần giải nén ZIP)

> **[⬇️ Tải GiaSuAI-debug.apk (Bản mới nhất)](../../releases/latest/download/GiaSuAI-debug.apk)**

*(Nếu link chưa hiện file, hãy vào tab **Actions → Build Android APK → Run workflow** để GitHub tự đóng gói trong ~1 phút, sau đó quay lại bấm link tải trên hoặc vào mục **Releases**.)*

### Hướng dẫn cài nhanh trên điện thoại
1. Bấm link tải `GiaSuAI-debug.apk` ở trên (tải thẳng file `.apk`, không tải file `.zip`).
2. Mở file bằng **Trình quản lý tệp mặc định** của máy → chọn **Cài đặt** (bật *Cho phép cài từ nguồn này* nếu máy hỏi).
3. Mở **Gia Sư AI** và hỏi bài ngay — **không cần đăng ký hay cấu hình gì thêm!**

---

## Tính năng nổi bật

- **Dùng Wi-Fi trực tuyến ngay khi mở app:**
  - Bản APK xuất từ **AI Studio** (hoặc build trên GitHub có secret `GOOGLE_SERVICES_JSON`): dùng trực tiếp **Gemini AI + Google Search thời gian thực + Tạo ảnh AI**.
  - Bản APK tải trực tiếp từ **GitHub** (không cần cài Secret): tự động tra cứu trực tuyến miễn phí qua **Wikipedia Tiếng Việt** kèm thẻ link nguồn tham khảo khi có Wi-Fi.
- **Ngoại tuyến mạnh mẽ (không cần internet):**
  - Giải toán từng bước (biểu thức khoa học, phương trình bậc 1 & bậc 2, đạo hàm, `ƯCLN`/`BCNN`, tổ hợp `C(n,k)`, chỉnh hợp `A(n,k)`, đổi đơn vị).
  - **58+ chuyên đề** Toán, Vật lý, Hóa học, Sinh học (cơ bản → nâng cao) và Mẹo vặt / Kỹ năng học tập nạp sẵn.
  - **Quét ảnh bài tập (OCR)** ngay trên thiết bị bằng Google ML Kit.
- **Hiển thị & bàn phím ký hiệu Casio fx:**
  - Tự động vẽ phân số xếp dọc, dấu căn `√` có thanh ngang kéo dài, số mũ/chỉ số dưới (`x²`, `x₁`, `H₂SO₄`), tích phân `∫`, tổng `∑` cho cả công thức thường lẫn LaTeX.
  - Nút **fx** ngay thanh nhập tin nhắn mở bàn phím ký hiệu Casio kèm xem trước công thức trực tiếp.
- **Đăng nhập Google (tuỳ chọn):** Đồng bộ lịch sử trò chuyện và sổ tay ghi chú qua Firebase Firestore khi bạn muốn.

---

## (Tuỳ chọn) Bật Gemini AI + Google Search trên bản build GitHub

Để giữ an toàn, file `app/google-services.json` không được đẩy công khai lên GitHub. Nếu muốn GitHub Actions tự đóng gói bản có đầy đủ Gemini AI & Google Sign-In:

1. Vào **Settings → Secrets and variables → Actions → New repository secret**.
2. Thêm `GOOGLE_SERVICES_JSON` (nội dung tệp `app/google-services.json`).
3. *(Tuỳ chọn cho Đăng nhập Google)* Thêm `DEBUG_KEYSTORE_BASE64` (hoặc thêm SHA-1 in trong log build vào Firebase Console).
4. Chạy lại workflow **Build Android APK**.
