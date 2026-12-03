# Demo Spring Data JPA & CRUD — Nền tảng web kết nối người dùng dựa trên mức độ tương hợp

Môn: Lập trình J2EE · Chuyên đề: **Spring Data JPA và xây dựng CRUD** (Giáo trình Bài 5).
Thay ví dụ Book – Category bằng các bảng của đồ án: **RelationshipGoal – AppUser – Photo**.

## 1. Môi trường & phiên bản

| Thành phần | Phiên bản |
|---|---|
| JDK | 21 |
| Spring Boot | 3.5.7 (spring-boot-starter-parent) |
| Spring Data JPA / Hibernate | theo Spring Boot 3.5.7 (Hibernate 6.6.x) |
| MySQL | 8.4 chạy bằng Docker (`docker-compose.yml`) — driver `com.mysql:mysql-connector-j` |
| Docker | Docker Desktop (có sẵn Docker Compose v2) |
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
docker-compose.yml              MySQL 8.4 (root, mật khẩu rỗng, cổng 3306, database matching_db)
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

### 4.1. Khởi động MySQL bằng Docker Compose

Mở **Docker Desktop**, sau đó mở terminal tại thư mục gốc project (cùng cấp `docker-compose.yml`):

```bash
docker compose up -d            # tải image mysql:8.4 (lần đầu) và chạy container matching-mysql
docker compose logs -f mysql    # chờ dòng "ready for connections ... port: 3306" rồi Ctrl+C
```

Thông tin kết nối:

| Thuộc tính | Giá trị |
|---|---|
| Host / Port | `localhost` / `3306` |
| User / Password | `root` / *(để trống)* |
| Database | `matching_db` (tạo sẵn bởi biến `MYSQL_DATABASE`) |
| Charset | `utf8mb4` / `utf8mb4_unicode_ci` |
| Dữ liệu lưu ở | volume `mysql_data` (không mất khi tắt container) |

Các lệnh thường dùng:

```bash
docker compose ps                              # xem trạng thái container
docker exec -it matching-mysql mysql -uroot    # vào MySQL bằng dòng lệnh
docker compose stop                            # tạm dừng (giữ container + dữ liệu)
docker compose down                            # xóa container, GIỮ dữ liệu trong volume
docker compose down -v                         # xóa container + XÓA SẠCH dữ liệu (dùng để reset demo)
```

> Nếu báo lỗi cổng 3306 đã bị chiếm: tắt MySQL khác đang chạy trên máy (Laragon/XAMPP/MySQL Service),
> hoặc đổi `ports: ["3307:3306"]` trong `docker-compose.yml` và sửa URL trong `application.properties` thành `localhost:3307`.

### 4.2. Chạy ứng dụng

1. Mở thư mục project bằng IntelliJ IDEA → *Trust Project* → chờ Maven tải thư viện.
2. Cấu hình kết nối đã khớp với Docker trong `src/main/resources/application.properties` (không cần sửa):
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/matching_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true&characterEncoding=UTF-8
   spring.datasource.username=root
   spring.datasource.password=
   ```
3. Chạy `MatchingDemoApplication.main()` (hoặc `mvn spring-boot:run`).
4. Mở http://localhost:8080 → tự chuyển tới `/users`. Lần chạy đầu `DataSeeder` tạo 4 mục tiêu, 5 người dùng, 7 ảnh.

Chạy test (không cần MySQL, dùng H2): `mvn test`

### 4.3. Kết nối DBeaver

1. Database → **New Database Connection** → MySQL.
2. Host `localhost`, Port `3306`, Database `matching_db`, User `root`, Password để trống → **Test Connection**
   (lần đầu DBeaver hỏi tải driver → chọn **Download**).
3. Nếu báo *Public Key Retrieval is not allowed*: tab **Driver properties** đặt `allowPublicKeyRetrieval = true`.
4. Mở `sql/kiem_tra_du_lieu.sql` bằng SQL Editor (Ctrl+Enter chạy 1 câu, Alt+X chạy cả file).
   Xem ERD: chuột phải `matching_db` → **View Diagram**.

### 4.4. Reset dữ liệu về ban đầu (trước mỗi lần demo)

```bash
docker compose down -v
docker compose up -d
```
Chờ MySQL sẵn sàng rồi chạy lại ứng dụng → `DataSeeder` tạo lại dữ liệu mẫu.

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

| Lỗi | Nguyên nhân | Cách xử lý |
|---|---|---|
| `Communications link failure` | Container MySQL chưa chạy hoặc chưa sẵn sàng | `docker compose up -d`, chờ log "ready for connections" rồi chạy lại ứng dụng |
| `Bind for 0.0.0.0:3306 failed: port is already allocated` | Máy đã có MySQL khác chiếm cổng 3306 | Tắt MySQL cũ hoặc đổi cổng thành `3307:3306` |
| `Cannot connect to the Docker daemon` | Docker Desktop chưa mở | Mở Docker Desktop, chờ trạng thái *Engine running* |
| `Access denied for user 'root'` | Volume cũ được tạo với mật khẩu khác | `docker compose down -v` rồi `docker compose up -d` |
| `TransactionSystemException` / `ConstraintViolationException` khi lưu | Hibernate validate lại Entity lúc flush (trường `@Transient` có `@NotNull`) | Đã cấu hình `spring.jpa.properties.jakarta.persistence.validation.mode=none` |
| `LazyInitializationException` | Truy cập quan hệ LAZY ngoài transaction | Truy cập trong Service `@Transactional` hoặc dùng fetch join |
| Vòng lặp vô hạn khi trả JSON | `@OneToMany` ↔ `@ManyToOne` tham chiếu nhau | Dùng DTO hoặc `@JsonIgnore` |
| `Cannot delete or update a parent row (1451)` | Xóa bản ghi cha đang được khóa ngoại tham chiếu | Kiểm tra ở Service trước khi xóa |
| `NoSuchElementException` khi `findById().get()` | Bản ghi không tồn tại | Dùng `orElseThrow` với exception riêng |
