# Class member reference

Generated from the Java source declarations. All 55 named production types are included. Anonymous Swing table models and the SMTP authenticator are implementation details of their enclosing classes.

The diagrams show declared fields and key public/protected operations. Routine getters and overloaded signatures are expanded here. Private helper methods are included in this reference.

## com.fooddelivery.domain.BicycleDriver

```text
class BicycleDriver extends Driver
+BicycleDriver(id: String, name: String, x: double, y: double, speedKmh: double, maxDeliveryDistanceKm: double, maxOrderItems: int)
```

## com.fooddelivery.domain.CarDriver

```text
class CarDriver extends Driver
+CarDriver(id: String, name: String, x: double, y: double, speedKmh: double, maxDeliveryDistanceKm: double, maxOrderItems: int)
```

## com.fooddelivery.domain.Driver

```text
class Driver
-id: String
-name: String
-x: double
-y: double
-speedKmh: double
-type: DriverType
-maxDeliveryDistanceKm: double
-maxOrderItems: int
-status: DriverStatus
+Driver(id: String, name: String, x: double, y: double, speedKmh: double)
#Driver(id: String, name: String, x: double, y: double, speedKmh: double, type: DriverType, maxDeliveryDistanceKm: double, maxOrderItems: int)
+getId(): String
+getName(): String
+getX(): double
+getY(): double
+getSpeedKmh(): double
+getType(): DriverType
+getMaxDeliveryDistanceKm(): double
+getMaxOrderItems(): int
+getStatus(): DriverStatus
+isAvailable(): boolean
+canDeliver(deliveryDistanceKm: double, totalItemQuantity: int): boolean
+markBusy(): void
+markAvailable(): void
```

## com.fooddelivery.domain.DriverStatus

```text
enum DriverStatus
AVAILABLE
BUSY
```

## com.fooddelivery.domain.DriverType

```text
enum DriverType
BICYCLE
MOTORCYCLE
CAR
ELECTRIC_VEHICLE
```

## com.fooddelivery.domain.ElectricVehicleDriver

```text
class ElectricVehicleDriver extends Driver
-remainingRangeKm: double
+ElectricVehicleDriver(id: String, name: String, x: double, y: double, speedKmh: double, maxDeliveryDistanceKm: double, maxOrderItems: int, remainingRangeKm: double)
+getRemainingRangeKm(): double
+canDeliver(deliveryDistanceKm: double, totalItemQuantity: int): boolean
```

## com.fooddelivery.domain.ExpressOrder

```text
class ExpressOrder extends Order
-expressFee: BigDecimal
+ExpressOrder(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, expressFee: BigDecimal)
+ExpressOrder(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, distanceKm: double, deliveryFeeStrategy: DeliveryFeeStrategy, expressFee: BigDecimal)
+ExpressOrder(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, distanceKm: double, deliveryFeeStrategy: DeliveryFeeStrategy, expressFee: BigDecimal, basePricingStrategy: PricingStrategy)
-static combinePricing(basePricingStrategy: PricingStrategy, expressFee: BigDecimal): PricingStrategy
-static validateExpressFee(fee: BigDecimal): BigDecimal
+getExpressFee(): BigDecimal
+getOrderType(): OrderType
```

## com.fooddelivery.domain.MenuItem

```text
class MenuItem
-id: String
-name: String
-price: double
-available: boolean
+MenuItem(id: String, name: String, price: double, available: boolean)
+getId(): String
+getName(): String
+getPrice(): double
+isAvailable(): boolean
```

## com.fooddelivery.domain.MotorcycleDriver

```text
class MotorcycleDriver extends Driver
+MotorcycleDriver(id: String, name: String, x: double, y: double, speedKmh: double, maxDeliveryDistanceKm: double, maxOrderItems: int)
```

## com.fooddelivery.domain.Order

