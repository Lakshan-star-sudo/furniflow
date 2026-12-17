# Stage 08 — Location inventory, stock reservations and staff responsibilities

## Before starting
Back up the Stage 07 source and MySQL database. Extract separately. Stop earlier frontend/backend processes. No reset or destructive migration is needed: Hibernate `ddl-auto=update` creates three new tables (`location_balances`, `stock_reservations`, `inventory_events`). This migration has not been executed in the container. Review it locally on a database copy first. Keep the usual database settings. Existing global stock, deliveries, invoices, QC and receipts are preserved.

### Build (external PowerShell, close VS Code during compilation if necessary)
```
.\mvnw.cmd clean test-compile
.\mvnw.cmd surefire:test '-DforkCount=0'
.\mvnw.cmd spring-boot:run
```
In another terminal under `frontend`:
```
npm ci
node .\node_modules\vite\bin\vite.js build
node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
```
Stop on any build failure and inspect the first error. Do not skip tests. No additional libraries were introduced.

## Core changes
- Location Inventory workspace: physical, reserved and available balances, transfer form, order reservations and event history. Showroom and warehouse keys remain separate. This applies to finished goods; raw materials retain their existing warehouse/purchasing process.
- **Do not assume a location for historical stock.** On first launch the existing global stock appears as `Unallocated / location not verified`. A production manager or administrator explicitly allocates physically verified quantities to the correct showroom or warehouse. This changes location balances only, not global stock. Never allocate based only on an assumption.
- For confirmed resale orders, available showroom stock is automatically reserved if all resale lines can be covered. Shortage leaves the order confirmed with no automatic resale reservation. After physical transfer, use `Reserve / confirm showroom allocation` to retry. For mixed orders this can reserve resale lines during manufacturing. Final full reservation requires all manufactured lines to have validated receipt evidence.
- New QA-approved manufacturing receipts earmark the newly received quantity for the order immediately, initially in the unallocated bucket. A manager or admin confirms that these units actually arrived at the sales order's showroom via the reservation action. Sales staff can reserve already-located stock, but cannot transfer reserved manufactured stock themselves.
- Pickup and dispatch consume matching active reservations at the order's showroom, update global and location balances and ledger once in the same transaction. Delivery completion does not deduct again. Generic product stock movements cannot consume allocated or reserved stock; location-based outgoing operations must use order fulfillment. Transfer does not consume reserved stock.
- Existing completed orders are unchanged. Open legacy orders require explicit reservation before a new collection or dispatch. Already dispatched legacy orders can complete without another stock movement. Historical global stock cannot be attributed to individual orders automatically; review physical inventory and old allocations before opening Stage 08 to staff.
- Admin cancellation is restricted to confirmed orders without work orders, invoices or delivery records. It releases active reservations without changing physical stock. Post-production cancellation, returns, credit notes, partial QC/fulfillment, direct dispatch from a warehouse and transfer of a reservation between arbitrary locations are not implemented; do not bypass with raw ledger adjustments.
- Collection notes are now optional; the order records collected time and actor automatically. The order ID is the collection reference. Physical handover still requires confirmation.
- Existing location masters are read-only for non-admin roles; locations containing stock cannot be deactivated/deleted. QA can read material references for BOM display but cannot issue or change materials.
- `My responsibilities` sidebar page for each role. Existing backend permissions remain enforced. Role guide does not imply that the full application has passed all negative-access tests.

## Role responsibilities (five existing roles)
| Operation | ADMIN | SALES_STAFF | PRODUCTION_MANAGER | QUALITY_SUPERVISOR | DELIVERY_DRIVER |
| --- | --- | --- | --- | --- | --- | --- |
| Manage users, location master records, reconciliation | Yes | No | No | No | No |
| Create customers/quotes/orders, convert and confirm | Yes | Yes | Read production order data only | Read production context only | No |
| Approve quotation | Yes | No | No | No | No |
| Invoice / customer payment / collection | Yes | Yes | No | No | No |
| Configure BOM and routing; manufacturing plan, issue and progress | Yes | No | Yes | Read only | No |
| Create supplier PO, receive materials | Yes | No | Yes | No | No |
| Approve/cancel supplier PO | Yes | No | No | No | No |
| Inspect / approve or fail / re-inspect | Yes | No | Read only | Yes | No |
| Complete corrective work and receive approved production | Yes | No | Yes | No | No |
| Allocate/transfer physical stock | Yes | No | Yes | No | No |
| Reserve available furniture at showroom | Yes | Yes | Yes | No | No |
| Transfer reserved newly manufactured goods to showroom | Yes | No | Yes | No | No |
| Cancel eligible order and release reservation | Yes | No | No | No | No |
| Schedule and assign delivery | Yes | No | No | No | No |
| Driver's own dispatch and delivered actions | Administrative delivery API | No | No | No | Own assignments only |
| Product catalogue view | Yes | Yes | Yes | Yes | Yes |

