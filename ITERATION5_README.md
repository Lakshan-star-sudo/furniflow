# FurniFlow — Iteration 5: Connected Sales-to-Production ERP

This is a development iteration, based directly on your tested **Iteration 4** backend, frontend, catalogue images, and demo database structure. It does **not** require throwing away existing tables or sample records.

## Before running (important)

1. **Export a backup** of your current MariaDB `furniflow` database through phpMyAdmin. New JPA fields/tables will be created on startup (`ddl-auto=update`); they are not automatically rolled back if you switch to an older version.
2. Extract the ZIP to a **new directory outside OneDrive**. Preserve the old Iteration 4 directory.
3. Start MariaDB/MySQL. Open a terminal in the extracted **`furniflow`** folder and run:

   ```powershell
   .\mvnw.cmd clean spring-boot:run
   ```

4. Open another terminal in **`furniflow\frontend`**:

   ```powershell
   npm config set script-shell "C:\Windows\System32\cmd.exe"
   npm install --no-audit --no-fund
   npm run dev
   ```

5. Browse `http://localhost:5173`, sign in with one of your existing ACTIVE users.
6. If port 8080 is occupied, stop the previous FurniFlow instance, not some unrelated program.
7. Check Java startup for errors before testing React. The new JPA objects will create additional columns and the `finished_goods_receipts` table.

**Build verification:** React/JSX source was parsed successfully with TypeScript's JSX parser. Full Maven compilation and Vite production build could **not** be completed in this environment because Maven/npm dependencies weren't accessible; your local build is the final source of truth. Report specific errors instead of applying SQL changes blindly.

## Major changes

### Sales — one coherent order

- New Sales Orders screen shows customer, status, item count, order amount, and a drill-down of individual furniture lines.
- **Create complete sales order** captures customer, showroom, order type, dates, optional **approved non-expired quotation**, and **one or many products** with quantities, unit prices, notes and calculated totals.
- Backend endpoint `POST /api/sales-orders/complete` is **transactional**. It verifies product/customer/showroom identities, valid quantity/price/dates and quotation customer/approval/expiry/previous-use. It commits the order and all item records together, or rolls the operation back if a line fails.
- Orders created through the new workflow begin as `PENDING`; Sales Staff or ADMIN can **Confirm order** after review.
- Approved quotation linking is optional, and its textual specifications/estimate are displayed as a reference; **the quotation estimate is not incorrectly presented as a verified set of ordered item prices**.

### Production — start from sales demand

- Production Workspace has **Plan manufacturing from a confirmed sales order**. Backend endpoint `POST /api/production/plans/from-order/{orderId}` creates the work order and work-order items in one transaction.
- **Resale items are excluded** from manufacturing. Confirmed orders with only resale products cannot be turned into manufacturing jobs.
- Orders with existing work orders are not offered for a new plan, and the backend rejects duplicate planning.
- Once planned, a production manager records jobs/stages using the existing Production Jobs and Stages forms.
- The Production Workspace shows an **Inspect stage** action for completed stages with no checks, linking directly to the relevant stage in the QA workspace.

### Quality — independent inspection

- Quality Checks now have a dedicated, contextual screen, not a stage-ID-only dropdown.
- Only completed stages are selectable. The label includes stage name, furniture, work-order reference and job.
- Inspector email is stored from Spring Security; old records may show “not recorded”. **FAILED** inspections require remarks.
- `PRODUCTION_MANAGER` can read QA records, but can no longer create, modify, or delete them through the backend. `QUALITY_SUPERVISOR` and `ADMIN` may write them.

### Finished stock — explicit, guarded release

- **Receive approved finished goods** appears on a COMPLETED work-order item for ADMIN and PRODUCTION_MANAGER.
- `POST /api/production/finished-goods/receive/{workItemId}` requires:
  - manufactured (not resale) product;
  - completed work-order item;
  - at least one production job; **all jobs and stages COMPLETED**;
  - an explicitly named **Final Inspection** / **Final Quality** / **Final QC** stage, completed and with latest inspection `PASSED`;
  - no prior finished-goods receipt for that work-order item.
- Successful release records a **Product Stock Movement (STOCK_IN)** and a unique `finished_goods_receipts` audit record, both in a single transaction. A repeat release must be rejected.
- This is a **controlled manual release after quality approval**, not automatic stock receipt from any completed cutting-stage inspection. This deliberately prevents premature and duplicate stock changes.

### Finance and delivery — context and validation

- Invoice screen now displays the customer, sales order, furniture lines, calculated order total, due date, amounts paid and outstanding balance.
- Payment form shows invoice/customer, total, received and outstanding; validation checks positive amount and prevents overpayment, in addition to backend rules.
- Delivery scheduling shows customer/order lines; driver assignment offers **active delivery drivers by name and email** from the new ADMIN-only `GET /api/staff/active-drivers` endpoint. No user passwords are exposed.
- Driver's own `/api/deliveries/my` and `/my-status` endpoints remain unchanged.

### Products and UI clarity

