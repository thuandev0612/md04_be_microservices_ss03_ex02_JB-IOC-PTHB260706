# Bài 2 · Session 03 — Customer Service và chuẩn hóa lỗi API

Project Maven `customer-service` chạy trên cổng **8081**, dùng Java 21, Spring Boot và database PostgreSQL **`customer_db`**. Khách hàng đăng ký bằng họ tên, email và mật khẩu. Phản hồi thành công chỉ có `id`, `fullName`, `email`.

## Chạy trong IntelliJ IDEA

1. Trên Windows có PostgreSQL 18, mở PowerShell tại thư mục bài và chạy `.\start-postgres.ps1`. Script tạo cụm PostgreSQL local tại `127.0.0.1:55435`, database `customer_db` và tài khoản ứng dụng `customer_app`. Các lần khởi động sau dùng lại dữ liệu của bài.
2. Mở `pom.xml` bằng **File → Open** trong IntelliJ, chọn JDK 21 rồi chạy `CustomerServiceApplication`. Nếu đã cài Maven, có thể chạy `mvn spring-boot:run` tại thư mục bài. Spring tạo bảng `customers` khi khởi động lần đầu.
3. Trong Postman, chọn **Import**, mở `CustomerService.postman_collection.json` rồi chạy các request theo thứ tự. Collection tự tạo một email mới ở bước đăng ký, lưu ID nhận được và dùng cookie đăng nhập cho các bước sửa, xóa. Dừng ứng dụng và chạy `.\start-postgres.ps1 -Stop` khi muốn dừng database thực hành.

Nếu đã có PostgreSQL riêng, tạo database `customer_db` rồi đặt `CUSTOMER_DB_URL`, `CUSTOMER_DB_USERNAME`, `CUSTOMER_DB_PASSWORD` trong Run Configuration. Tài khoản ứng dụng cần quyền tạo bảng trong schema `public` và đọc, ghi dữ liệu của bảng.

## API

Đường dẫn gốc là `http://localhost:8081/api/v1/customers`.

| Phương thức và đường dẫn | Dữ liệu gửi | Kết quả |
| --- | --- | --- |
| `POST /register` | `fullName`, `email`, `password` | **201** và DTO khách vừa tạo. Trùng email trả **409**. |
| `GET /{id}` | ID trên đường dẫn | **200** và DTO khách hàng. ID chưa có trả **404**. |
| `PUT /login` | `email`, `password` | **200** và DTO nếu đúng. Email chưa đăng ký hoặc mật khẩu sai đều trả **401** với `message` là `email or password incorrect`. |
| `PUT /{id}` | `fullName`, `email`, `password` | **200** và DTO đã cập nhật. Dùng cookie của chính khách hàng sau khi đăng nhập. |
| `DELETE /{id}` | ID trên đường dẫn và cookie của chính khách hàng | **204**, kết thúc phiên sau khi xóa. |

Trong Postman, chọn **Body → raw → JSON** khi gửi dữ liệu. Ví dụ body đăng ký:

```json
{
  "fullName": "Nguyễn Minh An",
  "email": "an@example.test",
  "password": "KhachHang!2026"
}
```

Khi đăng nhập, gửi cùng `email` và `password`. `CustomerService` dùng BCrypt để băm mật khẩu trước khi lưu và dùng `matches` để kiểm tra mật khẩu nhập lại. Cột `email` có ràng buộc duy nhất trong PostgreSQL. Ứng dụng bỏ khoảng trắng ở hai đầu email và chuyển email sang chữ thường trước khi lưu hoặc tìm.

## Đối chiếu lỗi 404 với đề bài

Trong database mới, bảng `customers` chưa có khách mang ID `99`. Có thể chạy request đầu tiên trong collection hoặc gọi từ PowerShell:

```powershell
curl.exe -i http://localhost:8081/api/v1/customers/99
```

Phản hồi đã kiểm tra trên PostgreSQL thực tế là **HTTP 404 Not Found** với `Content-Type: application/json`.

```json
{
  "timestamp": "2026-12-07T19:39:04",
  "status": 404,
  "error": "Not Found",
  "message": "Khách hàng với ID 99 không tồn tại!"
}
```

`timestamp` được tạo lúc xử lý yêu cầu theo giờ Việt Nam. Nếu dữ liệu của bạn đã có khách số 99, hãy dùng một ID chưa tồn tại để thử lại.

## Cách tổ chức mã nguồn

- `entity/Customer` ánh xạ bốn cột `id`, `full_name`, `email`, `password`. `repository/CustomerRepository` kế thừa `JpaRepository<Customer, Long>`.
- `dto` chứa DTO đăng ký, đăng nhập và trả kết quả. `CustomerResponseDTO` chỉ khai báo các trường được phép trả cho client.
- `service/CustomerService` thực hiện đăng ký, tra cứu, đăng nhập, cập nhật, xóa và ném `CustomerNotFoundException` khi tra cứu thất bại. `controller/CustomerController` ánh xạ các phương thức HTTP.
- `exception/GlobalExceptionHandler` dùng `@RestControllerAdvice` để chuyển ngoại lệ thành `ApiResponseError`. Mã HTTP và giá trị `status` trong JSON luôn khớp đối với các lỗi được xử lý.
