# 00 — Tổng quan Hệ thống, Luồng Nghiệp vụ & Quy tắc Nền tảng

> **Mã tài liệu:** `DOC-00`  
> **Tên tài liệu:** Tổng quan Hệ thống — Auction Platform  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Trạng thái:** `Ready for Review`  
> **Tài liệu liên quan:** [README.md](./README.md) · [rbac.md](./rbac.md) · [_REVIEW-NOTES.md](./_REVIEW-NOTES.md)

---

## 1. Thông tin Dự án & Kiến trúc Tổng quan

### 1.1. Hồ sơ Hệ thống

| Thuộc tính | Giá trị chuẩn hóa (To-Be) |
| :--- | :--- |
| **Tên hệ thống** | **Auction Platform** — Nền tảng Đấu giá Trực tuyến & Ký quỹ Escrow |
| **Loại ứng dụng** | Standalone Web Application (Ứng dụng độc lập, **không phải SaaS multi-tenant**) |
| **Kiến trúc Backend** | Modular Monolith kết hợp **Hexagonal Architecture (Ports & Adapters)** & **Clean DDD v3.0** (Java 21, Spring Boot 3.3) |
| **Kiến trúc Frontend** | Single-Page Application (React, Vite, React Router, Zustand, Tailwind CSS, STOMP WebSocket client) |
| **Lưu trữ & Hạ tầng** | PostgreSQL (CSDL quan hệ chính + Flyway migration), Redis (Cache, Token Blacklist, TTL Scheduler), WebSocket/STOMP (Realtime) |
| **Tích hợp bên thứ ba** | Cloudinary (lưu trữ ảnh sản phẩm, bằng chứng, tài liệu eKYC chế độ `private`), FPT.AI (OCR & xác thực eKYC CCCD), VNPay & MoMo (cổng thanh toán nạp ví và thanh toán đơn hàng), Google & Facebook OAuth2 |

### 1.2. Kiến trúc Phân tầng (Hexagonal / Clean DDD)

Mọi Bounded Context đều tuân thủ chiều phụ thuộc hướng tâm bất biến:

```text
Presentation Layer  ──►  Application Layer  ──►  Domain Layer (Pure Java)  ◄──  Infrastructure Layer
(REST, DTO, Advice)      (UseCase, Service,      (AggregateRoot, Entity,         (JPA, Redis, VNPay,
                          Port/In, Port/Out)      VO, Event, Repo Port)           MoMo, STOMP, FPT.AI)
```

### 1.3. Đồ thị Phụ thuộc Liên Module (Acyclic Bounded Context DAG)

Hệ thống gồm 7 phân hệ nghiệp vụ phối hợp một chiều (không vòng lặp phụ thuộc):

```mermaid
flowchart LR
    ID["MOD-01: Identity & Auth"]
    CAT["MOD-02: Catalog & Product"]
    AUC["MOD-03: Auction & Bidding"]
    PAY["MOD-04: Wallet, Payment & Escrow"]
    DIS["MOD-05: Dispute Resolution"]
    NOTI["MOD-06: Notification & Realtime"]
    AUD["MOD-07: Analytics & Audit Log"]

    AUC --> ID
    AUC --> CAT
    PAY --> ID
    PAY --> CAT
    PAY --> AUC
    NOTI --> ID
    NOTI --> AUC
    NOTI --> PAY
    DIS --> ID
    DIS --> CAT
    DIS --> AUC
    DIS --> PAY
    DIS --> NOTI
    AUD --> ID
    AUD --> AUC
    AUD --> PAY
    AUD --> DIS
```

> **Quy ước giao tiếp liên module:**
> - **Truy vấn / Tác vụ đồng bộ theo chiều DAG:** Qua `Port/Out` (Application) được hiện thực bởi `Adapter` (Infrastructure).
> - **Phản ứng bất đồng bộ hoặc tách coupling (ví dụ: tạo đơn sau thắng đấu giá, hoàn cọc người thua, gửi thông báo, ghi Audit Log):** Qua **Domain Events** xử lý sau khi commit thành công (`AFTER_COMMIT`).

---

## 2. Bảng Thuật ngữ (Glossary)