- Product master adds optional **width/depth/height in centimeters**, primary material, finish, colour, warranty. Existing products remain valid with empty specifications.
- Work-item and production tables use recognizable references like `WO-0002`, `ITEM-0003`, `PRD-0007` where possible. Demo-name prefixes are hidden in major user-facing workflow screens **but still retained in the database for seeding logic and audit**.
- Existing layout, product cards and image assets are preserved.

## Role-by-role acceptance testing

Use **your real account passwords**, not any shared example. Do not test writes against your only database without taking a backup.

**A. SALES_STAFF** (`testemployee2@example.com`)

1. Open Quotations: preview any existing APPROVED, non-expired quote.
2. Open **Sales Orders → Create complete sales order**.
3. Choose a customer, showroom, future required date, a manufactured product, quantity 1, price; add a second resale or manufactured item. Optionally link a quotation for the same customer.
4. Save. The new order and its items appear together, with the expected sum.
5. Click **Confirm order**. Its status becomes `CONFIRMED`.
6. Confirm `GET /api/dashboard/sales` still returns 403 for SALES_STAFF.

**B. PRODUCTION_MANAGER** (`productionmanager1@example.com`)

1. Open **Production Workspace**. Choose the newly confirmed order in **Plan manufacturing**. Click **Create manufacturing plan**.
2. Verify new `WO-xxxx` and work-order items match **manufactured** lines only (resale lines are not manufactured).
3. Open Production Jobs: add a job for the new work-order item, such as `Construct wooden dining table`.
4. Open Production Stages: record cutting, assembly, finishing, and a final stage named **Final Inspection**, updating them to `COMPLETED` when done. Complete the job and the work-order item using their existing forms.
5. Before a final QA pass, try **Receive approved finished goods**: it must fail with a useful validation message and **must not change stock**.
6. Confirm PRODUCTION_MANAGER cannot POST `/api/quality-checks` (403).

**C. QUALITY_SUPERVISOR** (`qualitysupervisor1@example.com`)

1. Open Production Workspace and choose the same work order.
2. Click **Inspect stage** on an eligible completed stage, or open **Quality Checks**.
3. The selected stage must identify **stage name, job, furniture and work order**.
4. Record a failed inspection with defect remarks if you want to demonstrate rework; then record a later PASSED inspection once corrected. For final release, the **latest Final Inspection** result must be PASSED.
5. Verify inspector email is displayed on newly created QA records and materials remain forbidden.

**D. PRODUCTION_MANAGER again**

1. Ensure the work-order item and all jobs/stages have status `COMPLETED`, and latest Final Inspection is PASSED.
2. Click **Receive approved finished goods**. Expect HTTP 201 or a success notice and one stock receipt.
3. Refresh Product Catalogue and Product Movements: product stock must increase by the manufactured quantity, with a linked production reference in movement remarks.
4. Retry the same release: it must fail. Stock must not increase again.

**E. SALES_STAFF or ADMIN — Finance**

1. Open **Invoices**. Choose your newly created sales order. Confirm total and furniture line preview; save one invoice.
2. Try to create a second invoice for the same order: frontend excludes it; backend also rejects duplicates.
3. Open **Payments**. Choose that invoice; record a **partial** payment. Verify outstanding balance decreases and invoice status becomes PARTIALLY_PAID.
4. Record the remainder. Status becomes PAID. Try an overpayment (must be rejected).

**F. ADMIN and DELIVERY_DRIVER — Logistics**

1. As ADMIN, open Deliveries → Schedule delivery. Select the appropriate order, confirm contents/address, and schedule a future date.
2. Click **Assign driver** and choose an **active DELIVERY_DRIVER by name**, not arbitrary user ID.
3. As DELIVERY_DRIVER (`deliverydriver1@example.com`), open My Deliveries, verify only assigned jobs appear and move PENDING → IN_TRANSIT → DELIVERED.
4. Confirm delivery drivers cannot access ADMIN dashboards, payments, or all-delivery registry.

## Negative tests worth showing your examiner

- Sales order request containing a nonexistent product: 404 / validation error, **no partial order or lines saved**.
- Approved quotation linked to a different customer or linked twice: rejected.
- Production planned twice for the same order: rejected.
- Production request for resale-only order: rejected.
- Production Manager creating QA: 403.
- Quality Supervisor modifying inventory: 403.
- Finished stock release before Final Inspection pass: rejected.
- Repeated finished stock release: rejected and no double counting.
- Overpayment: rejected, invoice totals unchanged.

## Known limitations — do not claim otherwise in your report

- **Automatic** BOM calculations, material procurement, stock reservation and material consumption are not integrated into order confirmation.
- Stock dispatch is not automatically deducted when a delivery moves to IN_TRANSIT; use controlled stock movements and reconcile manually.
- No automated quotation-line extraction: quotation specifications are still stored largely as text, and the sales employee confirms each order line manually.
- New product specification fields are optional; older demo products may not yet have accurate physical dimensions. Add verified dimensions only.
- Final quality sign-off and finished-goods receipt are two separate controlled steps (an intentional safety gate).
- Demonstration product photos are illustrative generated images, not authenticated photographs of manufacturer goods.
- This package does **not** include a native Android application yet; the driver web workflow/backend APIs remain available for the mobile phase.
- The current version is still a student-project MVP requiring full local builds and end-to-end tests before being called fully verified.
