# TV Launcher (bản tùy chỉnh)

Launcher tách từ dự án *cleanyourtv* (thư mục `launcher/`), giao diện giữ như mặc định, thêm:

1. **Số app trên dock chỉnh được: 3 – 8** (cùng là số app mỗi hàng của lưới bên dưới).
2. **Chọn hình nền từ máy**: Cài đặt launcher → *Hình nền* mở một màn hình duy nhất (ảnh được thu nhỏ ≤ 1920 px, giữ 60 ảnh gần nhất).
3. **Hình dạng và icon**: hình dạng ô (16:9 / 4:3 / vuông / tròn), độ bo góc, nội dung ô (banner hoặc chỉ icon), kích thước icon (bình thường / lớn / **lấp đầy hình dạng**).

4. **Viền gương quanh ô app**: Cài đặt launcher → Viền ô ứng dụng (không / mỏng / dày) và Hiệu ứng gương (bật / tắt). Mặc định bật viền mỏng.
5. **Hiện tất cả app đã cài**: mặc định hiện cả app chỉ có icon điện thoại (launcher gốc chỉ hiện app dành cho TV). Giữ OK vào một ô → *Ẩn ứng dụng*. Muốn hiện lại: Cài đặt launcher → *Ẩn hoặc hiện ứng dụng…* và tick lại. Có thể tắt "Hiện tất cả ứng dụng đã cài" để về hành vi gốc.

Giữ OK vào một ô còn có *Thêm vào dock / Thay bằng app khác* và *Di chuyển* để chọn app nằm trên dock.

6. **Âm lịch Việt Nam** dưới dòng ngày tháng (tính theo múi giờ UTC+7, luôn hiển thị tiếng Việt, ví dụ `13/11 âm lịch · Ất Tỵ`). Bật/tắt trong Cài đặt launcher → *Âm lịch Việt Nam*. Mặc định bật.
7. **Bỏ màu app phủ lên hình nền** khi di chuyển giữa các icon: mặc định tắt; bật lại ở *Màu của app phủ lên hình nền*.
8. **Màn hình Hình nền** có 3 chế độ: *Ảnh đơn* (chọn từ thiết bị hoặc từ bộ sưu tập), *Tự động đổi* (thêm nhiều ảnh / cả thư mục, thời gian giữa 2 lần 1 phút – 3 giờ, thứ tự ngẫu nhiên / lần lượt) và *Tắt*. Có ảnh thu nhỏ, khung xem trước, xem ảnh lớn (OK trên một ảnh) và xoá từng ảnh. Mọi thay đổi được lưu ngay.
9. **Box bị mờ so với TV?** Cài đặt launcher → *Thông tin màn hình* cho biết launcher vẽ ở độ phân giải nào và box xuất ra bao nhiêu (nếu xuất lớn hơn thì TV phải phóng to hình). *Hình ảnh nét hơn* bật hình nền màu 32-bit và nạp icon/banner ở độ phân giải cao.
9. **Vị trí dock**: Cài đặt launcher → *Vị trí dock*, số dương là hạ dock xuống (ẩn hàng app lòi lên ở mép dưới), số âm là đẩy dock lên.

## Mở Cài đặt launcher
Trên Home, giữ OK (hoặc bấm giữ) vào nút **Cài đặt** ở thanh trên → chọn *Cài đặt launcher*.
Mọi lựa chọn áp dụng ngay khi quay lại Home. *Theo theme* sẽ xóa các lựa chọn về mặc định.

## Build APK (không cần cài gì trên máy tính)
1. Tạo repository mới trên GitHub (private cũng được), tải **toàn bộ thư mục này** lên (giữ nguyên `.github/` và `keystore/`).
2. Vào tab **Actions → Build APK → Run workflow** (hoặc cứ push là tự chạy).
3. Khi chạy xong, mở lần chạy đó, tải **TvLauncher-apk** ở mục *Artifacts*, giải nén ra `TvLauncher.apk`.

Hoặc build trên máy: mở thư mục bằng Android Studio (JDK 17, SDK 34) rồi chạy `./gradlew assembleRelease`;
file nằm ở `app/build/outputs/apk/release/app-release.apk`.

## Cài lên TV
```
adb connect <IP-của-TV>
adb install -r TvLauncher.apk
```
Sau đó vào *Cài đặt TV → Ứng dụng → Ứng dụng mặc định → Màn hình chính* và chọn launcher này (hoặc nhấn Home và chọn *Luôn luôn*).
Tùy chọn, để hiện tên Wi-Fi ở thanh trên: `adb shell pm grant com.gathin.tvhome android.permission.ACCESS_FINE_LOCATION`.

Mọi bản build đều ký bằng cùng một khóa (`keystore/tvhome.jks`) nên cài đè được lên bản trước. Nếu TV đang chạy bản launcher gốc ký bằng khóa khác, hãy gỡ bản đó trước (`adb uninstall com.gathin.tvhome`).

## Ghi chú
- TV không có trình chọn tệp (một số Google TV): launcher sẽ báo thư mục để chép ảnh vào, `Android/data/com.gathin.tvhome/files/wallpapers`, ảnh ở đó tự xuất hiện trong danh sách Hình nền.
- Giấy phép: MIT (xem `LICENSE`), font Outfit theo OFL.