| # | Thuật ngữ | Tên tiếng Việt / Mô tả chuẩn hóa |
| :---: | :--- | :--- |
| 1 | **Auction (Phiên đấu giá)** | Phiên mở bán cạnh tranh một sản phẩm trong khung thời gian `[startTime, endTime]` với giá khởi điểm, bước giá và quy tắc cọc xác định. |
| 2 | **Bidder (Người đấu giá)** | Tài khoản `USER` tham gia đặt giá trong phiên đấu giá; khi thắng phiên trở thành **Buyer (Người mua)**. |
| 3 | **Seller (Người bán)** | Tài khoản `USER` đã hoàn tất eKYC (`VERIFIED`), đủ từ 18 tuổi trở lên và có điểm uy tín `>= 50`, được phép tạo sản phẩm và mở phiên đấu giá. |
| 4 | **Start Price (Giá khởi điểm)** | Mức giá ban đầu của phiên đấu giá; là ngưỡng xét duyệt tự động (`< 50.000.000 ₫`) hay cần Admin phê duyệt (`>= 50.000.000 ₫`). |
| 5 | **Step Price (Bước giá)** | Mức chênh lệch tối thiểu mà lượt đặt giá mới phải cao hơn `currentPrice` (`bidAmount >= currentPrice + stepPrice`). |
| 6 | **Reserve Price (Giá sàn bí mật)** | Mức giá tối thiểu do Seller cài đặt (tùy chọn). Khi hết giờ, nếu giá đặt cao nhất `< reservePrice`, phiên kết thúc `FAILED` và hoàn cọc toàn bộ người tham gia. |
| 7 | **Buy Now Price (Giá mua ngay)** | Mức giá chốt phiên tức thì (tùy chọn, `> startPrice`). Khi có lượt đặt giá `>= buyNowPrice`, phiên đóng ngay lập tức mà không kích hoạt Anti-Snipe. |
| 8 | **Anti-Snipe (Chống cướp giá phút chót)** | Cơ chế tự động gia hạn `endTime` thêm `extendMinutes` nếu có lượt đặt giá hợp lệ rơi vào cửa sổ `antiSnipeWindowMinutes` (mặc định 5 phút cuối) khi `autoExtend = true`, đồng thời dời lịch đóng trên Redis. |
| 9 | **Deposit (Tiền đặt cọc)** | Khoản tiền tạm khoá từ `available_balance` sang `frozen_balance` trong ví Bidder ngay ở lần đặt giá đầu tiên trong phiên để cam kết trách nhiệm thanh toán. |
| 10 | **Auction Registration** | Bản ghi đăng ký tham gia phiên của một Bidder, theo dõi số tiền cọc và trạng thái cọc (`PAID`, `REFUNDED`, `FORFEITED`). |
| 11 | **Auction Record (Kết quả xếp hạng)** | Bản ghi kết quả xếp hạng Top 3 người trả giá cao nhất (theo từng User duy nhất) khi phiên kết thúc (`winningRank = 1, 2, 3`), trạng thái `PENDING_PAYMENT`, `LOSE`, `WIN`, `CANCELLED`. |
| 12 | **Standby Promotion (Đôn hạng dự bị)** | Cơ chế tự động đôn người xếp hạng kế tiếp (Rank 2, rồi Rank 3) lên `PENDING_PAYMENT` với hạn thanh toán mới (48 giờ) khi người thắng trước đó bỏ cọc/quá hạn. |
| 13 | **Deposit Forfeiture (Tịch thu cọc)** | Hành động khấu trừ vĩnh viễn khoản cọc trong `frozen_balance` và trừ điểm uy tín (`-20`) khi người thắng phiên không thanh toán trong thời hạn quy định. |
| 14 | **Escrow (Ký quỹ giao dịch)** | Cơ chế nền tảng tạm giữ toàn bộ giá trị đơn hàng (`totalAmount`) trong `frozen_balance` của Seller cho tới khi Buyer xác nhận nhận hàng, hoàn tất đánh giá hoặc Admin phân xử tranh chấp. |
| 15 | **Available Balance (Số dư khả dụng)** | Số tiền trong ví mà người dùng có thể dùng để đặt cọc, thanh toán đơn hàng hoặc tạo yêu cầu rút tiền. |
| 16 | **Frozen Balance (Số dư tạm giữ)** | Số tiền đang bị khoá cho tiền cọc phiên đấu giá, yêu cầu rút tiền chờ xử lý hoặc tiền bán hàng đang nằm trong Escrow. |
| 17 | **Platform Fee (Phí nền tảng)** | Khoản phí dịch vụ (mặc định `5%` trên `finalPrice` / `totalAmount`) được khấu trừ khi giải ngân Escrow cho Seller và ghi có vào **Ví Admin hệ thống**. |
| 18 | **Wallet PIN (Mã PIN ví)** | Mã bảo mật 6 chữ số (lưu dạng hash BCrypt) bắt buộc xác thực khi người dùng thanh toán đơn hàng bằng số dư ví hoặc thực hiện thao tác rút tiền. |
| 19 | **Ledger (`Transaction` + `balance_after`)** | Sổ cái lịch sử giao dịch bất biến ghi lại mọi biến động ví kèm số dư khả dụng ngay sau giao dịch (`balance_after`) phục vụ đối soát kế toán. |
| 20 | **eKYC (Định danh điện tử)** | Quy trình tải ảnh 2 mặt CCCD, trích xuất thông tin qua FPT.AI OCR và lưu ảnh tại thư mục `private` trên Cloudinary để nâng trạng thái người dùng lên `VERIFIED`. |
| 21 | **Reputation Score (Điểm uy tín)** | Thang điểm tin cậy của người dùng (khởi tạo `100`), biến động theo đánh giá đơn hàng (`+5` đến `-10`), bỏ cọc (`-20`) và kết quả khiếu nại (`-10` hoặc `-20`), được ghi vết tại `ReputationHistory`. |
| 22 | **Dispute (Khiếu nại / Tranh chấp)** | Yêu cầu can thiệp do Buyer gửi trong vòng `7` ngày kể từ lần cập nhật đơn hàng (`PAID`/`SHIPPING`), kèm tối đa `5` ảnh bằng chứng, khoá đơn sang `DISPUTED` chờ Admin phân xử. |
| 23 | **Dual-Layer Scheduler** | Kiến trúc lập lịch kết hợp **Redis Keyspace Expiration** (thời gian thực) và **DB Periodic Sweeper** (15 giây/lần) để kích hoạt phiên, đóng phiên và xử lý quá hạn thanh toán không bao giờ bị treo. |
| 24 | **Idempotency (Tính lũy đẳng)** | Thuộc tính đảm bảo cùng một thao tác/callback (như IPN VNPay/MoMo, đóng phiên, tạo đơn) dù bị gọi lặp nhiều lần vẫn chỉ tạo ra đúng một hiệu ứng nghiệp vụ duy nhất. |
| 25 | **Audit Log (Nhật ký kiểm toán)** | Bản ghi bất biến theo dõi ai (`actor`), làm gì (`action`), trên đối tượng nào (`entity`), khi nào (`timestamp`), từ đâu (`ip`, `correlation_id`) và dữ liệu trước/sau thay đổi (`before`/`after`). |