```text
class Order
-id: String
-customer: User
-restaurant: Restaurant
-items: List<OrderItem>
-deliveryZone: String
-deliveryAddress: String
-deliveryDistanceKm: double
-totalItemQuantity: int
-subtotal: BigDecimal
-deliveryFee: BigDecimal
-total: BigDecimal
-status: OrderStatus
-assignedDriver: Driver
-payment: Payment
+Order(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryAddress: String)
+Order(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String)
+Order(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, distanceKm: double, deliveryFeeStrategy: DeliveryFeeStrategy, pricingStrategy: PricingStrategy)
+getOrderType(): OrderType
+getId(): String
+getCustomer(): User
+getRestaurant(): Restaurant
+getItems(): List<OrderItem>
+getDeliveryZone(): String
+getDeliveryAddress(): String
+getDeliveryDistanceKm(): double
+getTotalItemQuantity(): int
+getSubtotal(): BigDecimal
+getDeliveryFee(): BigDecimal
+getTotal(): BigDecimal
+getStatus(): OrderStatus
+getAssignedDriver(): Driver
+getPayment(): Payment
+getPaymentStatus(): PaymentStatus
+recordPayment(newPayment: Payment): void
+assignDriver(driver: Driver): void
+setStatus(nextStatus: OrderStatus): void
```

## com.fooddelivery.domain.OrderItem

```text
class OrderItem
-menuItem: MenuItem
-quantity: int
-unitPrice: BigDecimal
+OrderItem(menuItem: MenuItem, quantity: int)
+getMenuItem(): MenuItem
+getQuantity(): int
+getUnitPrice(): BigDecimal
+getSubtotal(): BigDecimal
```

## com.fooddelivery.domain.OrderStatus

```text
enum OrderStatus
PENDING
CONFIRMED
PREPARING
READY
OUT_FOR_DELIVERY
DELIVERED
CANCELLED
```

## com.fooddelivery.domain.OrderType

```text
enum OrderType
STANDARD
EXPRESS
SCHEDULED
```

## com.fooddelivery.domain.Payment

```text
class Payment
-id: String
-orderId: String
-amountDue: BigDecimal
-amountReceived: BigDecimal
-change: BigDecimal
+Payment(id: String, orderId: String, amountDue: BigDecimal, amountReceived: BigDecimal)
-static validateMoney(amount: BigDecimal, fieldName: String): BigDecimal
+getId(): String
+getOrderId(): String
+getAmountDue(): BigDecimal
+getAmountReceived(): BigDecimal
+getChange(): BigDecimal
+getStatus(): PaymentStatus
```

## com.fooddelivery.domain.PaymentStatus

```text
enum PaymentStatus
UNPAID
PAID
```

## com.fooddelivery.domain.Restaurant

```text
class Restaurant
-id: String
-name: String
-open: boolean
-x: double
-y: double
-menu: List<MenuItem>
-minOrderAmount: double
-allowedZones: List<String>
+Restaurant(id: String, name: String, open: boolean)
+Restaurant(id: String, name: String, open: boolean, x: double, y: double)
+addMenuItem(item: MenuItem): void
+getId(): String
+getName(): String
+isOpen(): boolean
+getX(): double
+getY(): double
+getMenu(): List<MenuItem>
+getMinOrderAmount(): double
+getAllowedZones(): List<String>
+isZoneAllowed(zone: String): boolean
```

## com.fooddelivery.domain.ScheduledOrder

```text
class ScheduledOrder extends Order
-scheduledDeliveryTime: LocalDateTime
+ScheduledOrder(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, scheduledDeliveryTime: LocalDateTime)
+ScheduledOrder(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, distanceKm: double, deliveryFeeStrategy: DeliveryFeeStrategy, pricingStrategy: PricingStrategy, scheduledDeliveryTime: LocalDateTime, clock: Clock)
+getScheduledDeliveryTime(): LocalDateTime
+getOrderType(): OrderType
```

## com.fooddelivery.domain.StandardOrder

```text
class StandardOrder extends Order
+StandardOrder(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String)
+StandardOrder(id: String, customer: User, restaurant: Restaurant, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, distanceKm: double, deliveryFeeStrategy: DeliveryFeeStrategy, pricingStrategy: PricingStrategy)
+getOrderType(): OrderType
```

