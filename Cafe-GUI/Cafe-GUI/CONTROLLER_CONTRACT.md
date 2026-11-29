# GUI → Controller Contract

This document lists the **existing JavaFX GUI's exact Java API needs**. It is a handoff specification, not an implementation of the Controller or database.

## Integration point

```java
package com.cafe.gui.service;

public interface AppService { /* complete signatures in src/main/java/com/cafe/gui/service/AppService.java */ }
```

The JavaFX views depend on `AppService`, **not on `MockAppService`**. A Controller teammate should implement this interface or create an adapter that implements it and delegates to the backend. The entry point currently constructs `new MockAppService()` in `com.cafe.gui.MainApp`; replace just that instantiation when the real implementation is ready.

### Exact required methods

All listed methods are **public**. `List<T>` means `java.util.List<T>`. These signatures are taken from `AppService.java`; do not rename them without updating the GUI.

| Area | Method signature | Purpose / expected behavior |
| --- | --- | --- |
| Account | `User login(String username, String password)` | Returns an authenticated `User` or `null` for invalid/inactive credentials. |
| Categories | `List<Category> getCategories()` | Returns categories for product forms and filters. |
| Categories | `void addCategory(String name)` | Creates category. |
| Categories | `void renameCategory(int categoryId, String newName)` | Updates category name. |
| Categories | `boolean deleteCategory(int categoryId)` | Returns `false` when category cannot be removed, e.g. products reference it. |
| Products | `List<Product> getProducts()` | Returns products, including active/availability metadata and image path. |
| Products | `void addProduct(String name, int categoryId, long price, boolean available)` | Creates product. |
| Products | `void updateProduct(int productId, String name, int categoryId, long price, boolean available)` | Updates selected product. |
| Products | `void deleteProduct(int productId)` | Mock implementation hides the product for invoice history. |
| Customers | `List<Customer> getCustomers()` | Returns customers. |
| Customers | `Customer findCustomer(String phone)` | Returns customer matching phone or `null`. |
| Customers | `boolean addCustomer(String name, String phone)` | Returns success, `false` for invalid/duplicate data. |
| Customers | `boolean updateCustomer(int id, String name, String phone, int points)` | Updates customer details and points. |
| Customers | `boolean deleteCustomer(int id)` | Returns `false` if deletion is not allowed. |
| Toppings | `List<Topping> getToppings()` | Returns toppings and active status. |
| Toppings | `void addTopping(String name, long price)` | Creates topping. |
| Toppings | `void updateTopping(int id, String name, long price, boolean active)` | Updates topping fields. |
| Toppings | `boolean deleteTopping(int id)` | Returns `false` if topping is in historical orders. |
| Orders | `List<Order> getOrders()` | Returns order history. Mock returns newest first. |
| Orders | `void createOrder(int tableId, int userId, List<OrderLine> lines)` | **Legacy compatibility** overload; current POS does not use tables. |
| Orders | `void createOrder(int userId, List<OrderLine> lines, String paymentMethod, String customerPhone, int pointsUsed)` | Creates POS order; current GUI uses this overload. Generates ID and initial `PREPARING` status in mock. |
| Orders | `List<OrderLine> getOrderLines(int orderId)` | Returns item details for a specific order. |
| Orders | `void updateOrderStatus(int orderId, String status)` | Updates `PREPARING` order to `COMPLETED` or `CANCELLED`. |
| Employees | `List<Employee> getEmployees()` | Returns employee accounts and salary. |
| Employees | `boolean addEmployee(String username, String password, String fullName, String role, String phone)` | Adds employee; `false` when username is taken. |
| Employees | `void updateEmployee(int employeeId, String fullName, String role, String phone)` | Compatibility overload without salary change. |
| Employees | `void updateEmployee(int employeeId, String fullName, String role, String phone, long salary)` | Updates employee including salary. |
| Employees | `void setEmployeeStatus(int employeeId, String status)` | Sets employee status, e.g. `Active` or `Inactive`. |
| Employees | `void deleteEmployee(int employeeId)` | Deletes employee in mock. |

### Data types exchanged with the GUI

Types belong to package `com.cafe.gui.model`. The exact Java declarations are under `src/main/java/com/cafe/gui/model/`; they are included in the ZIP for the Controller teammate to reference.

