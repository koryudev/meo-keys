# Bàn phím Mèo Keys 0.2.3 trên Samsung

## Nguyên nhân và bản sửa

Samsung SM-S928B chạy Android 17, đang chọn IME Mèo Keys. Lúc thử, Tiết kiệm pin bật và tỷ lệ thời lượng hoạt ảnh là 1×. Bản 0.2.2 coi Tiết kiệm pin là lý do tắt hoàn toàn hiệu ứng linh vật, nên tay mèo đứng yên dù cài đặt chuyển động vẫn bật.

Bản 0.2.3 phân biệt hai trạng thái. Khi Tiết kiệm pin bật, tay vẫn vươn đến tâm phím với tốc độ vẽ thấp hơn; khi người dùng tắt hoạt ảnh hệ thống, linh vật đứng yên. Tay giữ điểm chạm thêm một nhịp rồi thu về, và bàn phím ngừng vẽ khi hiệu ứng kết thúc. Không đổi thiết lập trên Samsung.

## Bằng chứng

- Cài cập nhật bằng `adb install -r` thành công. Sau khi cài, thiết bị báo `versionName=0.2.3`, `versionCode=5`. Chủ đã thử trên Samsung và duyệt phát hành.
- Video cùng thiết bị và chế độ pin cho thấy 0.2.2 không có nét tay đến vùng tâm Q, A, Z hoặc Xóa. Ở 0.2.3, phân tích pixel liền với thân mèo ghi nhận tay chạm cả bốn vùng tâm khi gõ chậm và gõ nhanh, và chạm Q trở lại sau khoảng nghỉ.
- So sánh với bản ghi Android Emulator cũ thấy tay vươn tới Q và Xóa. Bản thử trình duyệt qua kiểm tra điểm chạm, dấu chân mờ, giữ Xóa, gõ nhanh và giảm chuyển động. Ô thử của ứng dụng trên Samsung dùng IME hệ thống, như trong video.
- Android build và lint qua, 0 lỗi. Java, Swift và web đều qua 265 ca Telex và 4.096 phép đối chiếu. Samsung đã ngắt ADB sau lần cài và duyệt, nên chưa đọc được SHA-256 của tệp cài trực tiếp từ bộ nhớ máy.

## APK và phát hành

- APK debug 0.2.3 được dùng trong lệnh cài đã xác minh chữ ký. SHA-256 chứng thư ký trùng bản 0.2.2, `c8b70293bf201402e67c5ee7fdf12a268c43dfdd9962e0134b8e91341479333b`.
- SHA-256 APK `7d26c7d5aa7a04dd5ee008e2ca16d6510a4b9e482348a23693dabc61c5cdefbf`.
- Video local: `artifacts/samsung-tay-meo-truoc.mp4` và `artifacts/samsung-tay-meo-sau.mp4`. Gói APK, checksum và ghi chú local: `.local/release-payload/v0.2.3/`.
- Mã nguồn ở repo riêng tư `koryudev/meo-keys`. [GitHub Release công khai v0.2.3](https://github.com/koryudev/meo-keys-releases/releases/tag/v0.2.3) đã phát hành dưới dạng bản thử. [APK tải công khai](https://github.com/koryudev/meo-keys-releases/releases/download/v0.2.3/MeoKeys-android-0.2.3-debug.apk) đã được tải lại không đăng nhập và đối chiếu SHA-256.