## com.fooddelivery.domain.User

```text
class User
-static ITERATIONS: int
-static KEY_LENGTH: int
-static RANDOM: SecureRandom
-username: String
-passwordSalt: byte[]
-passwordHash: byte[]
-role: UserRole
+User(username: String, password: String, role: UserRole)
-User(username: String, role: UserRole, salt: byte[], hash: byte[])
+static fromStoredCredentials(username: String, role: UserRole, saltBase64: String, hashBase64: String): User
-static validateAccount(username: String, role: UserRole): void
-static hashPassword(password: String, salt: byte[]): byte[]
+getUsername(): String
+getRole(): UserRole
+getPasswordSaltBase64(): String
+getPasswordHashBase64(): String
+matchesPassword(candidate: String): boolean
```

## com.fooddelivery.domain.UserRole

```text
enum UserRole
CUSTOMER
MANAGER
```

## com.fooddelivery.observer.ConsoleOrderObserver

```text
class ConsoleOrderObserver implements OrderObserver
+onOrderStatusChanged(order: Order, newStatus: OrderStatus): void
+onDriverAssigned(order: Order, driver: Driver): void
-notifyCustomer(order: Order, message: String): void
-notifyRestaurant(order: Order, message: String): void
-notifyDriver(driver: Driver, message: String): void
```

## com.fooddelivery.observer.EmailOrderObserver

```text
class EmailOrderObserver implements OrderObserver
-emailService: EmailService
-customerEmails: Map<String, String>
-executor: Executor
+EmailOrderObserver(emailService: EmailService, customerEmails: Map<String, String>)
+EmailOrderObserver(emailService: EmailService, customerEmails: Map<String, String>, executor: Executor)
+onOrderStatusChanged(order: Order, newStatus: OrderStatus): void
+onDriverAssigned(order: Order, driver: Driver): void
-orderDetails(order: Order): String
-sendNotification(order: Order, subject: String, body: String): void
```

## com.fooddelivery.observer.NotificationManager

```text
class NotificationManager
-observers: List<OrderObserver>
+addObserver(observer: OrderObserver): void
+removeObserver(observer: OrderObserver): void
+notifyStatusChanged(order: Order, newStatus: OrderStatus): void
+notifyDriverAssigned(order: Order, driver: Driver): void
```

## com.fooddelivery.observer.OrderObserver

```text
interface OrderObserver
+onOrderStatusChanged(order: Order, newStatus: OrderStatus): void
+onDriverAssigned(order: Order, driver: Driver): void
```

## com.fooddelivery.persistence.DriverRepository

```text
class DriverRepository
-drivers: Map<String, Driver>
-storage: TextFileStorage
+DriverRepository()
+DriverRepository(filePath: Path)
+add(driver: Driver): void
+findById(id: String): Optional<Driver>
+findAll(): List<Driver>
+findAvailable(): List<Driver>
+save(): void
-load(): void
-readDriver(data: Properties, prefix: String): Driver
-required(data: Properties, key: String): String
```

## com.fooddelivery.persistence.OrderRepository

```text
class OrderRepository
-orders: Map<String, Order>
-storage: TextFileStorage
-userRepository: UserRepository
-restaurantRepository: RestaurantRepository
-driverRepository: DriverRepository
+OrderRepository()
+OrderRepository(filePath: Path, userRepository: UserRepository, restaurantRepository: RestaurantRepository, driverRepository: DriverRepository)
+add(order: Order): void
+findById(id: String): Optional<Order>
+findAll(): List<Order>
+findByCustomerUsername(username: String): List<Order>
+save(): void
-writeOrder(data: Properties, prefix: String, order: Order): void
-load(): void
-readOrder(data: Properties, prefix: String): Order
-readItems(data: Properties, prefix: String, restaurant: Restaurant): List<OrderItem>
-readPayment(data: Properties, prefix: String, orderId: String): Payment
-restoreState(entry: RestoreEntry): void
-isTerminal(status: OrderStatus): boolean
-readCount(data: Properties, key: String): int
-readMoney(data: Properties, key: String): BigDecimal
-required(data: Properties, key: String): String
-requiredValue(data: Properties, key: String): String
```

