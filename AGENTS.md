---
description: Architecture, coding conventions, testing standards, and Git/PR rules for the FIT Backend (Spring Boot 3.5 / Java 21) repository.
---

# FIT Backend — Agent & Developer Guide

> [!NOTE]
> Quy chuẩn này áp dụng tự động cho toàn bộ repository `Backend`. Mọi tính năng mới, bug fix và Pull Request đều phải tuân thủ các quy tắc bên dưới.

---

## 1. Tech Stack & Project Overview

| Layer | Technology / Convention |
| :--- | :--- |
| **Runtime & Framework** | Java 21 · Spring Boot 3.5.4 · Maven (`pom.xml`) |
| **Database & Migration** | PostgreSQL · Spring Data JPA (`open-in-view=false`) · Liquibase |
| **Caching** | Redis · Spring Cache (`fit:` key prefix) |
| **Security & Auth** | Spring Security · JWT (`jjwt`) · Firebase Admin (Google Auth) |
| **External Integrations** | AWS S3 / CloudFront · Stripe · GHN Shipping · SMTP Mail · iText PDF |
| **Base Package** | `com.spring.fit.backend` |

### Feature-First Module Layout

Các business module nằm trực tiếp dưới `src/main/java/com/spring/fit/backend/`:
`cart` · `category` · `common` · `email` · `order` · `payment` · `product` · `promotion` · `recommendation` · `refund` · `report` · `review` · `security` · `user` · `voucher` · `wishlist`

```text
<module>/
├── controller/                        # @RestController, @RequestMapping("/api/...")
├── domain/
│   ├── dto/                           # Request & Response DTOs
│   └── entity/                        # JPA Entities
├── repository/                        # Spring Data JPA repositories
└── service/
    ├── <Module>Service.java           # Service interface
    └── impl/<Module>ServiceImpl.java  # Business logic implementation
```

---

## 2. Coding Standards

| Area | Standard |
| :--- | :--- |
| **DI** | Dùng constructor injection qua Lombok `@RequiredArgsConstructor` + `private final`. Không dùng field `@Autowired`. |
| **Controller** | Giữ controller mỏng; expose dưới `/api/...`; trả về `ResponseEntity<T>`; phân trang bằng `PageResult<T>`. |
| **Validation** | Validate input bằng Jakarta Validation (`@Valid`, `@NotNull`, `@NotBlank`, `@Min`, `@Max`, ...). |
| **Service** | Tách `Service` interface và `ServiceImpl` (`@Service`, `@RequiredArgsConstructor`, `@Slf4j`, `@Transactional`). Dùng `@Transactional(readOnly = true)` cho truy vấn chỉ đọc khi phù hợp. |
| **Exceptions** | Ném `ErrorException(HttpStatus.<STATUS>, "message")` để `AdviceController` format thống nhất thành `ErrorResponse`. |
| **Caching** | Luôn cân nhắc `@CacheEvict` khi tạo/sửa/xóa entity đang được cache trên Redis. |
| **Secrets** | Chỉ đọc key/secret từ biến môi trường trong `application.properties`; không hardcode credential trong code. |

> [!IMPORTANT]
> **Liquibase Migrations:** Mọi thay đổi schema hoặc seed data phải tạo file SQL version mới trong `src/main/resources/db/changelog/changes/` theo mẫu `vX.Y.Z_<short_description>.sql` và khai báo trong `src/main/resources/db/changelog/db.changelog-master.xml`. **Tuyệt đối không chỉnh sửa** các file changelog đã chạy trước đó.

---

## 3. Testing & Regression Gate

- **Cấu trúc test:** Đặt dưới `src/test/java/com/spring/fit/backend/<module>/...` tương ứng với `src/main`.
- **Phạm vi bắt buộc** cho mọi feature / bug fix:
  - Happy path(s)
  - Validation, edge cases và `ErrorException` / HTTP error status tương ứng
  - Regression test tái hiện lại bug (đối với bug fix)

### Verification Commands

| Step | Command | Purpose |
| :--- | :--- | :--- |
| **1. Targeted Test** | `mvn test -Dtest=<TestClassName>` | Xác minh nhanh module vừa thay đổi |
| **2. Regression Test** | `mvn test` | Chạy toàn bộ test suite trước khi commit / mở PR |

> [!CAUTION]
> Không dùng `-DskipTests` để bỏ qua test đang fail trừ khi người dùng yêu cầu trực tiếp.

---

## 4. Git & Pull Request Workflow

| Rule | Convention |
| :--- | :--- |
| **Base Branch** | `main` (trừ khi người dùng chỉ định nhánh khác) |
| **Branch Naming** | `feat/<kebab-case>` · `fix/<kebab-case>` · `refactor/<kebab-case>` · `chore/<kebab-case>` · `test/<kebab-case>` |
| **Commit Format** | Conventional Commits: `feat: ...`, `fix: ...`, `test: ...`, `refactor: ...`, `chore: ...`, `ci: ...` |
| **PR Creation** | Dùng GitHub CLI (`gh pr create --base main`), ghi rõ tóm tắt thay đổi, ảnh hưởng API/DB và kết quả test |
| **Post-Merge Cleanup** | Tự động xóa branch sau khi PR được merge (repo bật **Automatically delete head branches**; nếu merge bằng CLI luôn truyền `gh pr merge --delete-branch`) |

> [!CAUTION]
> - **Không bao giờ** commit hoặc push trực tiếp lên `main`.
> - **Scope Discipline:** Chỉ stage và commit các file thuộc đúng requirement hiện tại; giữ nguyên các thay đổi local không liên quan.
> - **Cấm commit file nhạy cảm:** `account.txt`, `.env`, `.env.*`, `env.txt`, `*_accessKeys.csv`, `*.csv`, hoặc bất kỳ file nào chứa mật khẩu / token / API key.
