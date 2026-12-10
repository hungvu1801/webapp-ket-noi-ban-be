# Demo Spring Data JPA, CRUD và Spring Security — Nền tảng web kết nối người dùng

Môn: Lập trình J2EE. Đồ án dùng các bảng **Role – RelationshipGoal – AppUser – Photo**, trang Thymeleaf, và đăng nhập bằng Spring Security.

## 1. Môi trường cần cài

| Thành phần | Phiên bản / ghi chú |
|---|---|
| JDK | 21 (hoặc mới hơn). Kiểm tra: `java -version` |
| Maven | 3.9+ nếu chạy bằng dòng lệnh. IntelliJ IDEA có sẵn Maven |
| Docker Desktop | Đang ở trạng thái *Engine running*. Cần Docker Compose v2 (`docker compose version`) |
| Spring Boot | 3.5.7 |
| MySQL | 8.4, chạy trong Docker, cổng `3306` |
| Kho ảnh | Floci (S3 tương thích) trong Docker, cổng `4566`, bucket `matching-photos` |
| Trình duyệt | http://localhost:8080 |

Không cần cài MySQL trên máy. Không cần tài khoản AWS: ảnh tải lên đi vào Floci trên máy local.

## 2. Chạy lần đầu

Làm đúng thứ tự này. Ứng dụng chỉ kết nối được khi MySQL đã in dòng `ready for connections`.

### Bước 1. Bật Docker và tạo database

Mở Docker Desktop, rồi mở terminal tại thư mục gốc project (cùng cấp `docker-compose.yml`):

```bash
docker compose up -d
docker compose logs -f mysql
```

Đợi dòng `ready for connections ... port: 3306`, rồi nhấn Ctrl+C. Lệnh `up -d` cũng chạy Floci và tạo bucket `matching-photos`. Kiểm tra:

```bash
docker compose ps
```

`mysql` phải là `Up`, `floci` phải là `Up` và `healthy`. Container `s3-init` chạy một lần rồi thoát là bình thường.

### Bước 2. Chạy ứng dụng

Trong IntelliJ IDEA: *Trust Project*, đợi Maven tải thư viện, rồi chạy `MatchingDemoApplication.main()`.

Hoặc trong terminal tại thư mục gốc:

```bash
mvn spring-boot:run
```

Đợi log `Started MatchingDemoApplication`. Hibernate tự tạo hoặc cập nhật bảng (`ddl-auto=update`). Không cần chạy file SQL để tạo schema.

### Bước 3. Đăng nhập

Mở http://localhost:8080. Trang chủ chuyển tới form đăng nhập.

Lần chạy đầu, khi bảng `relationship_goals` còn trống, `DataSeeder` tạo 2 role, 4 mục tiêu và 6 tài khoản. Mật khẩu trong database là chuỗi BCrypt, không phải chữ trên form.

| Tên đăng nhập | Mật khẩu gõ trên form | Sau khi đăng nhập |
|---|---|---|
| `admin` | `admin123` | Danh sách mọi hồ sơ (`/users`) và trang mục tiêu (`/goals`) |
| `minhanh` | `user123` | Chỉ hồ sơ Nguyễn Minh Anh |
| `quocbao` | `user123` | Chỉ hồ sơ Trần Quốc Bảo |
| `thuha` | `user123` | Chỉ hồ sơ Lê Thu Hà |
| `duclong` | `user123` | Chỉ hồ sơ Phạm Đức Long |
| `ngoctram` | `user123` | Chỉ hồ sơ Võ Ngọc Trâm |

Tên đăng nhập không phân biệt hoa thường. **Tạo tài khoản** trên trang đăng nhập luôn tạo role `USER`. Không ai tự đăng ký thành admin.

Lần chạy đầu, seeder cũng tải `profile1.jpg` … `profile5.jpg` trong `src/main/resources/profileImage` lên Floci và ghi URL đó vào bảng `photos` (mỗi người một ảnh chính: Minh Anh, Quốc Bảo, Thu Hà, Đức Long, Ngọc Trâm). Admin không có ảnh mẫu. Ảnh thêm sau này từ form vẫn là JPEG, PNG hoặc WebP, tối đa 5 MB.

### Bước 4. Chạy test

Test dùng H2 trong bộ nhớ, không cần Docker:

```bash
mvn test
```

## 3. Ai làm được gì

