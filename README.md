# AIPIA Backend 과제
회원 · 주문 · 결제 도메인에 대한 간단한 주문 시스템입니다.  
Spring Boot + Spring Data JPA 기반으로 구현했고, H2 In-Memory DB로 구동됩니다.

## 📘 API 목록

| 구분 | 메서드 | 경로 (Endpoint) | API 용도 |
|------|--------|------------------------------|----------------------------|
| **Member** | POST | `/api/members` | 회원가입 |
|  | POST | `/api/members/login` | 로그인 |
|  | GET  | `/api/members/{id}` | 회원 정보 조회 |
| **Order** | POST | `/api/orders` | 주문 생성 |
|  | GET  | `/api/orders?memberId={memberId}` | 회원의 주문 목록 조회 |
|  | GET  | `/api/orders/{orderId}?memberId={memberId}` | 주문 상세 조회 |
| **Payment** | POST | `/api/payments` | 결제 요청 |
|  | GET  | `/api/payments/{paymentId}?memberId={memberId}` | 결제 단건 조회 |
|  | GET  | `/api/payments/orders/{orderId}?memberId={memberId}` | 주문 결제 전체 내역 조회 |

## cURL 테스트 
1. 회원가입
```
curl -X POST http://localhost:8080/api/members \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "name": "홍길동",
    "password": "password123"
  }'
```
2. 로그인
```
curl -X POST http://localhost:8080/api/members/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@example.com",
    "password": "password123"
  }'
````

3. 회원 정보 조회
```
curl -X GET "http://localhost:8080/api/members/1"
````

4. 주문 생성
```
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "memberId": 1,
    "items": [
      { "itemName": "상품A", "unitPrice": 1000, "quantity": 2 },
      { "itemName": "상품B", "unitPrice": 500, "quantity": 1 }
    ]
  }'
````

5. 주문 단건 조회
```
curl -X GET "http://localhost:8080/api/orders/1?memberId=1"
````

6. 회원의 주문 목록 조회
```
curl -X GET "http://localhost:8080/api/orders?memberId=1"
````

7. 결제 요청
```
curl -X POST http://localhost:8080/api/payments \
  -H "Content-Type: application/json" \
  -d '{
    "memberId": 1,
    "orderId": 1,
    "amount": 2500,
    "method": "CARD",
    "paymentKey": "PAY-KEY-001"
  }'
````

8. 결제 단건 조회
```
curl -X GET "http://localhost:8080/api/payments/1?memberId=1"
````

9. 주문에 대한 결제 전체 조회
```
curl -X GET "http://localhost:8080/api/payments/orders/1?memberId=1"
````



## 🧩 Enum 정의

| Enum | 값 | 설명 |
|------|------|------|
| **OrderStatus** | `CREATED`, `PAID`, `CANCELED` | 주문 상태 <br> - `CREATED`: 주문 생성 <br> - `PAID`: 결제 완료 <br> - `CANCELED`: 주문 취소 |
| **PaymentMethod** | `CARD`, `TRANSFER` | 결제 수단 |
| **PaymentStatus** | `REQUESTED`, `SUCCEEDED`, `FAILED`, `CANCELED` | 결제 상태 <br> - `REQUESTED`: 결제 요청됨 <br> - `SUCCEEDED`: 결제 승인 완료 <br> - `FAILED`: 결제 실패 <br> - `CANCELED`: 결제 취소 |

## 🧩 ERD Diagram
> 전체 ERD는 `/docs/aipia-erd.png` 에 포함되어 있습니다.  
> (ERD 설계는 [dbdiagram.io](https://dbdiagram.io) 기반으로 작성되었습니다.) <br>
> [dbdiagram.io에서 ERD 보기](https://dbdocs.io/eunjisong99/aipia)


![ERD Diagram](./docs/aipia-erd.png)
 
## 🔗 연관관계 정의

| 엔티티 | 연관 대상 | 관계 | 설명 |
|--------|-----------|--------|--------|
| **Member** | Orders | 1:N | 한 회원은 여러 주문을 생성할 수 있음 |
| **Order** | Member | N:1 | 주문은 반드시 한 명의 회원에 속함 |
| **Order** | OrderItems | 1:N | 주문에는 여러 개의 상품 항목이 포함됨 |
| **Order** | Payments | 1:N | 한 주문에 대해 여러 결제 시도가 가능함 |
| **Order** | OrderStatusLogs | 1:N | 주문 상태 변경 이력 저장 (append-only) |
| **OrderItem** | Order | N:1 | 주문 항목은 하나의 주문에 속함 |
| **Payment** | Order | N:1 | 결제 정보는 특정 주문에 연결됨 |
| **Payment** | PaymentStatusLogs | 1:N | 결제 상태 변경 이력 저장 (append-only) |
| **PaymentStatusLog** | Payment | N:1 | 상태 로그는 반드시 하나의 결제에 속함 |