---

## 3. Các Luồng Nghiệp vụ Chính (End-to-End Core Flows)

### 3.1. Luồng 1 — Vòng đời Phiên đấu giá & Đặt giá Realtime

```mermaid
stateDiagram-v2
    [*] --> PENDING: Seller tạo phiên (startPrice >= 50M)
    [*] --> APPROVED: Seller tạo phiên (startPrice < 50M)
    PENDING --> APPROVED: Admin phê duyệt
    PENDING --> CANCELLED: Admin từ chối / hủy
    APPROVED --> ACTIVE: Đến startTime (Redis TTL hoặc DB Sweep)
    APPROVED --> CANCELLED: Admin hủy trước khi bắt đầu
    ACTIVE --> ACTIVE: Nhận bid hợp lệ (+ Anti-Snipe gia hạn endTime nếu trong 5 phút cuối)
    ACTIVE --> CLOSED: Bid >= buyNowPrice HOẶC hết giờ và đạt reservePrice
    ACTIVE --> FAILED: Hết giờ không có bid HOẶC highestBid < reservePrice
    CLOSED --> FAILED: Toàn bộ Top 3 bỏ cọc / quá hạn thanh toán
```

**Tóm tắt diễn biến chính:**
1. **Khởi tạo:** `USER` đạt chuẩn Verified Seller tải ảnh sản phẩm, nhập thông tin đấu giá (`startPrice`, `stepPrice`, `depositAmount`, `reservePrice`, `buyNowPrice`, `startTime`, `endTime`, `autoExtend`, `extendMinutes`). Nếu `startPrice < 50M` → `APPROVED` ngay và lập lịch; ngược lại → `PENDING` chờ Admin duyệt.
2. **Đặt giá (`placeBid`):** Khoá `Auction` (`FOR UPDATE`) → kiểm tra không phải chủ phiên → kiểm tra không phải người đang dẫn đầu (`ALREADY_LEADING`) → nếu lần đầu tham gia và `depositAmount > 0` thì khoá cọc ví (`available → frozen`, kiểm tra ví không `FROZEN`) → xác thực giá hợp lệ → reset cờ `isWinning = false` của bid cũ → lưu bid mới `isWinning = true` → nếu đạt `buyNowPrice` thì chốt phiên ngay, ngược lại nếu trong cửa sổ Anti-Snipe thì gia hạn `endTime` & dời lịch đóng trên Redis → phát WebSocket `NEW_BID` sau `AFTER_COMMIT`.
3. **Đóng phiên (`closeAuction`):** Kích hoạt bởi Redis TTL hoặc DB Sweeper (15s). Khoá `Auction`, xác minh `now >= endTime`. Nếu không có bid hoặc `highestBid < reservePrice` → `FAILED` & hoàn cọc 100% người tham gia. Ngược lại → tính `platformFee = finalPrice * 5%`, đóng `CLOSED`, tạo `AuctionRecord` cho Top 3 người dùng duy nhất (Rank 1: `PENDING_PAYMENT` hạn 48h; Rank 2–3: `LOSE`), phát `AuctionEndedEvent` để tạo `Order` và hoàn cọc cho những người ngoài cuộc thắng.

---

### 3.2. Luồng 2 — Thanh toán Ký quỹ (Escrow), Giao hàng, Đánh giá & Giải ngân

```mermaid
sequenceDiagram
    actor Buyer
    actor Seller
    participant OrderSvc as "MOD-04: Order & Escrow"
    participant Gateway as "VNPay / MoMo"
    participant Wallet as "Wallet & Ledger"
    participant AdminWallet as "System Admin Wallet"
    participant Noti as "MOD-06: Notification"

    Note over OrderSvc: AuctionEndedEvent (AFTER_COMMIT) -> Tạo Order (PENDING_PAYMENT)
    Buyer->>OrderSvc: Thanh toán đơn (Ví + PIN 6 số HOẶC VNPay/MoMo)
    alt Thanh toán bằng Ví
        OrderSvc->>Wallet: Khấu trừ (totalAmount - deposit) từ available + deposit từ frozen của Buyer
    else Thanh toán qua Cổng thanh toán
        OrderSvc->>Gateway: Tạo URL thanh toán cho phần (totalAmount - deposit)
        Gateway-->>OrderSvc: Callback / IPN (Verified + Lock + Idempotent)
        OrderSvc->>Wallet: Khấu trừ deposit từ frozen của Buyer
    end
    OrderSvc->>Wallet: Cộng totalAmount vào frozen_balance của Seller (ESCROW_HOLD)
    OrderSvc-->>OrderSvc: Order -> PAID, AuctionRecord -> WIN
    Seller->>OrderSvc: Cập nhật mã vận đơn & đơn vị vận chuyển (Order -> SHIPPING)
    Buyer->>OrderSvc: Xác nhận nhận hàng HOẶC Hoàn tất kèm đánh giá 1-5 sao
    OrderSvc->>Wallet: Giải ngân (totalAmount - platformFee) từ frozen -> available của Seller
    OrderSvc->>AdminWallet: Ghi có platformFee (5%) vào Ví Admin hệ thống
    OrderSvc-->>OrderSvc: Order -> COMPLETED (+ Cập nhật uy tín Seller nếu có đánh giá)
    OrderSvc->>Noti: Gửi thông báo ORDER_COMPLETED cho Seller
```

