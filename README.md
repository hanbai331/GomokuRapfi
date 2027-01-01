# Caro Rapfi

Ứng dụng cờ Caro (Gomoku/Renju) cho Android, tích hợp trực tiếp engine **Rapfi** chạy offline trên kiến trúc `arm64-v8a`.

## Tính năng chính
- Chạy engine **Rapfi** native ngay trên thiết bị Android (`arm64-v8a`), không cần kết nối mạng.
- Hỗ trợ các bộ trọng số NNUE (Freestyle, Standard, Classical) đi kèm sẵn trong ứng dụng.
- Tự động biên dịch và đóng gói file cài đặt `.apk` thông qua **GitHub Actions**.

## Cách tải và cài đặt APK
1. Mở tab **Actions** ở phía trên repository.
2. Chọn lượt chạy workflow mới nhất (có dấu tích xanh).
3. Cuộn xuống mục **Artifacts** và tải tệp **`CaroRapfi-apk`**.
4. Giải nén tệp `.zip` để lấy `app-debug.apk` và cài đặt trên thiết bị Android.

## Nguồn gốc & Kỹ thuật
- **Engine:** [dhbloo/rapfi](https://github.com/dhbloo/rapfi) (commit `3e4856ad2b1cc0db83ebcff4e0c29fe971b232f8`)
- **Build:** Tự động hóa bằng GitHub Actions (Java 17, Gradle 8.9, CMake & Android NDK).
- **Nền tảng mục tiêu:** Android (`arm64-v8a`, tối thiểu Android 8.0 /
