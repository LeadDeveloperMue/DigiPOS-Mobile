# DigiPOS Mobile

A professional, offline-first mobile and tablet Point of Sale (POS) application designed specifically for small retail environments. DigiPOS Mobile optimizes sales transactions, real-time localized product search, stock management, and transactional auditing directly on-device with zero network dependencies.

---

## 📱 Application & Design Overview

DigiPOS Mobile combines robust local storage with a highly responsive, customized Material 3 **High Density Theme** optimized for rapid checkouts and dense, clean inventory lists.

### Primary Features
- **Offline Point of Sale**: Tap-and-add catalog item selection, active cart counters, hold/resume options, and instant transaction processing with payment support for Cash and EcoCash.
- **Durable Persistence**: Built entirely as an offline-first system on top of Android’s SQLite/Room framework, persisting products, cart operations, transaction history, and detailed security/audit logs.
- **Stock Alert Warnings**: Instant dynamic calculation of low-stock thresholds (e.g., milk/beverage items) visually marked with warning pills so terminal operators can quickly stock shelves.
- **Audit Trails**: Non-repudiation and transparency with structured background audit logs tracking systems actions like initial database seeding, product removals, pricing edits, and transactions.

---

## 🛠️ Technical Stack Used

The application relies on official, modern Android development practices:

- **Language**: Kotlin (for robust, type-safe development).
- **Core UI Framework**: Jetpack Compose (Declarative Compose layouts with a fully customized Material Design 3 system).
- **Architecture Pattern**: MVVM (Model-View-ViewModel) paired with Unidirectional Data Flow (UDF) powered by state flows.
- **Database / Local Storage**: Room Database & SQLite (including type converters, custom seeder callbacks, and highly optimized data access objects).
- **State Flow Management**: Kotlin Coroutines, StateFlow, and `collectAsStateWithLifecycle` to bind database feeds reactively to the layout.
- **Styling & Theming**: Integrated Material 3 Palette with high-contrast UI accents (such as tailored `EcoCashBlue` for primary actions and localized orange/red/green indicator badges for stock states).

---

## 🔑 Access Credentials

The application is bootstrapped with default accounts inside the localized Room schema. Terminal operators can use the following access credentials to test various user roles:

| Role | Name | Employee Code | Default Access PIN | Capabilities |
| :--- | :--- | :--- | :--- | :--- |
| **Manager** | `John` | `MGR001` | **`123456`** (6 digits min) | Complete access to POS, sales processing, stock adjustment tools, product details, and audit history. |
| **Cashier** | `Mary` | `CSH001` | **`0000`** (4–6 digits) | Cashier sales terminal and cart checkout workflows. Intercepted by manager PIN for voiding, discounts, and pricing. |
| **Cashier** | `Peter` | `CSH002` | **`1111`** (4–6 digits) | Cashier sales terminal and cart checkout workflows. Intercepted by manager PIN for voiding, discounts, and pricing. |

---

## 🔒 Security & Refactored Authentication Protocols

We replaced typical internet-reliant usernames/passwords with a high-speed, localized, PIN-based Point of Sale authentication model ideal for shared Android tablets:

1. **User Selection & PIN Entry**: Terminal operators are displayed in a clean visual grid list on the left. Tapping an operator activates an on-screen numeric dial keypad on the right.
2. **PBKDF2 Hashed Persistence**: PIN codes are securely processed and protected on-device utilizing **PBKDF2WithHmacSHA256** salting hashing algorithms before they touch the database. Plaintext secrets are never stored.
3. **Automated Inactivity Locks**:
   - Cashiers: Screen locks automatically after **5 minutes** of inactivity.
   - Managers: Screen locks automatically after **15 minutes** of inactivity.
   - Resuming is fully offline, requiring entering the active operator's credential PIN without discarding checkout cart states.
4. **Manager Override Approvals**: Cashier actions such as applying discounts, clearing cart sessions (voids), inventory stock increments, and deleting items trigger a modal requesting manager approval. Any manager can approve via their own PIN directly, logging `MANAGER_OVERRIDE` in the non-repudiation audit trails.
5. **Lockout Protection**: 5 consecutive incorrect attempts completely locks the user's account for **15 minutes**.

---

## 🚀 Run & Compilation Instructions

Because the project is fully self-contained and pre-configured, compiling and running the application can be done with standard Android tools.

### 1. Verification of the Build
Before deploying or performing tests, verify that the Android project builds successfully:
```bash
gradle assembleDebug
```

### 2. Running Local Testing
Run local unit tests to verify database, model operations, and Roborazzi screenshot assertions:
```bash
gradle :app:testDebugUnitTest
```

### 3. Deploying onto the Streaming Emulator
The app is immediately compiled and package-installed on your browser-based terminal. Once compiled:
- Select an employee profile on the left (e.g., Peter or John).
- Key in their respective PIN (`123456` for John or `1111` for Peter).
- Tap products, manage carts, trigger overrides, or switch views to explore stock registers and system audit records!
