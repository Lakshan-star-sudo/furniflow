# Stage 10 — Business Reports and Analytics

Candidate based on the Stage 09 ZIP. User reported Stage 09 browser checks complete and showed the reservation filter layout problem. No entity, schema, dependency, application configuration, stock/fulfillment or existing transaction-service changes in Stage 10. Back up the existing MySQL database and source before switching projects. Use the same verified database; never reset it for these reports.

## What changed
- ADMIN → Business Reports now uses `/api/reports/{type}` instead of fixed sample data. The old report preview was removed. Existing GPS preview remains explicitly a simulation until Stage 11.
- Six read-only reports (sales, finance, inventory, production & QA, purchasing, delivery), date filters, status breakdown bars, searchable detail tables, per-table CSV export, browser print/save PDF. All time is default so existing test orders are immediately visible. Search filters only table rows and CSV/print detail; KPI and chart values remain for the selected period. No new database tables or seed data.
- Reservation filter now consists of compact adjacent **All orders** and **Selected order only** buttons, active state visible, selected-order button disabled when no order is selected. The underlying reservation logic is unchanged.
- Company-wide financial and operational reports are administrator-only, matching previous sidebar access. No writes through reports API, even for ADMIN. Existing department views remain available to other roles.

## Calculation rules
- Sales: order date inclusive range; current statuses; committed value includes CONFIRMED, IN_PRODUCTION, READY_FOR_FULFILLMENT, IN_TRANSIT, COMPLETED; excludes pending/cancelled. Count distinct lines and sum units separately. Order value includes stored delivery charge in total, not double added. Not recognized revenue.
- Finance: invoice date selects invoices, payment date separately selects receipts; all linked payments to date used for selected invoice balances. Outstanding and overpayment are summed independently; no cross-invoice offsets. No profit, tax or supplier payables calculated. A date range is not an as-of balance sheet.
- Inventory: current location snapshot from Stage 08 service, including unallocated physical stock; no date filters. Raw material quantities remain in individual units. At/below minimum = LOW; missing/negative quantities flagged REVIEW. Existing location data integrity limitations still apply.
- Production: work order creation date, inspection date and actual receipt timestamp each filter their own records. QA counts inspection attempts (failed then passed = two attempts); not unique finished products. Current work-order status, not historical status.
- Purchasing: PO creation date, current receipt quantities; approved/partially received/received line value = ordered quantity times agreed price. No claim of supplier payments.
- Delivery: scheduled delivery date, current recorded status, actual dispatch/completion timestamps where available. Counts delivery records, not unique orders. Historical duplicates are not silently merged. Pickup is visible in Sales and Order Timeline, not Delivery.
- Date bounds inclusive. Blank bounds open; undated historical records included only for all-time view. Invalid dates/ranges rejected. No fabricated timestamps or metrics. CSV escapes quotes and neutralizes spreadsheet formula-like text values.

## Local startup and regression checks
Stop old backend/frontend servers. Extract to a new folder. Back up DB. In external PowerShell at project root, with VS Code auto-build disabled/closed if needed:
```powershell
.\mvnw.cmd clean test-compile
.\mvnw.cmd surefire:test '-DforkCount=0'
.\mvnw.cmd spring-boot:run
```
Run tests on a disposable test DB or reviewed local testing configuration; do not run a destructive test against valuable data. In a separate terminal:
```powershell
cd frontend
npm ci
node --test tests/*.test.mjs
node .\node_modules\vite\bin\vite.js build
node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
```
Stop and report any errors rather than skipping tests.

## Fast browser acceptance (no new orders needed)
1. ADMIN → Business Reports. Sales: all time; search SO-0014 (four units, one product line, LKR 11,400 if unchanged). Verify against Sales Orders. Set From/To to 2026-12-13, Apply dates; only matching creation-date records should remain. A future date with no orders should return zero/empty, not sample data. All time restores records.
2. Finance: search INV-0008; compare invoice amount and linked payment balance against Invoices and Payments. Cash received depends on payment dates, not invoice dates. Do not add test payments just for the report.
3. Inventory: search Stackable Plastic Chair; compare each location's physical/reserved/available with Location Inventory. Check raw materials and low stock. No date filter in this tab.
4. Production & QA: search WO-0008 in work-order table; clear search and check QC-0016 and later reinspection, and finished-goods receipt records. Purchasing: compare PO-0001 and its material quantities with Purchasing. Delivery: compare delivered records and dates with Deliveries; older missing actual timestamps show an em dash.
5. Export one table to CSV, open with a spreadsheet viewer, verify headings and values. Print / save PDF uses browser print dialog; check page fit and no navigation in preview. Search only affects details, not full-period summaries.
6. Sales Staff → Location Inventory → Order reservations: All orders and Selected order only are adjacent and visible; latter disabled with no order. Select a confirmed open order and verify filtering. Business Reports must not be in sidebar; authenticated GET /api/reports/sales should return 403 for Sales Staff, Production Manager, QA and Driver. Admin POST should be forbidden.
7. Re-open a completed Stage 09 timeline and a delivery; no data should have changed simply by opening reports.

## Packaging verification and limits
- 236 Java sources (main + test) parsed by javac syntax parser, zero errors. New service and controller type-checked against Stage 09 entity/repository classes and lightweight Spring/LocationInventory API stubs. Six report service smoke scenarios passed using in-memory repository fixtures, not real MySQL.
- 25 frontend JS/JSX files parsed by TypeScript parser, zero errors. 18/18 Node logic tests passed (14 inherited, 4 new); one initial search test expectation corrected because substring 5700 also matches 157000.
- 15 new backend JUnit methods (8 calculation tests + 7 authorization checks) supplied, not executed with actual Spring/JUnit dependencies here. Full local Maven, Vite production build, browser print/layout, MySQL integration and access tests remain required. No claim of production-ready verification.
- Reporting loads repository records in memory; appropriate for the current small demonstration dataset. For large deployments add server-side query aggregation, pagination and indexing. Historical as-of accounting/stock snapshots, cost/profit, supplier payables, immutable event audit and other previous backlog items remain outstanding. Stage 11 is Android driver and live GPS; Stage 12 stabilization.
