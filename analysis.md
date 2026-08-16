- Bài 4: Sáng tạo — Module ETL Resume Parser (Rikkei Academy HR)

- 1. Sơ đồ ASCII mô tả chi tiết luồng dữ liệu ETL:
    - Luồng xử lý từ khi nhận CV thô cho đến khi lưu Database:
      [ Raw Resume Text ] (CV Thô)
      │
      ▼ [ EXTRACT & TRANSFORM ]
      ┌────────────────────────────────────────────────────────┐
      │ 1. Tạo Prompt + BeanOutputConverter                    │
      │ 2. Gọi LLM qua ChatModel (Không nằm trong Transaction) │
      │ 3. Parse JSON thành Java Record: CandidateExtraction  │
      └────────────────────────────────────────────────────────┘
      │
      ▼ [ VALIDATE ]
      ┌────────────────────────────────────────────────────────┐
      │ 1. Kiểm tra fullName không được rỗng                   │
      │ 2. Kiểm tra email hợp lệ theo Regex                    │
      │ 3. Kiểm tra yearsExperience >= 0                       │
      └────────────────────────────────────────────────────────┘
      │
      ▼ [ LOAD ] (Bắt đầu @Transactional)
      ┌────────────────────────────────────────────────────────┐
      │ 1. Map Record sang JPA Entity Candidate               │
      │ 2. Lưu vào Database thông qua CandidateRepository      │
      │ 3. Commit Transaction & đóng Connection               │
      └────────────────────────────────────────────────────────┘
      │
      ▼
      [ Database (PostgreSQL / MySQL / H2) ]

- 2. Phân tích Trade-off về @Transactional khi gọi LLM API:
    - Đặt LLM Call BÊN TRONG @Transactional (Anti-pattern nguy hiểm):
        - Rủi ro cạn kiệt Connection Pool (Database Starvation): Khi bước vào phương thức @Transactional, Spring sẽ mượn 1 Connection từ HikariCP. Cuộc gọi LLM qua mạng mất từ 3-15 giây khiến connection bị chiếm dụng vô ích trong suốt thời gian chờ mạng, làm cạn kiệt connection pool của hệ thống, gây nghẽn và sập các request khác.
        - Ưu điểm duy nhất: Tự động rollback toàn bộ nếu có lỗi xảy ra ở bất kỳ bước nào.
    - Đặt LLM Call BÊN NGOÀI @Transactional (Best Practice chuẩn kiến trúc):
        - Ưu điểm vượt trội: Connection DB chỉ được mượn tại thời điểm thực hiện thao tác lưu (vài mili-giây sau khi LLM đã parse xong và validate thành công), giải phóng pool ngay lập tức, chịu tải cao.
        - Nhược điểm: Phải tách logic thành 2 bước (bước gọi AI bên ngoài, bước lưu DB bọc trong transaction riêng).

- 3. Cấu trúc 4 thành phần mã nguồn đã triển khai trong project:
    - CandidateExtraction (Java Record): Đại diện cho dữ liệu có cấu trúc bóc tách từ CV, gồm fullName, phone, email, skills (List String), yearsExperience. Vị trí: com.rikkei.ai.dto.CandidateExtraction.
    - Candidate (JPA Entity): Đại diện cho bảng candidates trong cơ sở dữ liệu với các trường tương ứng. Vị trí: com.rikkei.ai.entity.Candidate.
    - CandidateRepository (Spring Data JPA): Kế thừa JpaRepository để thao tác CRUD với database. Vị trí: com.rikkei.ai.repository.CandidateRepository.
    - CandidateETLService (Service): Triển khai quy trình ETL hoàn chỉnh, bóc tách ngoài transaction, thực hiện 3 bước kiểm tra hợp lệ (validate họ tên, validate email regex, validate số năm kinh nghiệm) trước khi lưu vào DB. Vị trí: com.rikkei.ai.service.CandidateETLService.

- 4. Minh chứng chạy thực tế (Prompt & JSON kết quả của LLM):
    - Dữ liệu CV đầu vào: Ứng viên: Lê Hoàng Long. Email: long.le@rikkei.edu.vn. SĐT: 0988776655. Có 4 năm kinh nghiệm lập trình Java, Spring Boot, Microservices, Docker.
    - Kết quả JSON sạch do LLM trả về: {"fullName":"Lê Hoàng Long","phone":"0988776655","email":"long.le@rikkei.edu.vn","skills":["Java","Spring Boot","Microservices","Docker"],"yearsExperience":4}