## com.fooddelivery.persistence.OrderRepository.RestoreEntry

```text
record OrderRepository.RestoreEntry
-order: Order
-status: OrderStatus
-driverId: String
-payment: Payment
```

## com.fooddelivery.persistence.RestaurantRepository

```text
class RestaurantRepository
-restaurants: Map<String, Restaurant>
-storage: TextFileStorage
+RestaurantRepository()
+RestaurantRepository(filePath: Path)
+add(restaurant: Restaurant): void
+findAll(): List<Restaurant>
+findById(id: String): Optional<Restaurant>
+save(): void
-load(): void
-readRestaurant(data: Properties, prefix: String): Restaurant
-readCount(data: Properties, key: String): int
-readBoolean(data: Properties, key: String): boolean
-required(data: Properties, key: String): String
```

## com.fooddelivery.persistence.TextFileStorage

```text
class TextFileStorage
-filePath: Path
+TextFileStorage(filePath: Path)
+readLines(): List<String>
+writeLines(lines: List<String>): void
```

## com.fooddelivery.persistence.UserRepository

```text
class UserRepository
-users: Map<String, User>
-storage: TextFileStorage
+UserRepository()
+UserRepository(filePath: Path)
+add(user: User): void
+findByUsername(username: String): Optional<User>
+save(): void
-load(): void
-required(data: Properties, key: String): String
```

## com.fooddelivery.presentation.CustomerOrdersDialog

```text
class CustomerOrdersDialog extends JDialog
-static serialVersionUID: long
-static DATE_FORMAT: DateTimeFormatter
+CustomerOrdersDialog(owner: JFrame, customer: User, orderService: OrderService)
-refreshTable(model: DefaultTableModel, orders: List<Order>): void
```

## com.fooddelivery.presentation.HomeFrame

```text
class HomeFrame extends JFrame
-static serialVersionUID: long
+HomeFrame(user: User, restaurantService: RestaurantService, orderService: OrderService, onLogout: Runnable)
```

## com.fooddelivery.presentation.LoginFrame

```text
class LoginFrame extends JFrame
-static serialVersionUID: long
-authService: AuthService
-restaurantService: RestaurantService
-orderService: OrderService
-orderRepository: OrderRepository
-assignmentService: DriverAssignmentService
-usernameField: JTextField
-passwordField: JPasswordField
+LoginFrame(authService: AuthService, restaurantService: RestaurantService, orderService: OrderService, orderRepository: OrderRepository, assignmentService: DriverAssignmentService)
-login(): void
-addManagerMenu(homeFrame: HomeFrame): void
+static main(args: String[]): void
-static startApplication(): void
-static createNotificationManager(): NotificationManager
-static requiredEnvironment(name: String): String
-static addInitialUsers(repository: UserRepository): void
-static addInitialRestaurants(repository: RestaurantRepository): void
-static addInitialDrivers(repository: DriverRepository): void
```

## com.fooddelivery.presentation.ManagerOrdersDialog

```text
class ManagerOrdersDialog extends JDialog
-static serialVersionUID: long
-static DATE_FORMAT: DateTimeFormatter
-orderRepository: OrderRepository
-model: DefaultTableModel
+ManagerOrdersDialog(owner: JFrame, orderRepository: OrderRepository, assignmentService: DriverAssignmentService, orderService: OrderService)
+ManagerOrdersDialog(owner: JFrame, orderRepository: OrderRepository, assignmentService: DriverAssignmentService, orderService: OrderService, paymentService: PaymentService)
-getSelectedOrder(table: JTable): Order
-refreshTable(): void
-showError(message: String): void
```

## com.fooddelivery.presentation.OrderFrame

