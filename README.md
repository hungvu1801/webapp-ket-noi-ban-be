# Demo Spring Data JPA & CRUD — Nền tảng web kết nối người dùng dựa trên mức độ tương hợp

Môn: Lập trình J2EE · Chuyên đề: **Spring Data JPA và xây dựng CRUD** (Giáo trình Bài 5).
Thay ví dụ Book – Category bằng các bảng của đồ án: **RelationshipGoal – AppUser – Photo**.

## 1. Môi trường & phiên bản

| Thành phần | Phiên bản |
|---|---|
| JDK | 21 |
| Spring Boot | 3.5.7 (spring-boot-starter-parent) |
| Spring Data JPA / Hibernate | theo Spring Boot 3.5.7 (Hibernate 6.6.x) |
| MySQL | 8.x (Laragon) — driver `com.mysql:mysql-connector-j` |
| Thymeleaf + thymeleaf-layout-dialect | theo Spring Boot 3.5.7 |
| Validation | spring-boot-starter-validation (Jakarta Validation) |
| Test | JUnit 5 + H2 (chỉ dùng khi chạy test) |
| IDE | IntelliJ IDEA |
| Quản lý CSDL | DBeaver (Community) |

> Nếu project môn học dùng bản Spring Boot 3.x khác, chỉ cần đổi số `<version>` trong `pom.xml`.

## 2. Mô hình dữ liệu (ERD)

```
relationship_goals (1) ───< (N) users (1) ───< (N) photos
  id PK                         id PK                 id PK
  name UNIQUE                   full_name             url
  description                   email UNIQUE          is_primary
                                gender                user_id FK -> users.id (NOT NULL)
                                birth_date
                                city, bio, created_at
                                goal_id FK -> relationship_goals.id
```

- `@ManyToOne` + `@JoinColumn(name="goal_id")` ở `AppUser` → cột khóa ngoại `users.goal_id`.
- `@OneToMany(mappedBy="user", cascade=ALL, orphanRemoval=true)` ở `AppUser` → xóa user thì xóa luôn ảnh.
- `@OneToMany(mappedBy="goal")` ở `RelationshipGoal` (không cascade) → **không** cho xóa mục tiêu đang được dùng.

## 3. Cấu trúc mã nguồn

```
src/main/java/com/hutech/matching
├── model/        RelationshipGoal, AppUser, Photo, Gender      (Entity)
├── repository/   RelationshipGoalRepository, UserRepository, PhotoRepository (JpaRepository)
├── service/      IGoalService/GoalService, IUserService/UserService (nghiệp vụ)
├── controller/   HomeController, UserController, GoalController
├── exception/    ResourceNotFoundException, BusinessException, GlobalExceptionHandler
└── config/       DataSeeder (dữ liệu mẫu)
src/main/resources/templates   layout.html, users/*, goals/list.html, error.html
sql/kiem_tra_du_lieu.sql        truy vấn kiểm tra DB trước/sau CRUD
```

## 4. Cách chạy

1. Mở **Laragon → Start All** (MySQL chạy cổng 3306, user `root`, mật khẩu rỗng).
   Database `matching_db` sẽ được **tự tạo** (`createDatabaseIfNotExist=true`). Có thể tạo tay trong DBeaver nếu muốn.
2. Mở thư mục project bằng IntelliJ IDEA → *Trust Project* → chờ Maven tải thư viện.
3. Nếu MySQL có mật khẩu, sửa `spring.datasource.password` trong `src/main/resources/application.properties`.
4. **Kết nối DBeaver**: Database → New Database Connection → MySQL → Host `localhost`, Port `3306`, User `root`, Password để trống → Test Connection (lần đầu DBeaver sẽ hỏi tải driver, chọn Download). Nếu báo lỗi *Public Key Retrieval is not allowed*: tab **Driver properties** đặt `allowPublicKeyRetrieval = true`.
   Mở `sql/kiem_tra_du_lieu.sql` bằng SQL Editor để kiểm tra dữ liệu (Ctrl+Enter chạy 1 câu, Alt+X chạy cả file). Xem ERD: chuột phải `matching_db` → **View Diagram**.
5. Chạy `MatchingDemoApplication.main()` (hoặc `mvn spring-boot:run`).
6. Mở http://localhost:8080 → tự chuyển tới `/users`. Lần chạy đầu `DataSeeder` tạo 4 mục tiêu, 5 người dùng, 7 ảnh.

Chạy test (không cần MySQL): `mvn test`

## 5. Kịch bản demo (3 phút)

| # | Thao tác | Kết quả mong đợi | Kiểm tra DB (sql/kiem_tra_du_lieu.sql) |
|---|---|---|---|
| 1 | Mở `/users` | Danh sách 5 người dùng | Query 2: 5 dòng |
| 2 | Tìm "anh" | Chỉ còn người có tên chứa "anh" (query method) | Xem SQL `like` ở Console |
| 3 | **Thêm** người dùng hợp lệ (ngày sinh 2000-01-01, chọn mục tiêu) | Thông báo xanh, có dòng mới | Query 2: thêm 1 dòng, `goal_id` đúng |
| 4 | **Lỗi**: thêm với ngày sinh < 18 tuổi / email trùng / bỏ trống | Form báo lỗi đỏ, không lưu | Query 2: số dòng không đổi |
| 5 | **Sửa** thành phố / mục tiêu | Danh sách cập nhật | Query 5: dữ liệu đổi |
| 6 | **Xóa** người dùng có ảnh | Biến mất khỏi danh sách | Query 3: ảnh của user cũng bị xóa (cascade) |
| 7 | **Lỗi**: vào `/goals`, xóa "Mối quan hệ nghiêm túc" | Thông báo đỏ: đang có N người dùng tham chiếu (khóa ngoại) | Query 4: mục tiêu vẫn còn |
| 8 | **Lỗi**: mở `/users/9999` hoặc `/users/edit/9999` | Trang lỗi 404 "Không tìm thấy người dùng có id = 9999" | — |

## 6. Endpoint

| Method | URL | Chức năng |
|---|---|---|
| GET | `/users?keyword=` | Danh sách + tìm kiếm |
| GET | `/users/{id}` | Chi tiết (kèm ảnh) |
| GET/POST | `/users/add` | Thêm |
| GET | `/users/edit/{id}` · POST `/users/edit` | Sửa |
| POST | `/users/delete/{id}` | Xóa |
| GET | `/goals` · POST `/goals/add` · POST `/goals/delete/{id}` | Quản lý mục tiêu |

## 7. Lỗi thường gặp

| Lỗi | Nguyên nhân | Cách xử lý                                                   |
|---|---|--------------------------------------------------------------|
| `Communications link failure` | MySQL chưa chạy | Start MySQL bằng Docker                                      |
| `Access denied for user 'root'` | Sai mật khẩu | Sửa `spring.datasource.password`                             |
| `LazyInitializationException` | Truy cập quan hệ LAZY ngoài transaction | Truy cập trong Service `@Transactional` hoặc dùng fetch join |
| Vòng lặp vô hạn khi trả JSON | `@OneToMany` ↔ `@ManyToOne` tham chiếu nhau | Dùng DTO hoặc `@JsonIgnore`                                  |
| `Cannot delete or update a parent row (1451)` | Xóa bản ghi cha đang được khóa ngoại tham chiếu | Kiểm tra ở Service trước khi xóa                             |
| `NoSuchElementException` khi `findById().get()` | Bản ghi không tồn tại | Dùng `orElseThrow` với exception riêng                       |