---

### 3.3. Luồng 3 — Quá hạn Thanh toán, Bỏ cọc & Đôn hạng Standby

```mermaid
flowchart TD
    A["Hết hạn 48h (Redis TTL hoặc DB Sweep)"] --> B["Khoá AuctionRecord (FOR UPDATE)"]
    B --> C{"Trạng thái vẫn là PENDING_PAYMENT?"}
    C -- "Không" --> Z["Bỏ qua (Idempotent)"]
    C -- "Có" --> D["AuctionRecord -> CANCELLED"]
    D --> E["Huỷ Order PENDING_PAYMENT tương ứng"]
    D --> F["Tịch thu cọc từ frozen_balance + Trừ 20 điểm uy tín"]
    D --> G{"Còn ứng viên Standby (Rank 2 / Rank 3)?"}
    G -- "Có" --> H["Đôn ứng viên hạng cao nhất lên PENDING_PAYMENT (+48h mới)"]
    H --> I["Tạo Order mới + Lập lịch hết hạn mới + Gửi AUCTION_PROMOTED"]
    G -- "Không" --> J["Auction -> FAILED + Thông báo Seller"]
```

---

### 3.4. Luồng 4 — Khiếu nại & Phân xử Tranh chấp

```mermaid
flowchart TD
    A["Buyer mở Dispute (Đơn PAID/SHIPPING, trong 7 ngày, tối đa 5 ảnh)"] --> B["Tạo Dispute (OPEN) + Chuyển Order -> DISPUTED"]
    B --> C["Thông báo Seller & Admin"]
    C --> D["Admin xem xét bằng chứng & ra quyết định (Khoá Order FOR UPDATE)"]
    D --> E{"Kết quả phân xử?"}
    E -- "BUYER_WIN" --> F["Trừ frozen_balance Seller -> Cộng 100% totalAmount vào ví Buyer (DISPUTE_REFUND)"]
    F --> G["Order -> CANCELLED + Trừ 20 uy tín Seller + Dispute -> RESOLVED"]
    E -- "SELLER_WIN" --> H["Trừ frozen_balance Seller -> Cộng (totalAmount - 5%) vào ví Seller & 5% vào Ví Admin hệ thống"]
    H --> I["Order -> COMPLETED + Trừ 10 uy tín Buyer + Dispute -> RESOLVED"]
```

---

## 4. Bảng Tổng hợp Quy tắc Nghiệp vụ (Business Rules — `BR-01` đến `BR-24`)

### 4.1. Nhóm Identity, eKYC & Uy tín

| Mã BR | Tên quy tắc | Mô tả quy tắc nghiệp vụ chuẩn (To-Be) | Module chính |
| :--- | :--- | :--- | :--- |
| **BR-01** | Duy nhất định danh tài khoản | `username`, `email` và `phone` phải là duy nhất trên toàn hệ thống (không trùng với các tài khoản đang hoạt động). Mật khẩu bắt buộc mã hóa BCrypt trước khi lưu. | `MOD-01` |
| **BR-02** | Trạng thái hoạt động tài khoản | Tài khoản có `isActive = false` hoặc đã soft-delete bị từ chối đăng nhập, bị từ chối làm mới Refresh Token và mọi Access Token cũ bị đưa vào Redis Blacklist. | `MOD-01` |
| **BR-03** | Điều kiện xác thực eKYC | Người dùng tải lên đủ 2 mặt CCCD hợp lệ; hệ thống trích xuất số CCCD (`identityCard`), ngày sinh, giới tính qua FPT.AI và lưu ảnh ở chế độ riêng tư (`private`). Khi thành công chuyển trạng thái sang `VERIFIED`. | `MOD-01` |
| **BR-04** | Quy tắc biến động Điểm uy tín | Tài khoản mới khởi tạo `100` điểm uy tín. Mọi thay đổi đều ghi vết vào `ReputationHistory`: đánh giá đơn hàng `5★ (+5)`, `4★ (+3)`, `3★ (0)`, `2★ (-5)`, `1★ (-10)`; bỏ cọc thắng đấu giá `-20`; Seller thua tranh chấp `-20`; Buyer khiếu nại sai `-10`. | `MOD-01`, `MOD-03`, `MOD-04`, `MOD-05` |

### 4.2. Nhóm Catalog, Tạo & Duyệt Phiên Đấu giá