| Type | Fields / constructor data | Notes |
| --- | --- | --- |
| `User` (record) | `int id, String username, String fullName, String role` | `isManager()` uses role `ADMIN`. |
| `Employee` (record) | `int id, String username, String fullName, String role, String phone, String status, long salary` | Has a convenience constructor without salary. |
| `Category` (record) | `int id, String name` | `toString()` returns name for combo boxes. |
| `Product` (record) | `int id, String name, int categoryId, long price, boolean available, String imagePath, String description` | `imagePath` uses classpath format `/images/filename.jpg`. Constructors with fewer arguments also exist. |
| `Customer` (record) | `int id, String phone, String fullName, int points` | Phone is a `String` so leading zeros are preserved. |
| `Topping` (record) | `int id, String name, long price, boolean active` | Used for beverage customization. |
| `Order` (record) | `int id, int tableId, String tableName, String employeeName, LocalDateTime time, long total, String status, Integer customerId, int pointsUsed, String paymentMethod` | `tableId`/`tableName` are retained for compatibility; modern POS uses Counter / no tables. `customerId` may be null. |
| `OrderLine` (class) | `Product product, int quantity, String size, int sugarLevel, int iceLevel, List<OrderDetailTopping> toppings` | `getUnitPrice()`, `getSubtotal()`, `getProduct()`, `getQuantity()`, `getSize()`, `getSugarLevel()`, `getIceLevel()`, `getToppings()` and `getPriceAtPurchase()` are used by the GUI. |
| `OrderDetailTopping` (record) | `int toppingId, String name, long price` | Keeps topping price captured at purchase. |
| `OrderDetail` (record) | `int productId, String productName, String size, int sugarLevel, int iceLevel, int quantity, long priceAtPurchase, List<OrderDetailTopping> toppings` | `OrderLine.toDetail()` generates this snapshot. |

All monetary amounts are `long` in **VND**. Loyalty point counts and sugar/ice percentages are `int`. Dates on orders use `java.time.LocalDateTime`.

### Values and business rules used by the current UI

| Data | Values currently expected | Important details |
| --- | --- | --- |
| Role | `ADMIN`, `STAFF` | The GUI checks `User.isManager()` for manager-only screens. |
| Employee status | `Active`, `Inactive` | Mock login rejects inactive employees. |
| Order status | `PREPARING`, `COMPLETED`, `CANCELLED` | The Orders view uses exact uppercase strings, not `PENDING`. |
| Payment method | `CASH`, `QR` | Demonstration only. |
| Drink size | `S`, `M`, `L` | Mock price is 70%, 100%, 130% of base product price before toppings. |
| Sugar, ice | `0`, `30`, `50`, `70`, `100` | Selected by the GUI using combo boxes. |
| Loyalty | `pointsUsed` is a nonnegative `int` | Demo: 1 point = 1 VND redeemed. Award 1 point per 1,000 VND on completion. These rules should be agreed with Controller before real integration. |

### Behavioral contract

- The GUI invokes `AppService` on the **JavaFX application thread**. A database-backed implementation should avoid long blocking calls on that thread; asynchronous loading is a future integration concern.
- A newly created order should appear in `getOrders()`, with its lines in `getOrderLines(orderId)`. The order ID is generated by the service/backend; the GUI does not assign it.
- The POS creates an order after the user confirms the invoice preview; it should not create duplicate orders during a single checkout.
- The GUI currently expects some validation failures as `IllegalArgumentException` or `IllegalStateException`, which it displays to the user. It also catches arithmetic overflow when computing totals.
- Do not expose plaintext passwords from Controller methods. Password handling in `MockAppService` is demonstration-only.
- For a production backend, validate permissions again in the Controller/service layer; hiding Admin screens alone does not secure the underlying operations.

### Example integration

```java
package com.cafe.gui.service;

// Example only: the Controller teammate supplies the implementation.
// Do not add this class until a real backend is available.
public class YourControllerAdapter implements AppService {
    // Implement all methods in AppService and delegate to Controller services/DAO.
}
```

Once available, `MainApp.java` should import and instantiate `YourControllerAdapter` instead of `MockAppService`. No FXML is required; the view event handlers already use the `AppService` interface.

## Existing JavaFX screens and event handlers

| GUI class (`com.cafe.gui.views`) | Responsibility |
| --- | --- |
| `LoginView` | Login button / Enter key, calls `login` and navigates via callback. |
| `MainShell` | Role-based Admin/POS navigation and logout. |
| `OrderView` | Product selection, customization, cart actions, customer lookup, invoice confirmation, `createOrder`. |
| `OrdersView` | Order list, details, filter and status update. |
| `ProductsView` | Product list and management. |
| `CategoriesView` | Category management. |
| `ToppingsView` | Topping management. |
| `CustomersView` | Customer management and points. |
| `EmployeesView` | Employee management and salary. |
| `DashboardView` | Completed-order revenue and top-selling beverages. |

**No** `.fxml` resources or dedicated `*FXController.java` files exist in this application, because event handlers are programmed inside these JavaFX view classes. The 'Controller teammate' referred to in this document is the *business/controller tier*, not an FXML controller class.
