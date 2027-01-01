# Mèo Keys · Bàn giao và kiểm thử

## Hiệu năng 0.2.2

Bản Android 0.2.2 đã cài và thử gõ trên Samsung. Số khung hình của IME khi mở và để yên giảm từ 29 xuống 0 trong 10 giây. Chi phí CPU trung vị của riêng lõi Telex giảm khoảng 53%. [Phương pháp đo và APK 0.2.2](HIEU-NANG.md)

## Rà soát Telex 0.2.1

- Đã sửa cách nhận dấu mũ và dấu móc khi gõ muộn trong `chieufe` → `chiều`, `nguoiwf` → `người` và `chuoios` → `chuối`, cùng cách gõ dấu móc sớm trong `dduwocj` → `được`. Thử cả các chuỗi gõ sớm và muộn, chữ hoa, dấu lặp, thay dấu, bỏ dấu, ranh giới từ và Unicode tổ hợp.
- Có ca riêng cho `thuowr` → `thuở`, `thuowrng` → `thưởng`, `huow` → `huơ` và `quowr` → `quở`. Giữ vị trí dấu kiểu `hòa`, `hòe`, `thủy` và lựa chọn Telex giản lược cho `w`, `[`, `]`. [Hướng dẫn UniKey](https://www.unikey.org/support/ukmanual.html) · [Telex giản lược](https://www.unikey.org/version_4_6_2.html)
- Java, Swift và JavaScript đều qua 119 chuỗi gõ và 146 ca ngữ cảnh có kết quả mong đợi. Đối chiếu thêm 4.096 cặp ngữ cảnh/phím có đầu vào cố định, ba bản cùng cho kết quả sau chuẩn hóa NFC. Phép đối chiếu bổ sung kiểm tra tính đồng nhất, còn bộ ca có kết quả mong đợi kiểm tra nội dung.
- Chạy lại cả 265 ca và 4.096 phép đối chiếu bằng Android Runtime trên Samsung SM-S928B chạy Android 17. Chromium kiểm tra thêm gõ nhanh 28 ms, chèn giữa chữ, thay vùng bôi đen và gõ cạnh dấu Unicode tổ hợp.
- APK debug 0.2.1 build và lint qua với 0 lỗi và 4 cảnh báo. Đã cài APK và xác nhận phiên bản trên Samsung. Bài kiểm thử trên Samsung chạy lõi Telex dưới Android Runtime. Bài kiểm thử chèn văn bản chạy qua giao diện demo Chromium. Extension iOS đã qua kiểm tra cú pháp Swift và cấu hình project, còn chờ kiểm thử trên Simulator hoặc iPhone.
- Tệp APK của lần kiểm thử là `MeoKeys-android-telex.apk`. [Lệnh chạy bộ kiểm thử](../tests/check.sh)
- SHA-256 của APK 0.2.1 `5f29a2e9526bc8a340ab293badaa5f63c0650e3f992f34fa07701615a11d6cb4`.

## Bản 0.2.0

- Thêm Thỏ Kem, Gấu Trúc và Ếch Matcha bên cạnh Mèo đen. Nút có tên linh vật và dấu ↻ đổi nhân vật, còn bàn phím ghi nhớ lựa chọn.
- Tăng chiều cao bàn phím dọc từ 265 lên 287 dp trên Android và từ 265 lên 287 pt trên iOS. Vùng chạm bao phủ cả khe nhìn thấy giữa các phím, và phím Xóa rộng hơn.
- Cài bản 0.2.0 và kiểm tra bốn linh vật hiển thị trong bàn phím hệ thống trên Samsung SM-S928B chạy Android 17. Kiểm tra thao tác chạm ở mép Q, W và A trong bản mẫu trình duyệt. Gradle build và lint qua với 0 lỗi, Swift và Xcode project qua kiểm tra cú pháp. Việc chạy bản iOS vẫn cần Xcode và iOS SDK.
- Tệp APK và ảnh của lần kiểm thử là `MeoKeys-android-linh-vat.apk` và `samsung-linh-vat.png`. [Bản mẫu tương tác](linh-vat.html)
- SHA-256 của APK 0.2.0 `ac69f6c4678a67ec2b7124ae29a5364186fe1ef89901604494227e016890f292`.

## Bản 0.1.0

| Nền tảng | Kết quả | Phạm vi |
| --- | --- | --- |
| Android | Build APK debug, xác minh chữ ký v2, Gradle lint có 0 lỗi và 4 cảnh báo. APK không khai báo quyền Internet. | Kiểm thử IME trên Android 16 / API 36 ARM64 trong Android Emulator. Cài APK và xác nhận mở app trên Samsung SM-S928B chạy Android 17. |
| iOS | Kiểm tra cú pháp toàn bộ Swift và plist. Kiểm tra Xcode project có target ứng dụng, dependency và bước nhúng `.appex`. Kiểm tra 51 ca Telex bằng Swift trên macOS. | Máy chỉ có Xcode Command Line Tools. Lệnh `xcodebuild` dừng vì thiếu Xcode và iOS SDK. Chưa có IPA, chưa xác thực UIKit trên Simulator hay iPhone. |
| Demo | Chromium qua kiểm tra chạm, nhập nhanh với thời gian giữa phím là 28 ms, đổi VI/EN, Shift, Enter, hai trang số/ký hiệu và giữ/thả Xóa. | Kiểm tra canvas thấy chân chạm tâm Q và Xóa, co về rồi dấu chân mờ hết. Kiểm tra màn hình 390 px và chế độ giảm chuyển động. |

## Android

- Bật IME từ màn hướng dẫn, xác nhận hộp thoại hệ thống và chọn **Mèo Keys**. Sửa lỗi hàng phím cuối chồng lên thanh điều hướng và kiểm tra lại trên AVD điều hướng ba nút.
- Bật chế độ máy bay trên AVD, nhập thành công **Chào bạn. Mèo đang gõ nhanh** trong ô thử bằng hàng loạt thao tác chạm ADB. Sửa lỗi mất phím ngay sau Shift khi gõ dồn và kiểm tra lại với 34 thao tác trong khoảng 0,41 giây.
- Kiểm tra Shift một ký tự, khóa chữ hoa, EN giữ nguyên `as`, cụm `123€`, xuống dòng, giữ Xóa và chuyển về VI. Phím đổi bàn phím mở đúng bộ chọn của hệ thống.
- Thử ngoài app bằng ô tìm kiếm của **Cài đặt Android**. IME hiển thị và nhập **Chào bạn** bằng Telex; phím Enter mang nhãn **Tìm** theo ô nhập.
- Trên Samsung SM-S928B, ADB trả về `Success` khi cài APK và `Status: ok` khi mở `MainActivity` lần đầu. Việc chấp thuận bật IME và gõ thử trên Samsung dành cho chủ máy.
- Bốn cảnh báo lint liên quan phiên bản Gradle/AGP, cấu hình Android Backup và phân tích tĩnh phím Xóa. Phím Xóa kế thừa `performClick()` từ lớp phím, có thể kích hoạt bằng click; luồng giữ/thả đã thử trực tiếp.
- SHA-256 của APK `61fbeaa545293184a686c1e7824149e719db8eb555fc9902c5a3815e256b9dcd`.

## Tệp bàn giao

- [Hướng dẫn cài và build](../README.md)
- Bản ghi trên máy build gồm `MeoKeys-android-debug.apk`, `MeoKeys-android.mp4`, `android-guide.png`, `android-ime.png` và `android-ngoai-app.png`.
- [Khung hình từ bản ghi trên Android Emulator](../docs/android-paw.png)
- [Xcode project](../ios/MeoKeys.xcodeproj) · [Mã nguồn Android](../android/)
- [Demo tương tác](../demo/index.html). Bản ghi trên máy build là `MeoKeys-demo.mp4` và `demo.png`.
- [Bộ kiểm thử Telex](../tests/check.sh) · [Kiểm thử demo Chromium](../tests/demo-check.cjs)

51 ca kiểm thử Telex đều qua trên Java, Swift và JavaScript. Mọi thao tác build và kiểm thử thực hiện tại máy này.
