# Beverage Management System — JavaFX GUI

This is the GUI handoff for the **Beverage Management System** OOP project. It contains the complete JavaFX source, styling, and image resources.

The UI is written **directly in JavaFX Java classes** (no FXML files or `@FXML` controllers are used). Event handlers are inside the classes under `com.cafe.gui.views`. Do not create empty FXML files just to match another project's directory example.

## Requirements

- JDK **17** or later (this project targets Java 17)
- Apache Maven, or **IntelliJ IDEA with its Maven integration**
- Internet access during the first Maven dependency download

## Run in IntelliJ IDEA (recommended)

1. Open the **`Cafe-GUI`** folder, the one containing `pom.xml`.
2. Let IntelliJ import or sync the Maven project. Choose JDK 17 or later as Project SDK.
3. In the **Maven** tool window, open **Plugins → javafx → javafx:run** and run it.
4. Do **not** use the default plain-Java `MainApp` run configuration if JavaFX reports missing runtime components.

If the Maven tool window is hidden, right-click `pom.xml` → **Add as Maven Project** (or **Sync Maven Project**).

## Run in a terminal

From the `Cafe-GUI` folder:

```bash
mvn clean javafx:run
```

If Windows PowerShell displays `mvn is not recognized`, use IntelliJ's built-in Maven tool window or install Maven and add it to `PATH`. The archive does **not** contain Maven Wrapper (`mvnw.cmd`).

**Java main class:** `com.cafe.gui.MainApp`

## Test accounts (mock only)

| Role | Username | Password |
| --- | --- | --- |
| ADMIN | `manager01` | `123456` |
| STAFF | `staff01` | `123456` |

These are demonstration credentials; do not use them for real accounts.

## Application screens

- **Admin Panel:** Dashboard, Products, Categories, Toppings, Employees, Customers, and Order History.
- **POS:** New Order, Orders, and Menu. Administrators can switch back to the Admin Panel; staff cannot open admin management screens.
- Drinks support size S/M/L, sugar/ice levels, toppings, and quantity. The checkout flow includes invoice preview, customer lookup, loyalty points, and simulated CASH/QR selection.
- New orders start as **PREPARING**; the Orders screen can mark them **COMPLETED** or **CANCELLED**.

## Where the files belong

```text
Cafe-GUI/
├── src/main/java/com/cafe/gui/
│   ├── MainApp.java           # JavaFX entry point
│   ├── Fmt.java               # Formatting helper
│   ├── Ui.java                # Dialog/table helpers
│   ├── views/                 # JavaFX screens and their event handlers
│   ├── model/                 # Shared data types expected by GUI
│   └── service/
│       ├── AppService.java    # Interface (contract with Controller teammate)
│       └── MockAppService.java # Temporary in-memory implementation
├── src/main/resources/
│   ├── css/style.css          # Original visual theme (content unchanged)
│   └── images/               # Product photos
├── pom.xml
├── CONTROLLER_CONTRACT.md
└── README.md
```

`module-info.java` is not used (this is a non-modular Maven JavaFX application).

## Integrating your Controller/backend teammate's code

Read **[`CONTROLLER_CONTRACT.md`](CONTROLLER_CONTRACT.md)**. The GUI calls only the methods on `AppService` and uses the records/classes from `com.cafe.gui.model`. The Controller teammate should provide an implementation of `AppService`, or an adapter that implements it and delegates to their own services/DAO. For example:

```java
// In MainApp.java, after a real AppService implementation exists:
private final AppService service = new YourControllerAdapter();
```

The included `MockAppService` allows all GUI screens to run without any database. **Data resets when the program is restarted.** Its payment options are demonstrations; they do not make real transfers. This GUI archive does not implement MySQL/JDBC.

## Notes for GitHub

- Commit `src/`, `pom.xml`, `.gitignore`, `README.md`, and `CONTROLLER_CONTRACT.md`.
- Do not commit generated `target/` or `.idea/` files.
- To use this layout in the existing `Vinhk7/OOP-project` repository, copy the entire `Cafe-GUI/` folder into the repository root, then commit/push from that Git repository.