Admin is a supervisory role, not the routine operator. Small-business model uses production manager for stores/purchasing and sales staff for receivables. Separate warehouse officer, accountant or logistics coordinator are future roles, not invented permissions.

## Quick role-based browser acceptance (do not use ADMIN for every action)
1. ADMIN: verify each existing role has an active account. Use User Management to create missing test users with unique passwords. Never use customer passwords for staff. Sign in under each role; check My responsibilities. Note the global stock of a resale product (e.g. Stackable Plastic Chair).
2. PRODUCTION_MANAGER: Location Inventory > Transfer stock. Choose the actual selected showroom and allocate 5 units of a resale product from Unallocated (only if 5 are available). Global stock must remain unchanged; showroom physical=5 (assuming no previous allocation). Transfer a small unreserved amount warehouse-to-showroom if available to verify locations.
3. SALES_STAFF: create a new standard pickup order for 4 units at that same showroom. Confirm order; location shows 4 reserved, 1 available. Create a second confirmed order for 2 units. It must not obtain a 2-unit reservation. Try manual reserve for the second and verify rejection. Do not manually adjust stock to bypass shortage.
4. SALES_STAFF: collect the first order after actual test handover; notes can be blank. Global and location stock decrease by 4, reservation consumed. Confirm again must be blocked. Test second order reservation after transferring enough physical stock as manager. ADMIN may cancel second confirmed order before invoice/production/delivery; reservation releases without physical stock change.
5. PRODUCTION_MANAGER: for a small manufactured order, plan and complete manufacturing, issue materials, and hand off to QA. QUALITY_SUPERVISOR: fail inspection, manager completes rework, supervisor passes re-inspection. Manager receives goods; check automatic reserved unallocated stock. Manager opens Location Inventory and confirms its physical transfer to the correct showroom. Sales cannot do this reserved transfer. Verify reserved stock cannot be issued to another order.
6. ADMIN: schedule delivery for a different ready reserved order and assign driver. DELIVERY_DRIVER: log in, start assigned delivery, verify one stock deduction and order IN_TRANSIT; mark delivered, verify no extra deduction and order COMPLETED. Ensure pickup doesn't need driver. Check inventory movement history and Product Movements.
7. Negative role checks: sales cannot transfer or approve quotes; manager cannot approve a purchase or submit QA; QA cannot issue material/complete rework/receive stock; driver cannot read arbitrary sales orders or other driver's deliveries. Check backend 403 as well as hidden UI. Admin-only approval and cancellation should remain protected.
8. Run all Maven tests and frontend build. Test persistence by refreshing/restarting. Test concurrent reservation attempts in a separate database before deployment.

## Validation in this environment
- JDK parser over all 228 Java sources; TypeScript JS/JSX parser over 21 source files. No parse errors.
- Selected changed Java services, controllers, repositories and entities compiled with minimal framework signature stubs (not a full Spring/Maven build).
- In-memory smoke test using actual inventory and stock movement logic plus repository proxies: allocation, automatic reservation, insufficient stock, generic ledger guard, fulfillment once, cancellation, and production receipt earmarking passed.
- Existing 9 Node quality-workflow tests passed. Added 9 inventory JUnit tests and 7 authorization tests, not run in this environment. Adapted earlier dispatch/pickup tests to assert reservation consumption instead of bypassing the new inventory service.
- Dependency registry DNS/cache unavailable; full Maven, Vite and MySQL startup tests require local verification. Concurrency and database rollback behavior have not been verified in a real DB.
