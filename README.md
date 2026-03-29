# VietTravel Booking

Hệ thống đặt tour trực tuyến — đồ án / dự án học tập. Backend **Spring Boot**, giao diện **Thymeleaf** (server-side MVC), tích hợp **MySQL**, gửi mail xác nhận, quản trị tour / booking / khuyến mãi / điểm thưởng.

## Công nghệ

| Thành phần | Công nghệ |
|------------|-----------|
| Runtime | Java 21 |
| Framework | Spring Boot 4.x |
| ORM | Spring Data JPA (Hibernate) |
| CSDL | MySQL 8 |
| Bảo mật mật khẩu | BCrypt (`spring-security-crypto`) |
| Giao diện | Thymeleaf |
| Build | Maven |

## Cấu trúc thư mục

```
DA/
├── demo/                 # Mã nguồn Spring Boot (mở project tại đây)
│   └── src/main/java/... # Controller (web + API), entity, service, config
├── frontend/             # Vite (khung tùy chọn, có thể bỏ qua khi chạy MVC)
└── uploads/              # Ảnh / file upload (không bắt buộc commit)
```

## Yêu cầu môi trường

- [JDK 21](https://adoptium.net/)
- [Maven](https://maven.apache.org/) (hoặc dùng `./mvnw` có sẵn trong `demo/`)
- MySQL (ví dụ Laragon / XAMPP / cài đặt riêng), cổng mặc định `3306`

## Chạy project

1. **Cấu hình database & mail**  
   Trong `demo/src/main/resources/application.properties`:
   - `spring.datasource.url` — đổi host/port/DB nếu cần (mặc định DB `tour_booking`, tự tạo nếu chưa có).
   - `spring.datasource.username` / `password` — tài khoản MySQL của bạn.
   - `spring.mail.*` — SMTP (Gmail nên dùng [App Password](https://support.google.com/accounts/answer/185833)).

   **Không commit** mật khẩu mail hoặc DB lên Git. Có thể dùng biến môi trường hoặc file `application-local.properties` (đã liệt kê trong `.gitignore`).

2. **Chạy ứng dụng** (từ thư mục `demo/`):

   ```bash
   cd demo
   ./mvnw.cmd spring-boot:run
   ```

   Windows PowerShell tương đương: `.\mvnw.cmd spring-boot:run`

3. Mở trình duyệt: [http://localhost:8080](http://localhost:8080) (cổng mặc định Spring Boot).

## Kiểm thử

```bash
cd demo
./mvnw.cmd test
```

## Tính năng chính (tóm tắt)

- Đăng ký / đăng nhập, phân quyền admin.
- Danh mục tour, tìm kiếm, đặt / hủy tour, xử lý slot & overbooking.
- Khuyến mãi, điểm thưởng, đổi quà, báo cáo admin (theo phạm vi đồ án).
- Gửi email xác nhận (khi đã cấu hình SMTP).

## Tác giả

Trần Vũ Điền Quân — HUTECH, Công nghệ phần mềm.

## License

Dự án phục vụ học tập; sử dụng lại vui lòng ghi nguồn.