```text
class OrderFrame extends JDialog
-static serialVersionUID: long
-static EXPRESS_FEE: BigDecimal
-static DATE_FORMAT: DateTimeFormatter
-orderService: OrderService
-deliveryStrategy: DeliveryFeeStrategy
-discountStrategy: PricingStrategy
-cart: List<OrderItem>
-cartModel: DefaultListModel<String>
-zoneBox: JComboBox<String>
-typeBox: JComboBox<OrderType>
-scheduleField: JTextField
-subtotalLabel: JLabel
-discountLabel: JLabel
-deliveryFeeLabel: JLabel
-peakFeeLabel: JLabel
-expressFeeLabel: JLabel
-totalLabel: JLabel
+OrderFrame(owner: JFrame, customer: User, restaurant: Restaurant, restaurantService: RestaurantService, orderService: OrderService)
-updateControls(): void
-discountedSubtotal(subtotal: BigDecimal): BigDecimal
-refreshCart(): void
-showCreatedOrder(order: Order): void
-money(amount: BigDecimal): String
-showError(message: String): void
```

## com.fooddelivery.service.AuthService

```text
class AuthService
-userRepository: UserRepository
+AuthService(userRepository: UserRepository)
+login(username: String, password: String): User
```

## com.fooddelivery.service.CashPaymentService

```text
class CashPaymentService implements PaymentService
-orderRepository: OrderRepository
+CashPaymentService(orderRepository: OrderRepository)
+pay(orderId: String, amountReceived: BigDecimal): Payment
```

## com.fooddelivery.service.DriverAssignmentService

```text
class DriverAssignmentService
-driverRepository: DriverRepository
-orderRepository: OrderRepository
-notificationManager: NotificationManager
+DriverAssignmentService(driverRepository: DriverRepository, orderRepository: OrderRepository, notificationManager: NotificationManager)
+assignDriver(orderId: String, strategy: DriverSelectionStrategy): Driver
```

## com.fooddelivery.service.EmailService

```text
interface EmailService
+sendEmail(recipient: String, subject: String, body: String): void
```

## com.fooddelivery.service.OrderService

```text
class OrderService
-orderRepository: OrderRepository
-restaurantRepository: RestaurantRepository
-notificationManager: NotificationManager
-clock: Clock
-driverRepository: DriverRepository
+OrderService(orderRepository: OrderRepository, restaurantRepository: RestaurantRepository, notificationManager: NotificationManager)
+OrderService(orderRepository: OrderRepository, restaurantRepository: RestaurantRepository, notificationManager: NotificationManager, clock: Clock)
+OrderService(orderRepository: OrderRepository, restaurantRepository: RestaurantRepository, notificationManager: NotificationManager, clock: Clock, driverRepository: DriverRepository)
-automaticPricingStrategy(): PricingStrategy
+placeOrder(customer: User, restaurantId: String, items: List<OrderItem>, deliveryAddress: String): Order
+placeOrder(customer: User, restaurantId: String, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String): Order
+placeOrder(customer: User, restaurantId: String, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, distanceKm: double, deliveryFeeStrategy: DeliveryFeeStrategy, pricingStrategy: PricingStrategy): Order
+placeExpressOrder(customer: User, restaurantId: String, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, expressFee: BigDecimal): Order
+placeScheduledOrder(customer: User, restaurantId: String, items: List<OrderItem>, deliveryZone: String, deliveryAddress: String, scheduledDeliveryTime: LocalDateTime): Order
-requireRestaurant(restaurantId: String, deliveryZone: String, deliveryAddress: String): Restaurant
-validateAndSave(order: Order): Order
+placeOrderDirectly(order: Order): void
+placeOrderDirectly1(order: Order): Order
+calculateDistanceForZone(zone: String): double
+confirmOrder(order: Order): void
+startPreparing(order: Order): void
+cancelOrder(order: Order): void
+updateOrderStatus(order: Order, nextStatus: OrderStatus): void
+getCustomerOrders(customer: User): List<Order>
-requireSavedOrder(order: Order): void
```

## com.fooddelivery.service.PaymentService

```text
interface PaymentService
+pay(orderId: String, amountReceived: BigDecimal): Payment
```

## com.fooddelivery.service.RestaurantService

