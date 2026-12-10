-- =====================================================================
-- Truy vấn kiểm tra dữ liệu MySQL TRƯỚC / SAU mỗi thao tác CRUD
-- Chạy trong DBeaver: kết nối MySQL localhost:3306 (root) > SQL Editor > Ctrl+Enter (1 câu) / Alt+X (cả file)
-- =====================================================================
USE matching_db;

-- 1. Xem cấu trúc bảng do Hibernate tự sinh (ddl-auto=update)
SHOW TABLES;
DESCRIBE users;
SHOW CREATE TABLE users;    -- thấy FOREIGN KEY (goal_id) REFERENCES relationship_goals (id)
SHOW CREATE TABLE photos;   -- thấy FOREIGN KEY (user_id) REFERENCES users (id)

-- 2. Danh sách người dùng kèm tên mục tiêu (JOIN qua khóa ngoại)
SELECT u.id, u.full_name, u.email, u.gender, u.birth_date, u.city,
       u.goal_id, g.name AS goal_name
FROM users u
LEFT JOIN relationship_goals g ON g.id = u.goal_id
ORDER BY u.id;

-- 3. Số ảnh của từng người dùng (quan hệ 1:N)
SELECT u.id, u.full_name, COUNT(p.id) AS so_anh
FROM users u LEFT JOIN photos p ON p.user_id = u.id
GROUP BY u.id, u.full_name;

-- 4. Số người dùng theo từng mục tiêu (dùng khi demo xóa mục tiêu bị chặn)
SELECT g.id, g.name, COUNT(u.id) AS so_nguoi_dung
FROM relationship_goals g LEFT JOIN users u ON u.goal_id = g.id
GROUP BY g.id, g.name;

-- 5. Kiểm tra 1 bản ghi cụ thể (đổi id cho phù hợp)
SELECT * FROM users  WHERE id = 1;
SELECT * FROM photos WHERE user_id = 1;

-- 6. (Minh họa lỗi khóa ngoại ở mức CSDL) - MySQL sẽ báo lỗi 1451
-- DELETE FROM relationship_goals WHERE id = 1;

-- 7. Bảng tương hợp: mỗi cặp một dòng, % là trung bình sklearn / spaCy / BERT
SELECT m.user1_id, u1.full_name AS user1, m.user2_id, u2.full_name AS user2,
       ROUND(m.sklearn_score * 100, 1) AS sklearn,
       ROUND(m.spacy_score * 100, 1) AS spacy,
       ROUND(m.bert_score * 100, 1) AS bert,
       m.match_percent
FROM matching m
JOIN users u1 ON u1.id = m.user1_id
JOIN users u2 ON u2.id = m.user2_id
ORDER BY m.match_percent DESC, m.user1_id, m.user2_id;
