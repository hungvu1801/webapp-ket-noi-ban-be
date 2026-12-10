# Báo cáo thiết kế hệ thống — Matching

Ứng dụng web Spring Boot giúp người dùng tạo hồ sơ, đăng nhập, và xem những người tương hợp. Giao diện dùng Thymeleaf. Dữ liệu nằm trên MySQL. Ảnh hồ sơ được đẩy lên kho Floci (tương thích S3); bảng `photos` chỉ lưu URL.

Luồng xử lý: trình duyệt → controller → service → repository. Controller không gọi repository. Quy tắc nghiệp vụ nằm ở service.

## Cơ sở dữ liệu

Năm bảng. Khóa chính tự tăng. Hibernate tạo và cập nhật schema (`ddl-auto=update`).

```
roles (1) ──< (N) users (N) >── (1) relationship_goals
users (1) ──< (N) photos
users (1) ──< (N) matching >── (1) users
```

| Bảng | Vai trò | Cột chính |
|---|---|---|
| `roles` | Quyền đăng nhập | `id`, `name` (USER hoặc ADMIN, duy nhất) |
| `users` | Hồ sơ và tài khoản | `username`, `password` (BCrypt), `role_id`, `full_name`, `email`, `gender`, `birth_date`, `city`, `bio`, `goal_id`, `created_at` |
| `relationship_goals` | Mục tiêu kết nối | `name` (duy nhất), `description` |
| `photos` | Ảnh hồ sơ | `user_id`, `url`, `is_primary` |
| `matching` | Một cặp người dùng và mức tương hợp | `user1_id`, `user2_id`, `sklearn_score`, `spacy_score`, `bert_score`, `match_percent`, `calculated_at` |

Quan hệ:

- Một role có nhiều user. Một mục tiêu có nhiều user.
- Một user có nhiều ảnh. Xóa user thì xóa ảnh trong database và các dòng `matching` của người đó. File trên Floci không bị xóa theo.
- `matching` nối hai user. Mỗi cặp chỉ một dòng: `user1_id` là id nhỏ hơn. Cặp `(user1_id, user2_id)` là duy nhất.
- Không xóa được mục tiêu hoặc role khi còn user tham chiếu.
- Tuổi không lưu trong database. Ứng dụng tính từ `birth_date`.

Tài khoản ADMIN không được ghi vào `matching`.

## Chức năng

| Khối | Việc hệ thống làm |
|---|---|
| Tài khoản | Đăng ký, đăng nhập bằng username và mật khẩu, đăng xuất. Mật khẩu lưu dạng BCrypt. Tuổi tối thiểu 18. Username và email không trùng. |
| Hồ sơ cá nhân | User xem và sửa đúng hồ sơ của mình, tải ảnh JPEG/PNG/WebP (tối đa 5 MB), chọn ảnh chính, xóa tài khoản. |
| Quản trị hồ sơ | Admin tìm, thêm, sửa, xóa mọi hồ sơ và đổi ảnh chính của người khác. |
| Mục tiêu | Admin thêm và xóa mục tiêu. Mục tiêu đang có người dùng thì giữ lại. |
| Tương hợp | So sánh chuỗi gồm tên mục tiêu, mô tả mục tiêu và giới thiệu. Phần trăm là trung bình ba độ cosine: TF-IDF (sklearn), vector tài liệu (cùng phép với spaCy) và embedding câu (cùng phép với BERT). Ba điểm được lưu trong `matching` nhưng không hiện trên giao diện. Bảng được tính lại khi tạo, sửa hoặc xóa hồ sơ, và khi bảng còn trống lúc khởi động. |
| Dữ liệu mẫu | Lần chạy đầu, nếu chưa có mục tiêu: tạo 2 role, 4 mục tiêu, 1 admin, 5 user, và tải 5 ảnh mặc định lên Floci. |

Ba độ cosine chạy trong Java để ứng dụng không cần cài Python. Script `python/benchmark_matching.py` là bản đối chiếu bằng thư viện sklearn, spaCy và MiniLM.

## Tính năng theo vai trò

| Đường dẫn | Khách | USER | ADMIN |
|---|---|---|---|
| `/login`, `/register` | được | được | được |
| `/account` | không | chỉ hồ sơ của mình | chỉ hồ sơ của mình |
| `/matching` | không | lật hồ sơ những người tương hợp với mình | trang trống (admin không được chấm); có nút **Tính lại** |
| `/users`, `/goals` | không | 403 | quản lý đầy đủ |

Menu của người đã đăng nhập có **Matching** ngay cạnh **Hồ sơ của tôi**. Trang Matching đặt ảnh người tương hợp ở giữa. Mũi tên trái và phải đổi hồ sơ. Mỗi thẻ hiện tên, tuổi và giới thiệu. Thứ tự là phần trăm từ cao xuống thấp.

Sau khi đăng nhập, USER vào hồ sơ của mình. ADMIN vào danh sách người dùng.

Tài khoản mẫu: `admin` / `admin123`. Năm user `minhanh`, `quocbao`, `thuha`, `duclong`, `ngoctram` dùng mật khẩu `user123`.
