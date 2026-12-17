# FurniFlow Stage 01 — Delivery driver access control

Based on `FurniFlow_Product_Source_Edit_Fix.zip` (includes prior dispatch-stock and product-source changes).

## What changed
- Removed `DELIVERY_DRIVER` from the allowed roles for **GET `/api/orders`** and **GET `/api/orders/{id}`**.
- Drivers continue to use **GET `/api/deliveries/my`** and **PUT `/api/deliveries/{id}/my-status`** for their own assigned deliveries.
- Added `OrderApiAuthorizationTests.java`: verifies drivers receive HTTP 403 on all-order listing, individual-order reads and updates; admin, sales staff, and production managers retain existing reads; unauthenticated users receive 401.
- Did not change the database schema or touch existing data. Product Source fix and automatic finished-stock deduction remain included.

## Installation
1. Back up existing project folder and MySQL/MariaDB database.
2. Extract this ZIP into a **separate** directory and keep your original intact.
3. From the `furniflow` directory, run in PowerShell:
   ```powershell
   .\mvnw.cmd "-Dtest=OrderApiAuthorizationTests,BusinessRuleUnitTests,DeliveryStockIntegrationUnitTests" test
   ```
4. For frontend (fresh ZIP folders don't include node_modules):
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```
5. With backend running, verify:
   - Admin GET `/api/orders` -> 200
   - Sales staff GET `/api/orders` -> 200
   - Production manager GET `/api/orders` -> 200
   - Driver GET `/api/orders` and `/api/orders/1` -> 403
   - Driver GET `/api/deliveries/my` -> 200 (their assigned deliveries only)

## Scope and next stage
Stage 01 addresses the specific reported driver-to-order-API exposure. It does not claim to be a complete security audit or a database integration test. The next planned stage is Bill of Materials (BOM) and material requirements checking.