| Mã BR | Tên quy tắc | Mô tả quy tắc nghiệp vụ chuẩn (To-Be) | Module chính |
| :--- | :--- | :--- | :--- |
| **BR-05** | Điều kiện mở phiên của Seller | Chỉ `USER` thỏa đồng thời 3 điều kiện mới được tạo phiên đấu giá: (1) Đủ `>= 18` tuổi tính theo ngày sinh eKYC, (2) Trạng thái xác thực `VERIFIED`, (3) `reputationScore >= 50`. | `MOD-03`, `MOD-01` |
| **BR-06** | Ràng buộc khung giá & thời gian phiên | `startPrice > 0`, `stepPrice > 0`, `depositAmount >= 0`, `endTime > startTime`. Nếu có `buyNowPrice > 0` thì bắt buộc `buyNowPrice > startPrice` (và `>= reservePrice` nếu có cả hai). Nếu có `reservePrice` thì `reservePrice >= startPrice`. | `MOD-03` |
| **BR-07** | Ngưỡng phê duyệt tự động phiên | Phiên có `startPrice < autoApprovePriceThreshold` (mặc định `50.000.000 ₫`) được tự động duyệt (`APPROVED`) và lập lịch ngay; phiên có `startPrice >= 50.000.000 ₫` vào trạng thái `PENDING` chờ `ADMIN` phê duyệt. | `MOD-03`, `MOD-02` |
| **BR-08** | Giới hạn chỉnh sửa & hủy phiên | Chỉ cho phép chỉnh sửa thông tin phiên khi phiên chưa diễn ra (không ở `ACTIVE`, `EXTENDED`, `CLOSED`). Admin không được hủy phiên đang `ACTIVE`/`EXTENDED` bằng thao tác xóa thường. | `MOD-03`, `MOD-02` |

### 4.3. Nhóm Đặt giá, Anti-Snipe, Buy Now & Đóng Phiên

| Mã BR | Tên quy tắc | Mô tả quy tắc nghiệp vụ chuẩn (To-Be) | Module chính |
| :--- | :--- | :--- | :--- |
| **BR-09** | Chặn xung đột lợi ích & tự đặt đè | Chủ phiên (Seller) bị cấm đặt giá trên phiên của chính mình (`CANNOT_BID_OWN_AUCTION`). Người đang giữ mức giá cao nhất hiện tại bị cấm tự đặt đè lên chính mình (`ALREADY_LEADING`). | `MOD-03` |
| **BR-10** | Bước giá & Ký quỹ cọc lần đầu | Phiên phải ở trạng thái `ACTIVE` trong khung `[startTime, endTime]`. Giá đặt phải thỏa `bidAmount >= currentPrice + stepPrice` (hoặc `>= buyNowPrice` khi mua ngay với `bidAmount > currentPrice`). Ở lượt đặt đầu tiên của mỗi Bidder trong phiên có `depositAmount > 0`, hệ thống khóa cọc từ ví trước khi chấp nhận bid; các lượt đặt tiếp theo của cùng Bidder không thu thêm cọc. | `MOD-03`, `MOD-04` |
| **BR-11** | Tính duy nhất của cờ `isWinning` | Tại mọi thời điểm trong một phiên đấu giá, chỉ duy nhất bản ghi `Bid` cao nhất mới có `isWinning = true`; mọi `Bid` trước đó của phiên phải được đặt lại `isWinning = false` trong cùng transaction đặt giá. | `MOD-03` |
| **BR-12** | Cơ chế Anti-Snipe & Reschedule | Khi `autoExtend = true`, `extendMinutes > 0`, không phải giao dịch Buy Now và thời gian còn lại `<= antiSnipeWindowMinutes` (mặc định 5 phút), hệ thống kéo dài `endTime` thêm `extendMinutes`, giữ trạng thái `ACTIVE` và lập tức cập nhật lại TTL lịch đóng trên Redis. | `MOD-03` |
| **BR-13** | Cơ chế Mua ngay (`Buy Now`) & Giá sàn (`Reserve Price`) | Nếu `bidAmount >= buyNowPrice`, phiên kết thúc ngay (`CLOSED`), không gia hạn Anti-Snipe và lập tức chốt người thắng. Khi hết giờ tự nhiên, nếu không có lượt đặt nào hoặc `highestBid < reservePrice`, phiên chuyển `FAILED` và hoàn cọc toàn bộ người tham gia. | `MOD-03`, `MOD-04` |
| **BR-14** | Đóng phiên an toàn, Top 3 & Đôn hạng 48h | Mọi thao tác đóng phiên và xử lý quá hạn đều khóa bản ghi (`FOR UPDATE`) và kiểm tra lại mốc thời gian thực (chống đóng sớm). Khi đóng thành công, lưu Top 3 Bidder duy nhất (Rank 1: `PENDING_PAYMENT` hạn `48h`; Rank 2–3: `LOSE`). Nếu Rank 1 quá hạn không thanh toán: huỷ `Order` chưa trả, tịch thu cọc, trừ `20` uy tín và đôn ứng viên kế tiếp với hạn `48h` mới; hết ứng viên → phiên `FAILED`. | `MOD-03`, `MOD-04` |

### 4.4. Nhóm Ví điện tử, Thanh toán, Escrow & Phí Nền tảng