**USER** (tài khoản mẫu và tài khoản vừa đăng ký):

- Xem và sửa hồ sơ của chính mình tại `/account`
- Thêm ảnh, bấm **Đặt làm ảnh chính**, xóa tài khoản của mình
- Mở `/users` hoặc `/goals` thì nhận trang 403
- Mở **Matching** cạnh Hồ sơ của tôi để lật từng người tương hợp: ảnh, tên, tuổi và giới thiệu
- Bấm **Nhắn tin** trên thẻ, hoặc mở **Tin nhắn**, để chat với người đã được ghép

**ADMIN** (`admin`):

- Xem, tìm, thêm, sửa, xóa mọi hồ sơ
- Đổi ảnh chính của người khác
- Thêm và xóa mục tiêu kết nối. Mục tiêu đang có người dùng thì không xóa được
- Xem mọi cặp giữa người dùng và bấm **Tính lại**. Tài khoản admin không được chấm

### Tương hợp

Bảng `matching` lưu mỗi cặp người dùng một lần (`user1_id` là người có id nhỏ hơn). Tài khoản ADMIN không có trong bảng. Chuỗi đem so là tên mục tiêu, mô tả mục tiêu và giới thiệu.

Phần trăm là trung bình ba độ cosine:

- **sklearn** — TF-IDF rồi cosine, cùng công thức `TfidfVectorizer` + `cosine_similarity`, tính riêng trên từng cặp
- **spaCy** — cosine của vector tài liệu (trung bình vector từ), cùng phép `Doc.similarity`
- **BERT** — cosine của embedding câu, cùng phép encode rồi `cos_sim`

Ứng dụng tính ba phép này trong Java khi tạo, sửa hoặc xóa hồ sơ, và khi bảng còn trống lúc khởi động. Không cần cài Python. File `python/benchmark_matching.py` là bản gốc dùng sklearn, spaCy `en_core_web_md` và `all-MiniLM-L6-v2` nếu muốn đối chiếu; hai model đó là tiếng Anh và khá nặng, còn vector từ / embedding câu trong ứng dụng dùng feature hashing để chạy được ngay trên tiếng Việt.

Nút **Đăng xuất** ở góc trên. Để trống ô mật khẩu khi sửa hồ sơ thì mật khẩu cũ được giữ.

### Tin nhắn

Hai người đã có dòng trong `matching` nhắn cho nhau theo thời gian thực. Tài khoản ADMIN không chat. Không có chat nhóm.

Tin được lưu ở bảng `messages` (`sender_id`, `recipient_id`, `body` tối đa 1000 ký tự, `sent_at`). Mở cuộc trò chuyện thì trang đọc lịch sử từ MySQL. Kết nối STOMP tại `/ws` (SockJS) chỉ đẩy những tin đến sau đó: server gửi tới `/user/queue/messages` của cả người gửi và người nhận. Người kia đang tắt máy thì tin nằm sẵn trong database lần họ mở lại.

Menu **Tin nhắn** nằm cạnh **Matching**.

## 4. Kết nối và dữ liệu

| Thuộc tính | Giá trị |
|---|---|
| Ứng dụng | http://localhost:8080 |
| MySQL | `localhost:3306`, user `root`, mật khẩu trống, database `matching_db` |
| Ảnh (Floci) | http://localhost:4566 , bucket `matching-photos`, key `test` / `test` |
| Dữ liệu MySQL | volume `mysql_data` — còn sau `docker compose stop` và `docker compose down` |
| Seeder | Chỉ chạy khi `relationship_goals` đang rỗng |

DBeaver: Database → New Database Connection → MySQL. Host `localhost`, port `3306`, database `matching_db`, user `root`, password để trống. Nếu báo *Public Key Retrieval is not allowed*, tab Driver properties đặt `allowPublicKeyRetrieval = true`. File kiểm tra: `sql/kiem_tra_du_lieu.sql`.

Reset về dữ liệu mẫu (xóa hết hồ sơ đã thêm):

```bash
docker compose down -v
docker compose up -d
```

Đợi MySQL `ready for connections`, rồi chạy lại ứng dụng. Cần reset nếu đăng nhập báo sai mật khẩu sau khi đổi schema, hoặc bảng `users` cũ không có `username` / `password` / `role_id`.

Đổi cổng khi bị chiếm:

