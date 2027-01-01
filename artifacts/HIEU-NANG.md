# Hiệu năng Mèo Keys 0.2.2

Đo trên Samsung SM-S928B chạy Android 17, so với bản 0.2.1 trên cùng điện thoại. Bản 0.2.2 đã được cài và thử gõ **Chào bạn** bằng IME hệ thống.

| Chỉ số | 0.2.1 | 0.2.2 |
| --- | ---: | ---: |
| Khung hình của cửa sổ IME trong 10 giây mở bàn phím và không gõ | 29 | 0 |
| Thời gian CPU trung vị cho 77.824 phép Telex trên Android Runtime | 102,790 ms | 47,976 ms |

Đếm khung hình từ mục `Window: InputMethod` trong `adb shell dumpsys gfxinfo dev.koryu.meokeys framestats`, sau khi mở ô thử và chờ giao diện ổn định. Sau khi đóng IME ở bản 0.2.2, cửa sổ này ghi nhận 0 khung hình trong 8 giây đo. Bộ đếm của cửa sổ ứng dụng được tách khỏi bộ đếm của IME.

Phép đo Telex xen kẽ hai phiên bản trong cùng tiến trình ART, dùng đồng hồ CPU của luồng, 3 vòng làm nóng và 9 cặp đo. Cùng 4.096 cặp ngữ cảnh/phím được lặp 19 lần trong mỗi mẫu. Tổng kiểm tra kết quả phép tính của hai bản khớp ở mọi cặp đo. Chi phí CPU của riêng lõi Telex giảm khoảng 53%. Mức tiêu thụ pin của cả điện thoại và độ trễ từ chạm đến hiển thị cần phép đo riêng.

## Thay đổi

- Linh vật vẽ theo lần gõ. Khi dừng gõ và dấu chân đã mờ, bàn phím ngừng vẽ. Khi đóng bàn phím, IME hủy lịch vẽ, nút xóa lặp và đăng ký nhận thay đổi chế độ pin. Tiết kiệm pin hoặc tắt hiệu ứng hệ thống dùng linh vật tĩnh.
- Android 12 trở lên dùng một yêu cầu lấy ngữ cảnh quanh con trỏ trên trình soạn thảo hỗ trợ. Android cũ hơn và trình soạn thảo không cung cấp ngữ cảnh qua API mới dùng luồng tương thích. [Tài liệu Android về InputConnection](https://developer.android.com/reference/android/view/inputmethod/InputConnection#getSurroundingText(int,%20int,%20int))
- Lõi Android tra nguyên âm qua bảng ký tự và chỉ chuẩn hóa Unicode khi gặp dấu tổ hợp. Bản web dừng vẽ linh vật khi tab bị ẩn hoặc khi đang để yên. Bản iOS ngừng dùng bộ định thời chớp mắt lúc rảnh và giới hạn tốc độ vẽ khi dấu chân đang mờ.

## Kiểm thử

- 265 ca có đáp án và 4.096 phép đối chiếu Telex khớp giữa Java, Swift và JavaScript.
- Chromium kiểm tra đầu vào, hiệu ứng, giảm chuyển động và canvas đứng yên qua hơn 4 giây.
- Android build và lint qua với 0 lỗi. Swift và plist qua kiểm tra cú pháp. iOS còn chờ kiểm thử chạy thật và đo hiệu năng trên thiết bị Apple.

Tên APK trên máy build là `MeoKeys-android-hieu-nang.apk`. [Trạng thái tải và hướng dẫn cài](../README.vi.md#tải-và-cài-nhanh) · [Bộ kiểm thử](../tests/check.sh)