| Mã BR | Tên quy tắc | Mô tả quy tắc nghiệp vụ chuẩn (To-Be) | Module chính |
| :--- | :--- | :--- | :--- |
| **BR-15** | Chặn chi tiêu trên Ví bị khóa (`FROZEN`) | Ví ở trạng thái `FROZEN` bị chặn mọi thao tác phát sinh nghĩa vụ mới của người dùng (`freezeBalance` cho cọc/rút tiền, `deductBalance` khi thanh toán bằng ví). Các luồng hệ thống như hoàn cọc, giải ngân Escrow và hoàn tiền tranh chấp vẫn thực thi bình thường để tránh treo tiền đối tác. | `MOD-04` |
| **BR-16** | Xác thực PIN Ví & Khấu trừ phần chênh lệch | Thanh toán đơn hàng bằng Ví bắt buộc người dùng đã thiết lập PIN 6 số và nhập đúng PIN. Số tiền khấu trừ thêm từ `available_balance` bằng `max(0, totalAmount - depositAmount)`, phần `depositAmount` được khấu trừ trực tiếp từ `frozen_balance` của Buyer. | `MOD-04` |
| **BR-17** | Idempotency & Chống cộng tiền 2 lần ở Gateway | Callback từ VNPay/MoMo bắt buộc xác minh chữ ký số, khoá `Transaction` (`FOR UPDATE`), đối khớp đúng số tiền (`callback.amount == tx.amount`), kiểm tra trạng thái `PENDING` và đảm bảo duy nhất cặp `(gateway_provider, gateway_tx_id)` trước khi ghi có ví hoặc xác nhận thanh toán đơn hàng. | `MOD-04` |
| **BR-18** | Ký quỹ Escrow & Khấu trừ Phí Nền tảng thống nhất | Khi đơn chuyển `PAID`, toàn bộ `totalAmount` được ghi có vào `frozen_balance` của Seller (`ESCROW_HOLD`). Khi hoàn tất (xác nhận nhận hàng, hoàn tất kèm đánh giá, hoặc `SELLER_WIN`), hệ thống luôn khấu trừ `platformFee` (mặc định `5%`, làm tròn `HALF_UP`, không vượt `totalAmount`) để chuyển vào **Ví Admin hệ thống** và chỉ giải ngân `totalAmount - platformFee` sang `available_balance` của Seller. | `MOD-04`, `MOD-05` |
| **BR-19** | Hoàn tiền Escrow khi Admin hủy đơn | Admin không được hủy đơn đã `COMPLETED` hoặc `CANCELLED`. Nếu Admin hủy đơn đang ở trạng thái `PAID`, `SHIPPING` hoặc `DISPUTED`, hệ thống bắt buộc khoá `Order`/`Wallet`, hoàn trả 100% `totalAmount` từ `frozen_balance` của Seller về `available_balance` của Buyer kèm giao dịch `DISPUTE_REFUND` và `balance_after`. | `MOD-04` |

### 4.5. Nhóm Tranh chấp (Dispute)

| Mã BR | Tên quy tắc | Mô tả quy tắc nghiệp vụ chuẩn (To-Be) | Module chính |
| :--- | :--- | :--- | :--- |
| **BR-20** | Điều kiện mở Khiếu nại | Chỉ **Buyer** của đơn hàng ở trạng thái `PAID` hoặc `SHIPPING` được mở khiếu nại trong vòng `disputeDaysToExpire` (mặc định `7` ngày kể từ lần cập nhật đơn gần nhất), mỗi đơn chỉ có tối đa 1 tranh chấp đang mở (`OPEN`/`UNDER_REVIEW`), kèm tối đa `5` ảnh bằng chứng. Khi mở thành công, đơn chuyển sang `DISPUTED`. | `MOD-05`, `MOD-04` |
| **BR-21** | Phân xử Tranh chấp bất biến | Chỉ `ADMIN` được phân xử tranh chấp ở trạng thái chưa đóng, với đơn hàng bắt buộc đang ở trạng thái `DISPUTED` (khoá `FOR UPDATE`). Quyết định `BUYER_WIN` hoàn 100% Escrow cho Buyer & trừ `20` uy tín Seller; `SELLER_WIN` giải ngân trừ phí nền tảng 5% cho Seller, ghi có phí về Ví Admin hệ thống & trừ `10` uy tín Buyer. Không cho phân xử lại tranh chấp đã `RESOLVED`/`CLOSED`. | `MOD-05`, `MOD-04`, `MOD-01` |

### 4.6. Nhóm Thông báo, Bảo mật, Soft-Delete & Audit

| Mã BR | Tên quy tắc | Mô tả quy tắc nghiệp vụ chuẩn (To-Be) | Module chính |
| :--- | :--- | :--- | :--- |
| **BR-22** | Phát tán Sự kiện & Thông báo sau Commit | Mọi thông báo Realtime (WebSocket `NEW_BID`, thông báo thắng phiên, đôn hạng, hoàn tất đơn, tranh chấp) và side-effects liên module chỉ được thực thi ở pha `AFTER_COMMIT` để đảm bảo dữ liệu đã bền vững trong CSDL. | `MOD-06`, `MOD-03`, `MOD-04` |
| **BR-23** | Không Xóa Cứng (Soft-Delete toàn hệ thống) | Mọi lệnh xóa trên người dùng, danh mục, phiên đấu giá, địa chỉ hoặc thông báo đều thực hiện bằng đánh dấu `deleted_at` hoặc chuyển trạng thái `CANCELLED`/`ARCHIVED`; dữ liệu tài chính (`transactions`, `orders`, `auction_records`, `audit_logs`) là bất biến (append-only / immutable). | Toàn hệ thống |
| **BR-24** | Bắt buộc Ghi Audit Log & Sổ cái `balance_after` | Mọi giao dịch ví bắt buộc lưu `balance_after`. Mọi tác động của `ADMIN` (khoá tài khoản/ví, duyệt/sửa/huỷ phiên, force-pay/huỷ đơn, phân xử khiếu nại, gửi thông báo toàn hệ thống) và thay đổi nhạy cảm của người dùng (đổi PIN, eKYC, rút tiền) phải ghi nhận vào bảng Audit Log tập trung kèm `correlation_id`. | `MOD-07`, `MOD-04` |

