# Mèo Keys

[English](README.md)

## Tải và cài nhanh

### Android 8 trở lên

**[Tải APK debug 0.2.5](https://github.com/koryudev/meo-keys/releases/download/v0.2.5/MeoKeys-android-0.2.5-debug.apk)** · [Ghi chú phiên bản](https://github.com/koryudev/meo-keys/releases/tag/v0.2.5)

Bản thử debug có nhịp rung ngắn, tiếng click riêng của Mèo Keys ở chế độ Chuông và màu nhấn hiện trong chốc lát khi phím đã nhận. Bạn có thể tải APK mà không cần đăng nhập.

1. Mở APK trên điện thoại. Nếu Android hỏi, cho phép **Cài ứng dụng không rõ nguồn gốc** cho trình duyệt hoặc trình quản lý tệp đang mở APK. Có thể tắt lại quyền đó sau khi cài xong.
2. Mở **Mèo Keys** → **1. Bật Mèo Keys**, bật bàn phím trong Cài đặt và xác nhận thông báo hệ thống.
3. Quay lại ứng dụng → **2. Chọn Mèo Keys** → **Mèo Keys**. Mở ô **Gõ thử**, chọn **VI** rồi nhập `Chaof banj`, kết quả là **Chào bạn**. Bạn cũng có thể đổi bàn phím qua nút bàn phím của Android nếu máy hiển thị nút đó.
4. Để cập nhật tại chỗ, cài APK mới ký bằng cùng chứng thư. Nếu Android báo chữ ký không khớp, dừng cài và dùng bản cập nhật từ đúng nguồn. Để tắt, chọn bàn phím khác rồi tắt **Mèo Keys** ở danh sách bàn phím. Để gỡ, vào **Cài đặt → Ứng dụng → Mèo Keys → Gỡ cài đặt**.

SHA‑256 của APK 0.2.5 là `98a3b3971295b6416046e189832f9755f9cc2d995f6a442068e018b38bc1a29d`.

### iOS 16 trở lên

**[Tải bản xem thử iOS 0.2.5 cho Simulator](https://github.com/koryudev/meo-keys/releases/tag/ios-v0.2.5-simulator)**. Đã cài và mở app trên Simulator. Gói chạy trên Mac Apple silicon có Xcode và iOS Simulator. Để cài trên iPhone thật, cần build ký bằng Apple Team phù hợp. Xem [cách build iOS](#build-ios).

## Giới thiệu

Bàn phím hệ thống có linh vật tương tác dành cho iOS và Android. Linh vật dùng hai chân để chạm phím, nhìn theo hướng gõ, chớp mắt và để lại dấu chân mờ dần.

## Dùng thử

- Mở `demo/index.html` bằng trình duyệt, rồi chọn **Xem mèo gõ thử** hoặc bấm phím trực tiếp. Ô thử cũng nhận bàn phím vật lý. Demo tự chạy khi mở từ ổ đĩa, kể cả khi máy offline.
- Trên Android, chạm **VI/EN** cạnh tên linh vật để đổi giữa Telex và tiếng Anh. **123** mở số, **#+=** mở trang ký hiệu tiếp theo. Giữ **⌫** để xóa liên tục. Chạm **⇧** hai lần để khóa chữ hoa.
- Trên Android, Mèo Keys theo cài đặt rung khi chạm của hệ thống và phát tiếng click ở chế độ Chuông. Giữ Xóa chỉ rung và phát tiếng một lần khi bắt đầu xóa liên tục.
- Chạm mic trên thanh công cụ để mở bộ nhập giọng nói đã bật, chẳng hạn **Nhập bằng giọng nói của Google**. Bộ nhập giọng nói xử lý âm thanh theo cài đặt riêng. Dùng nút đổi bàn phím Android để quay lại Mèo Keys nếu cần.
- Chạm nút tên linh vật **↻** trên thanh công cụ để đổi bạn đồng hành. Trên Android, Sói Xám giật tai và hú im lặng khi gõ nhanh. Ếch Matcha thổi bong bóng và bấm dấu chấm sẽ làm bong bóng vỡ. Gấu Nâu tạo vòng gợn khi chạm phím. Bàn phím ghi nhớ linh vật đã chọn. [Xem bản mẫu bốn linh vật đầu tiên](artifacts/linh-vat.html)
- Ví dụ Telex: `Chaof banj` → `Chào bạn`, `Tieengs Vieetj` → `Tiếng Việt`, `dduwowngf` → `đường`. Phím `s f r x j` đặt thanh, `z` bỏ dấu thanh và dấu phụ trong từ hiện tại. Lặp phím dấu để lấy lại ký tự đó, chẳng hạn `ass` → `as`.
- Mèo Keys dùng Telex giản lược và vị trí dấu kiểu `hòa`, `hòe`, `thủy`. `w` đầu từ, `[` và `]` giữ nguyên. Có thể gõ dấu cuối từ, ví dụ `chieufe` → `chiều`, `nguoiwf` → `người`. [Hướng dẫn Telex của UniKey](https://www.unikey.org/support/ukmanual.html) · [Telex giản lược](https://www.unikey.org/version_4_6_2.html)

## Build Android

Dự án nằm trong `android/`, dùng Android SDK 36 và JDK 17 trở lên. Đặt `ANDROID_HOME` trỏ tới SDK hoặc cấu hình SDK trong Android Studio, rồi chạy:

```sh
cd android
./gradlew :app:assembleDebug :app:lintDebug
```

## Build iOS

1. Mở `ios/MeoKeys.xcodeproj` bằng Xcode và chọn scheme **MeoKeys**. Scheme này build app và nhúng target **MeoKeysKeyboard**.
2. Chọn iPhone Simulator và bấm **Run**. Để cài lên iPhone thật, chọn cùng một Team trong **Signing & Capabilities** cho cả hai target. Nếu Xcode yêu cầu đổi Bundle Identifier, dùng cùng tiền tố cho app và extension, ví dụ `id-cua-ban.meokeys` và `id-cua-ban.meokeys.keyboard`.
3. Trên thiết bị, vào **Cài đặt → Cài đặt chung → Bàn phím → Bàn phím → Thêm bàn phím mới → Mèo Keys**.
4. Mở app và chạm ô **Gõ thử**, hoặc mở ô nhập văn bản trong app khác. Dùng nút hình địa cầu của hệ thống để chọn **Mèo Keys**. Nếu bàn phím ảo bị ẩn trong Simulator, tắt **I/O → Keyboard → Connect Hardware Keyboard**.

iOS dùng bàn phím hệ thống cho ô mật khẩu, một số kiểu ô số điện thoại và ứng dụng từ chối extension bàn phím. Có thể gõ xuống dòng bằng **↵**. Ứng dụng đang nhận văn bản quyết định cách xử lý xuống dòng. [Tài liệu Apple về giao diện bàn phím tùy chỉnh](https://developer.apple.com/documentation/uikit/configuring-a-custom-keyboard-interface)

## Quyền riêng tư

Telex chỉ dùng ngữ cảnh ngắn quanh con trỏ trong ô nhập hiện tại và xử lý ngay trên thiết bị. App và bàn phím không ghi lịch sử, không gửi phím hoặc ngữ cảnh nhập, và không có SDK theo dõi. Android không khai báo quyền Internet. Extension iOS đặt `RequestsOpenAccess = false`, nên không cần bật **Cho phép truy cập đầy đủ**. [Tài liệu Apple về Open Access](https://developer.apple.com/documentation/uikit/configuring-open-access-for-a-custom-keyboard) · [Tài liệu Android về IME](https://developer.android.com/develop/ui/views/touch-and-input/creating-input-method)

## Kiểm thử

- `tests/check.sh` chạy 265 ca có kết quả mong đợi và so sánh thêm 4.096 cặp ngữ cảnh/phím giữa Java, Swift và JavaScript. Cần JDK, Swift và Node.js.
- `tests/demo-check.cjs` dùng Playwright Core và Chrome/Chromium để kiểm tra thao tác chạm, hoạt ảnh và gõ nhanh. Cài `playwright-core` trong một thư mục kiểm thử và truyền đường dẫn `node_modules` qua `NODE_PATH` nếu cần. Đặt `MEO_CHROME` trỏ tới Chrome/Chromium hoặc dùng Chromium đã cài qua Playwright.
- Xem [báo cáo xác thực](artifacts/KIEM-THU.md) để biết môi trường, bằng chứng và giới hạn xác thực từng nền tảng.
- Xem [số đo hiệu năng trên Samsung](artifacts/HIEU-NANG.md) để biết chi phí CPU của Telex và số khung hình của bàn phím khi để yên.
- Xem [kiểm thử tay mèo trên Samsung 0.2.3](artifacts/SAMSUNG-TAY-MEO.md) để biết hoạt ảnh khi bật Tiết kiệm pin.
