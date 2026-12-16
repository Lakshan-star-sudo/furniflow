# FurniFlow Stage 2 — Bill of Materials and Material Requirements

This stage builds on **FurniFlow Stage 1 — Driver API Security**.

## New capabilities

- New **Bill of Materials** workspace for Admin, Production Manager and Quality Supervisor.
- Admin and Production Manager can create/replace a raw-material recipe for a manufactured furniture product.
- Quality Supervisor has read-only planning access.
- Each material is unique within a product BOM and must have a positive quantity per furniture unit (maximum three decimal places).
- Calculate required quantity, current stock and shortage for any manufacturing quantity.
- Check a sales order's combined requirements across all manufactured order items. Resale items are excluded.
- A missing BOM is explicitly shown as **not ready**, rather than falsely reporting materials sufficient.
- New BOM rows are stored in the `bill_of_material_items` database table (created via existing Hibernate `ddl-auto=update`).
- Existing sales, manufacturing, quality and dispatch workflows remain unchanged.

## Important limitations

**Planning only:** Stage 2 does **not** reserve or deduct raw materials or prevent work-order creation with shortages. Stock quantities are snapshots and may change between the check and production. Material issue and consumption will be implemented and tested in Stage 3.

The BOM is a generic standard recipe, not a customization-specific recipe or BOM revision history.

## First-time setup

1. Back up your previous project and the MySQL/MariaDB `furniflow` database.
2. Extract this ZIP to a **new folder**. Do not overwrite the previously working version.
3. Confirm MySQL/MariaDB is running and your application database credentials still match `src/main/resources/application.properties`.
4. From the `furniflow` folder, run backend tests:

   ```powershell
   .\mvnw.cmd "-Dtest=BomServiceUnitTests,OrderApiAuthorizationTests,BusinessRuleUnitTests,DeliveryStockIntegrationUnitTests" test
   ```

   Or run all tests with ` .\mvnw.cmd clean test `.

5. Start backend: ` .\mvnw.cmd spring-boot:run `.
6. In **frontend** folder run `npm install` (needed for each fresh ZIP extraction), then `npm run dev`.

## Manual verification checklist

1. Admin -> **Bill of Materials**; choose a manufactured product.
2. Add a raw material and positive quantity per furniture unit; save.
3. Enter furniture quantity 3; calculate. Expected required raw material = 3 × recipe quantity.
4. When stock is below required, shortage should be greater than zero.
5. Add a duplicate material and save; system should reject it without deleting the previously saved recipe.
6. Choose a manufactured product with no BOM; calculation should say BOM missing/not sufficient.
7. Enter a real sales-order numeric ID; the check should combine BOMs for all manufactured order lines.
8. Sign in as Delivery Driver; direct `/api/bom/products/1` request should be denied (HTTP 403).
9. Confirm earlier sales, production, QC and dispatch flows still work.

## Stage 3

Introduce work-order material issue records and transactional raw-material stock deduction, with duplicate-issue protection and insufficient-stock blocking.

## Build verification

Code and archive were prepared but Maven and npm builds could not execute in the authoring environment because dependency downloads were unavailable. Your local test run is required before considering this stage passed.