```text
class RestaurantService
-repository: RestaurantRepository
+RestaurantService(repository: RestaurantRepository)
+getOpenRestaurants(): List<Restaurant>
+getAvailableMenu(restaurantId: String): List<MenuItem>
```

## com.fooddelivery.service.SmtpEmailService

```text
class SmtpEmailService implements EmailService
-session: Session
-senderAddress: InternetAddress
+SmtpEmailService(host: String, port: int, username: String, appPassword: String)
+sendEmail(recipient: String, subject: String, body: String): void
-static validateAddress(value: String): InternetAddress
```

## com.fooddelivery.strategy.AutomaticPricingStrategy

```text
class AutomaticPricingStrategy implements PricingStrategy
-discountStrategy: PricingStrategy
-peakHoursStrategy: PricingStrategy
+AutomaticPricingStrategy()
+AutomaticPricingStrategy(timeProvider: TimeProvider)
+applyPricing(subtotal: BigDecimal, deliveryFee: BigDecimal): BigDecimal
```

## com.fooddelivery.strategy.DeliveryFeeStrategy

```text
interface DeliveryFeeStrategy
+calculateDeliveryFee(distanceKm: double): BigDecimal
```

## com.fooddelivery.strategy.DistanceBasedDeliveryFeeStrategy

```text
class DistanceBasedDeliveryFeeStrategy implements DeliveryFeeStrategy
+calculateDeliveryFee(distanceKm: double): BigDecimal
```

## com.fooddelivery.strategy.DriverSelectionStrategy

```text
interface DriverSelectionStrategy
+selectDriver(eligibleDrivers: List<Driver>, restaurantX: double, restaurantY: double): Driver
```

## com.fooddelivery.strategy.FastestDriverStrategy

```text
class FastestDriverStrategy implements DriverSelectionStrategy
+selectDriver(eligibleDrivers: List<Driver>, restaurantX: double, restaurantY: double): Driver
```

## com.fooddelivery.strategy.NearestDriverStrategy

```text
class NearestDriverStrategy implements DriverSelectionStrategy
+selectDriver(eligibleDrivers: List<Driver>, restaurantX: double, restaurantY: double): Driver
```

## com.fooddelivery.strategy.PeakHoursPricingStrategy

```text
class PeakHoursPricingStrategy implements PricingStrategy
-timeProvider: TimeProvider
-peakSurcharge: BigDecimal
+PeakHoursPricingStrategy(timeProvider: TimeProvider, peakSurcharge: BigDecimal)
+applyPricing(subtotal: BigDecimal, deliveryFee: BigDecimal): BigDecimal
```

## com.fooddelivery.strategy.PricingStrategy

```text
interface PricingStrategy
+applyPricing(subtotal: BigDecimal, deliveryFee: BigDecimal): BigDecimal
```

## com.fooddelivery.strategy.PricingStrategy.DiscountPricingStrategy

```text
class PricingStrategy.DiscountPricingStrategy implements PricingStrategy
-discountAmount: BigDecimal
-minSubtotalForDiscount: BigDecimal
+DiscountPricingStrategy(discountAmount: BigDecimal, minSubtotalForDiscount: BigDecimal)
+applyPricing(subtotal: BigDecimal, deliveryFee: BigDecimal): BigDecimal
```

## com.fooddelivery.strategy.PricingStrategy.FastDeliveryPricingStrategy

```text
class PricingStrategy.FastDeliveryPricingStrategy implements PricingStrategy
-expressFee: BigDecimal
+FastDeliveryPricingStrategy(expressFee: BigDecimal)
+applyPricing(subtotal: BigDecimal, deliveryFee: BigDecimal): BigDecimal
```

## com.fooddelivery.strategy.PricingStrategy.RegularPricingStrategy

```text
class PricingStrategy.RegularPricingStrategy implements PricingStrategy
+applyPricing(subtotal: BigDecimal, deliveryFee: BigDecimal): BigDecimal
```

## com.fooddelivery.strategy.TimeProvider

```text
interface TimeProvider
+getCurrentHour(): int
```