### 4.7. Bảng Tham số Cấu hình Nghiệp vụ Tập trung (`AppProperties`)

| Key cấu hình | Giá trị mặc định | Quy tắc sử dụng |
| :--- | :---: | :--- |
| `app.auto-approve-price-threshold` | `50000000` (VND) | `BR-07` — Ngưỡng tự động duyệt phiên đấu giá |
| `app.payment-deadline-hours` | `48` (giờ) | `BR-14` — Thời hạn thanh toán cho Winner / Standby |
| `app.anti-snipe-window-minutes` | `5` (phút) | `BR-12` — Cửa sổ kích hoạt gia hạn cuối phiên |
| `app.platform-fee-rate` | `0.05` (`5%`) | `BR-18`, `BR-21` — Tỷ lệ phí nền tảng |
| `app.deduct-score` | `20` (điểm) | `BR-04`, `BR-14` — Điểm uy tín bị trừ khi bỏ cọc |
| `app.days-to-expire` | `7` (ngày) | `BR-20` — Thời hạn tối đa được mở khiếu nại |
| `app.scheduler.sweep-interval-ms` | `15000` (ms) | `BR-14` — Chu kỳ DB Sweeper quét phiên/đơn quá hạn |

---

## 5. Yêu cầu Phi Chức năng (Non-Functional Requirements)

| Mã NFR | Nhóm | Yêu cầu chuẩn hóa (To-Be) |
| :--- | :--- | :--- |
| **NFR-01** | **Hiệu năng (Performance)** | Thời gian phản hồi P95 cho các API đọc danh sách/chi tiết `<= 300ms`; API đặt giá (`placeBid`) P95 `<= 500ms`; độ trễ phát sự kiện WebSocket `NEW_BID` tới người xem trong phòng `<= 1 giây`. |
| **NFR-02** | **Tối ưu truy vấn (No N+1)** | Các API danh sách (`GET /auctions`, `GET /admin/orders`, `GET /admin/users`) phải dùng batch query / projection thay vì vòng lặp N+1 và hỗ trợ cache Redis cho dữ liệu ít thay đổi (Category, chi tiết sản phẩm). |
| **NFR-03** | **Đồng thời & An toàn dữ liệu** | Đảm bảo không xảy ra race condition giữa 2 lượt đặt giá đồng thời, giữa đặt giá và đóng phiên, giữa 2 callback cổng thanh toán song song, hoặc giữa thanh toán và hết hạn 48h thông qua `PESSIMISTIC_WRITE` + `Unique Index`. |
| **NFR-04** | **Độ tin cậy lập lịch** | Phiên đấu giá và hạn thanh toán phải được đóng/xử lý đúng hạn với độ trễ tối đa `<= 15 giây` ngay cả khi Redis gặp sự cố (nhờ DB Sweeper dự phòng). |
| **NFR-05** | **Bảo mật Xác thực & Truyền tải** | Toàn bộ lưu lượng Production chạy qua HTTPS/TLS 1.2+; mật khẩu & PIN băm BCrypt; JWT có thời hạn ngắn (`3600s`) + Refresh Token thu hồi được; WebSocket xác thực JWT ở kênh riêng tư; CORS giới hạn theo whitelist domain. |
| **NFR-06** | **Bảo vệ API (Rate Limiting)** | Áp dụng giới hạn tần suất theo IP/User trên `/auth/login`, `/auth/register`, `/auctions/{id}/bid`, `/wallets/withdraw`, `/ekyc/verify` nhằm chống brute-force và spam bot. |
| **NFR-07** | **Quyền riêng tư dữ liệu (Privacy)** | Ảnh CCCD eKYC lưu ở chế độ `private` trên Cloudinary (chỉ truy cập qua signed URL ngắn hạn cho chính chủ/Admin); số tài khoản ngân hàng và CCCD phải được che giấu (masking) trên UI và lịch sử giao dịch. |
| **NFR-08** | **Quản trị Schema CSDL** | Môi trường Staging/Production bắt buộc bật Flyway (`validate-on-migrate: true`) và `ddl-auto: validate`; cấm tự động sửa schema ngầm bằng `ddl-auto: update` trên Production. |
| **NFR-09** | **Khả năng quan sát (Observability)** | Gắn `X-Correlation-Id` vào mọi log và `ProblemDetail`; phơi bày health probes (`/actuator/health/liveness`, `/readiness`) và metrics Prometheus (`/actuator/prometheus`: bid latency, error rate, sweep lag); tắt Swagger UI trên môi trường Production. |
| **NFR-10** | **Tính nhất quán giao diện (UX & Session)** | Khi người dùng tải lại trang (F5) trên route được bảo vệ (đặc biệt `/admin/*`), ứng dụng phải hiển thị trạng thái chờ khôi phục phiên (`/users/my-info`) trước khi điều hướng, không đá nhầm về trang chủ khi token vẫn hợp lệ. |
| **NFR-11** | **Đa ngôn ngữ (i18n)** | Toàn bộ thông điệp lỗi từ Backend hỗ trợ tối thiểu 2 ngôn ngữ `vi` (mặc định) và `en` thông qua header `Accept-Language`. |
| **NFR-12** | **Kiểm thử & Kiểm soát kiến trúc** | Duy trì bộ test tự động kiểm soát ranh giới Clean Architecture (`ArchitectureBoundaryTest`) cùng unit/integration tests cho các luồng tiền tệ (đặt giá, anti-snipe, đóng phiên, callback idempotent, escrow, dispute) trong pipeline CI trước khi merge. |

