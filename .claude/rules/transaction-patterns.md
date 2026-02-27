---
paths:
  - "**/service/**"
  - "**/facade/**"
---

# 트랜잭션 패턴

## 기본 원칙

- `@Transactional`은 **Service 메서드 레벨**에서 선언
- Controller, Facade에서 `@Transactional` 사용 금지 (예외: Facade에서 여러 Service 조합 시)
- Repository에서 `@Transactional` 불필요 (Spring Data JPA가 자동 처리)

## readOnly 분리

```kotlin
@Service
@Transactional(readOnly = true)  // 클래스 레벨: 기본 읽기 전용
class UserService(
    private val userRepository: UserRepository,
) {
    // 조회: 클래스 레벨 readOnly 상속
    fun getUser(id: Long): User {
        return userRepository.findById(id)
            .orElseThrow { UserNotFoundException(id) }
    }

    // 쓰기: 메서드 레벨에서 readOnly 오버라이드
    @Transactional
    fun create(request: CreateUserRequest): User {
        return userRepository.save(User(name = request.name, email = request.email))
    }

    @Transactional
    fun delete(id: Long) {
        val user = getUser(id)
        user.delete()  // soft delete
    }
}
```

## Facade 트랜잭션

여러 Service를 조합할 때, 원자성이 필요하면 Facade에서 트랜잭션 선언:

```kotlin
@Component
class OrderFacade(
    private val orderService: OrderService,
    private val paymentService: PaymentService,
    private val stockService: StockService,
) {
    @Transactional  // 3개 Service가 하나의 트랜잭션으로 묶임
    fun placeOrder(request: PlaceOrderRequest): OrderResponse {
        stockService.decrease(request.productId, request.quantity)
        val payment = paymentService.process(request.paymentInfo)
        val order = orderService.create(request, payment)
        return OrderResponse.from(order)
    }
}
```

## 금지 사항

### 1. 트랜잭션 내 외부 API 호출 금지

```kotlin
// BAD
@Transactional
fun createOrder(request: OrderRequest): Order {
    val order = orderRepository.save(Order(...))
    externalPaymentApi.charge(order.amount)  // 외부 API — 트랜잭션 길어짐
    return order
}

// GOOD
fun createOrder(request: OrderRequest): Order {
    val order = orderService.create(request)         // 트랜잭션 내
    externalPaymentApi.charge(order.amount)           // 트랜잭션 밖
    return order
}
```

### 2. 불필요한 트랜잭션 전파 주의

```kotlin
// BAD: REQUIRES_NEW 남용
@Transactional(propagation = Propagation.REQUIRES_NEW)
fun updateUser(id: Long) { ... }

// GOOD: 기본 REQUIRED로 충분한 경우가 대부분
@Transactional
fun updateUser(id: Long) { ... }
```

### 3. 트랜잭션 범위 최소화

- 긴 연산(파일 처리, 외부 호출)은 트랜잭션 밖에서 수행
- DB 작업만 트랜잭션 안에 포함
