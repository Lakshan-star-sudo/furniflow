# FurniFlow — Mid-Viva Hardening Release

## Purpose and baseline
This release builds on the **Mid-Viva Stabilization** project that was tested in the conversation. The original MariaDB/MySQL data is **not included, overwritten, reset or migrated** by this ZIP. Back up your existing database before starting.

## Changes made
1. **Quotation edit bug** — changing a draft quotation no longer demands selecting a hidden customer; existing customer is retained and shown read-only. The backend preserves existing customer when updating. Only ADMIN can approve a quotation; approved/rejected quotations are locked. Only draft quotations can be deleted, by ADMIN.
2. **Sales order data integrity** — editing/deleting/adding order lines is refused by the service once the order is no longer pending, or if the order has been invoiced. The legacy direct POST `/api/orders` is rejected in favor of the atomic `POST /api/sales-orders/complete` workflow. Completed or cancelled orders cannot be edited and confirmed orders cannot be returned to PENDING.
3. **Stock movements entry** — Material Movements and Product Movements now allow admins and production managers to record stock receipts, issues, and counted-balance adjustments, with quantities, current availability and a business reason. Backend services already lock stock rows, reject insufficient stock and produce dated movement history; these protections are retained. Automatic finished-goods release still uses its dedicated workflow.
4. **Quality audit** — repeated inspections are prevented by the existing QA check and stage lock; recorded inspections cannot be edited or deleted through ordinary endpoints. Historical duplicate entries remain in the DB for audit.
5. **Business-focused UI** — singular Add/Edit form headings; `DEMO |` labels removed from API data shown on-screen (stored DB records are untouched); product catalogue hints cleaned; stock movement types shown in employee-friendly terms; order lines show calculated totals and meaningful order references; approved records and confirmed-order item controls appear locked.
6. **Product catalogue** — product source cannot be switched from an edit form, and backend guards source changes after recorded stock movements.
7. **Delivery Driver context** — `DeliveryResponse` includes the customer name, phone and ordered furniture quantities for authorized driver screens, while still excluding staff password hashes; the assigned delivery cards show this information.
8. **Security** — SALES_STAFF cannot delete customers, quotations, orders, order items, invoices or payments; approval checks require ADMIN and report access denial as HTTP 403.
9. **Source layout** — removed three misleading, empty placeholder classes from `service/` (`AuthController`, `LoginRequest`, `RegisterRequest`). The real controller and DTOs are already in the correct folders. Script `scripts/check_source_structure.py` verifies every Java package and conventional role-based folder location.
10. **Backend automated tests** — `BusinessRuleUnitTests.java` contains JUnit 5 + Mockito tests for price locks, invoice locks, quotation customer retention, approval roles, audit protection, stock non-negativity and transactional multi-line order validation/calculation.

## How to start on Windows (separate fresh extracted folder)
1. Stop the existing Spring Boot and Vite instances; back up your working project and DB.
2. Open a terminal **inside the inner `furniflow` folder** that contains `pom.xml`.
3. Backend: `./mvnw.cmd clean spring-boot:run` (PowerShell: `.\mvnw.cmd clean spring-boot:run`).
4. Second terminal: `cd frontend`, `npm install`, `npm run dev`.
5. Open `http://localhost:5173/` and log in with existing credentials.

## Automated verification to run on your computer
From the **inner `furniflow`** directory:

```powershell
python scripts/check_source_structure.py
.\mvnw.cmd -Dtest=BusinessRuleUnitTests test
.\mvnw.cmd clean test
cd frontend
npm install
npm run build
```

The focused unit suite does **not** need a running database. The existing `FurniflowApplicationTests` context test, when running the full `clean test` suite, **may require MariaDB/MySQL and configured credentials**. Run it with the DB configured as normal.

## 7-minute viva demonstration (existing data)
- ADMIN dashboard: show live KPI definitions (order value is NOT recognized revenue).
- Sales Orders: show SO-0006's three furniture lines and total LKR 145,900.
- Production Workspace: WO-0005 → JOB-0005 → stages → Final Inspection → "Already received".
- Product Movements: movement #33 is one manufactured dining table received.
- Quality Supervisor: an approved stage cannot generate duplicate inspections.
- Finance: invoice INV-0006 and payment PAY-0006; LKR 95,900 remains outstanding.
- Delivery Driver: DLV-0006 is delivered and displays customer and ordered furniture.
- Show backend unit test source and `-Dtest=BusinessRuleUnitTests test` to demonstrate test automation beyond Postman.

## Known limitations — discuss transparently
**Do not claim these are implemented or independently verified:**
- The sales order quotation link is **not** a full itemized quotation-to-order conversion. Quotations still contain a free-text furniture specification, and new order lines require user selection.
- **Automatic finished-goods stock deduction on dispatch/delivery, reservations and split deliveries are NOT implemented.** Manual product movements exist, but they are not a safe substitute for automated order-level fulfilment. Do not claim that delivery automatically deducted stock.
- Final Inspection is still recognized by its stage name, not an independent structured stage type. The UI makes prerequisites more visible, but this remains a technical limitation.
- There is no rework/reinspection authorization workflow; inspection history is locked to prevent accidental duplication.
- Delivery proof of receipt (signature, recipient name, actual delivery timestamp) is not yet persisted. Customer/contact/furniture details are now visible.
- Existing legacy demo records can include zero-line orders and preexisting duplicate quality checks. Their stored data has not been silently altered.
- Supplier purchasing, warehouse-to-warehouse transfers, full reporting/export and product inactivation workflow remain future scope.
- Database-specific integration tests, a running browser demonstration and full Java/Vite builds have **not** been executed in this tool environment. Execute the commands above locally and resolve any failures before the viva.

## Release checklist
- [ ] Java server starts, no Spring compilation errors
- [ ] Frontend builds with Vite and starts
- [ ] ADMIN → Quotations: draft QT-0008 can be edited and approved with customer preserved
- [ ] SALES_STAFF → Approved quotation status cannot be selected; deletions restricted
- [ ] ADMIN → Order Items: SO-0006 items locked; no data changed
- [ ] ADMIN → Material Movements: Record stock movement form available (do not post to valuable stock during demonstration)
- [ ] ADMIN → Product Movements: Record stock movement form available
- [ ] QUALITY_SUPERVISOR → Final Inspection already inspected
- [ ] PRODUCTION_MANAGER → WO-0005 already received
- [ ] DELIVERY_DRIVER → Assigned deliveries display customer phone and furniture items
- [ ] Dashboard values match the relevant registers
- [ ] Unit test results checked on local machine