---

## 6. Quy chuẩn Hiển thị Số liệu, Tiền tệ, Ngày tháng & Hợp đồng API

### 6.1. Quy chuẩn Tiền tệ & Số liệu

| Hạng mục | Quy chuẩn lưu trữ (DB / API) | Quy chuẩn hiển thị (UI) |
| :--- | :--- | :--- |
| **Đơn vị tiền tệ** | `VND` — `DECIMAL(18, 2)` (`BigDecimal` trong Java, tuyệt đối không dùng `float`/`double`). | Dấu chấm phân cách hàng nghìn, không hiển thị phần thập phân `.00` nếu là số nguyên: `50.000.000 ₫` hoặc `50.000.000 VND`. |
| **Làm tròn phí / phần trăm** | `RoundingMode.HALF_UP`, tối đa 2 chữ số thập phân (`scale = 2`). | Tỷ lệ phần trăm hiển thị tối đa 2 chữ số thập phân: `5%`, `12,5%`. |
| **Số lượng / Điểm uy tín** | Số nguyên (`INTEGER` / `BIGINT`). | Phân cách hàng nghìn bằng dấu chấm: `1.250 lượt đấu giá`, `100 điểm`. |
| **Đánh giá (Rating)** | Số nguyên từ `1` đến `5`. | Hiển thị số sao (`★`) kèm chữ số: `4,8 / 5` (trung bình) hoặc `5 ★`. |

### 6.2. Quy chuẩn Ngày tháng & Múi giờ

| Hạng mục | Quy chuẩn lưu trữ & API | Quy chuẩn hiển thị (UI) |
| :--- | :--- | :--- |
| **Múi giờ chuẩn hệ thống** | `Asia/Ho_Chi_Minh` (`UTC+07:00`). | Luôn hiển thị theo giờ Việt Nam (`GMT+7`). |
| **Timestamp (Ngày & Giờ)** | Chuẩn ISO-8601: `yyyy-MM-dd'T'HH:mm:ss` (ví dụ `2026-12-13T14:30:00`). | `dd/MM/yyyy HH:mm:ss` (ví dụ `13/12/2026 14:30:00`) hoặc dạng tương đối (`5 phút trước`) kèm tooltip thời gian đầy đủ. |
| **Date (Ngày sinh / Ngày lọc)** | Chuẩn ISO-8601: `yyyy-MM-dd` (ví dụ `1998-05-20`). | `dd/MM/yyyy` (ví dụ `20/05/1998`). |
| **Đếm ngược phiên đấu giá** | Tính theo chênh lệch `endTime - serverNow`. | `Xd hh:mm:ss` (nếu `>= 24h`) hoặc `hh:mm:ss` (nếu `< 24h`); đổi màu cảnh báo khi vào cửa sổ Anti-Snipe (`<= 5 phút`). |

### 6.3. Quy chuẩn Che giấu Dữ liệu Nhạy cảm (Masking)

| Dữ liệu | Quy chuẩn hiển thị & lưu log |
| :--- | :--- |
| **Số tài khoản ngân hàng** | Chỉ hiển thị 4 ký tự cuối, các ký tự đầu thay bằng `*` (ví dụ `********1234`). |
| **Số CCCD / CMND** | Trên giao diện danh sách chỉ hiển thị 4 số cuối (`********9012`); chỉ chính chủ và `ADMIN` được xem đầy đủ khi đối soát. |
| **Mật khẩu, Mã PIN ví, JWT** | Tuyệt đối không trả ra API response và không ghi vào bất kỳ file log hay Audit Log nào. |

### 6.4. Quy chuẩn Hợp đồng Phân trang & Phản hồi Lỗi

- **Phân trang 1-based (`PaginatedResult<T>`):** Query params chuẩn `?page=1&limit=12&sortBy=createdAt&ascending=false`.
```json
{
  "items": [],
  "meta": {
    "page": 1,
    "limit": 12,
    "total": 48,
    "totalPages": 4,
    "hasNextPage": true,
    "hasPreviousPage": false
  }
}
```

- **Phản hồi lỗi chuẩn RFC 9457 (`ProblemDetail`):**
```json
{
  "type": "https://api.auctionplatform.com/problems/already-leading",
  "title": "Bad Request",
  "status": 400,
  "detail": "Bạn đang dẫn đầu phiên đấu giá này",
  "code": "ALREADY_LEADING",
  "correlation_id": "c1f7a048-bbf7-4226-9f4a-9775cf02472b"
}
```