- MySQL `3306`: tắt MySQL của Laragon, XAMPP hoặc Windows Service, hoặc sửa `ports` trong `docker-compose.yml` thành `"3307:3306"` và sửa URL trong `src/main/resources/application.properties` thành `localhost:3307`.
- Floci `4566`: tắt chương trình đang giữ cổng đó, hoặc đổi cả `ports` của service `floci` và `app.s3.endpoint` / `app.s3.public-base-url`.
- Ứng dụng `8080`: tắt bản đang chạy, hoặc thêm `--server.port=8081` khi chạy.

## 5. Mô hình dữ liệu

```
roles (1) ───< (N) users (N) >─── (1) relationship_goals
  id PK              id PK
  name UNIQUE        username UNIQUE
                     password          (BCrypt)
                     role_id FK -> roles.id
                     goal_id FK -> relationship_goals.id
users (1) ───< (N) photos
                     user_id FK -> users.id
                     url, is_primary
users (1) ───< (N) matching >─── (1) users
                     user1_id, user2_id
                     sklearn_score, spacy_score, bert_score, match_percent
users (1) ───< (N) messages >─── (1) users
                     sender_id, recipient_id, body, sent_at
```

- Xóa user thì xóa luôn dòng ảnh (`cascade` + `orphanRemoval`), các dòng `matching` và các tin `messages` của người đó. File trong Floci không bị xóa theo.
- Không xóa được mục tiêu hoặc role khi còn user tham chiếu.

## 6. Việc nên thử sau khi chạy được

1. Đăng nhập `minhanh` / `user123` → chỉ thấy hồ sơ của Minh Anh. Mở http://localhost:8080/users → trang 403.
2. Đăng xuất, đăng nhập `admin` / `admin123` → danh sách hồ sơ. Tìm `anh` → còn người có tên chứa "anh".
3. Thêm người dùng đủ 18 tuổi, có username, mật khẩu và mục tiêu → có dòng mới. Ngày sinh dưới 18 tuổi, email trùng hoặc để trống → form báo lỗi, không lưu.
4. Sửa thành phố của một hồ sơ → danh sách đổi theo.
5. Xóa một user có ảnh → user và các dòng trong `photos` biến mất.
6. Vào `/goals`, xóa "Mối quan hệ nghiêm túc" → thông báo đang có người tham chiếu, mục tiêu vẫn còn.
7. Mở `/users/9999` → trang 404.
8. Mở **Matching** cạnh Hồ sơ của tôi. Ảnh người tương hợp ở giữa; mũi tên trái/phải đổi hồ sơ. Mỗi thẻ có tên, tuổi và giới thiệu. Tài khoản Quản trị không xuất hiện.
9. Đăng nhập hai trình duyệt bằng `minhanh` và `quocbao`. Từ Matching bấm **Nhắn tin**. Gửi một câu: câu đó hiện ngay ở cả hai phía. Tải lại trang thì câu vẫn còn.

## 7. Lỗi thường gặp

| Hiện tượng | Cách xử lý |
|---|---|
| `Cannot connect to the Docker daemon` | Mở Docker Desktop và đợi *Engine running* |
| `Communications link failure` | MySQL chưa sẵn sàng. `docker compose up -d`, đợi `ready for connections`, chạy lại ứng dụng |
| `Bind for 0.0.0.0:3306 failed: port is already allocated` | Tắt MySQL khác hoặc đổi cổng như mục 4 |
| `Web server failed to start. Port 8080 was already in use` | Tắt tiến trình đang chiếm 8080, hoặc chạy cổng khác |
| `Access denied for user 'root'` | Volume MySQL cũ dùng mật khẩu khác. `docker compose down -v` rồi `docker compose up -d` |
| Đăng nhập báo sai mật khẩu với `admin` / `admin123` | Database không phải bản seeder vừa tạo. Reset theo mục 4, rồi chạy lại ứng dụng |
| Trang 403 khi mở `/users` | Đang đăng nhập bằng USER. Dùng `admin` / `admin123` |
| Tải ảnh báo không tới được kho ảnh | `docker compose ps` phải thấy `floci` healthy. Ảnh phải là JPEG, PNG hoặc WebP, không quá 5 MB |
| `Could not reach photo storage` lúc khởi động hoặc lúc bấm lưu ảnh | Floci chưa chạy, hoặc `app.s3.endpoint` không khớp cổng |
