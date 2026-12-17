# FurniFlow Stage 13 — presentation release candidate

This is a deliberately limited web/backend update based on the working Stage 12 project. Keep your installed Stage 12 Android application and its source unchanged. Stage 11/12 device integration and signature capture are retained. No new database columns, migrations, dependencies, seed changes, or changes to the dispatch, payment, production receipt or stock reservation transaction services are included.

## Changes
- Sales Staff can post a finished-product movement from Product Catalogue (cards or table), just like Admin/Production Manager. The API requires a nonblank reason of up to 500 characters. The existing stock movement service still prevents reducing company-wide stock below allocated and reserved stock. Newly received stock is unallocated until physically transferred by an authorized Production Manager/Admin. Use the existing QA receipt workflow for manufactured stock and the order fulfillment workflow for dispatch/collection. Sales cannot transfer stock between locations or bypass QA.
- Admin can request deletion of unused products through Edit product > Delete unused product, and unused customers through the Customers register. Product deletion rejects nonzero stock, order lines, movement history, quotation lines, routing, BOM, location balances, inventory events and reservations. Customer deletion rejects order and quotation history. Database constraints remain a further safeguard. Product IDs are locked for deletion, quotation references and routing saves; new master records may not specify existing IDs. Archive/deactivate with active-record validation across the whole system is deferred. Do not delete real records for a demo; test disposable records. Do not use deletion concurrently with live master maintenance until the real MySQL behavior is verified.
- Search, status filters where applicable and client-side pagination for Sales Orders, Quotations, Invoices, Payments, Deliveries, Products, customer and other generic master registers, Purchasing, production work-order queue, inventory balances/reservations. Newest ID first in main transaction registers; product catalogue retains its existing sort. Order selection search in Timeline and Reservations; visible selected order is retained. Full database-side pagination/indexing is deferred.
- Raw material category and unit entry suggestions include existing values. These are editable suggestions, not new category master tables or a forced change to units.
- Pre-plan BOM check names products, disables plan creation for known missing BOM, links to BOM setup; routing editor preselects first manufactured product from selected order, and backend routing error names product. For orders with multiple products, configure each separately. Existing backend validation remains in force. No automated fabrication or stock changes.

## Start safely
1. Keep Stage 12 source, installed APK, and a MySQL backup. Stop old frontend/backend before extracting this ZIP to a new folder. Preserve current DB configuration or supply the same environment overrides. Do not recreate the database. No DB schema changes in Stage 13.
2. From the `furniflow` directory in PowerShell (close VS Code if it interferes with test compilation):
   ```powershell
   .\mvnw.cmd clean test-compile
   .\mvnw.cmd surefire:test '-DforkCount=0'
   .\mvnw.cmd spring-boot:run
   ```
   Expected test count is 212 (194 Stage 12 + 18 new), with zero failures/errors. Full real-framework tests have not run in the packaging environment; do not ignore errors.
3. Separate PowerShell:
   ```powershell
   cd frontend
   npm ci
   node .\node_modules\vite\bin\vite.js build
   node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
   ```
4. Use the same Stage 12 Android application. No reinstall needed. If network changes, `ipconfig`, trusted Wi-Fi Private profile, existing scoped firewall rule and phone browser `http://<PC-IP>:8080/api/auth/me` first; then app URL `http://<PC-IP>:8080`. Do not use USB reverse unless authorized and stable.

## Focused local acceptance (do before presentation)
- Sales Staff: Sales Orders search for SO-0018 or customer sahan; toggle statuses and page through records. Open the order and timeline. Check invoices, payments, quotations, delivery search; product search PRD-0010. Confirm existing records and totals remain correct.
- Sales Staff: in Product Catalogue create a disposable resale product with zero stock; use stock icon to receive two physically verified test units in the test database. Check company-wide physical/unallocated balance +2. Post a reasoned correction back to zero if needed. Check that product with movement history cannot be deleted by Admin even after balance returns to zero. For an existing product, attempt a reduction that would consume reserved/allocated units only in a backed-up test database: it must be blocked; no physical or reserved quantity should change. Do not post an actual stock movement against a presentation order just to test this.
- Admin: create a different temporary product with no stock or references and delete it via Edit; create a temporary unused customer and delete it. Attempt deletion of an existing customer/product with transactions; must fail, data must remain. Sales cannot delete either. Do not test on production database without backup.
- Production Manager: inspect SO-0018 history and corrective work. Open a confirmed manufactured order if available, verify BOM product name and routing selection, do not duplicate a completed plan. Raw Materials add/edit suggestions for category/unit, cancel without changing a real record.
- Check existing completed signature/order, and one new or already-prepared clean delivery if needed: dispatch from Android, real GPS, signed handover, web signature/timeline. Delivery DLV-0003 is a legacy exception with missing dispatch evidence. Do not force-complete it or manually alter stock; use a clean order for presentation.
- Confirm role permissions, including Sales report access, QA, driver, and no unauthorized transfers. Repeat full browser flow on your presentation laptop/network. Keep the working version and a backup. If Stage 13 fails acceptance, use Stage 12 for presentation and describe improvements as pending.

## Packaging validation
- 245 backend Java files parsed with JDK compiler AST (syntax only, not full compilation).
- 28 JS/JSX files parsed and transpiled with TypeScript; relative imports resolved. Not a full Vite build or browser test.
- 25/25 Node frontend logic tests passed (21 previous + 4 new).
- 18 new backend JUnit test methods added; existing quotation test updated to reflect product locking. Not executed with Spring, Hibernate/MySQL or Maven in this environment. Mock tests are not a substitute for real database/concurrency verification.
- Eight critical transaction service files verified byte-for-byte against Stage 12; build dependency files unchanged. The installed Stage 12 Android app remains unchanged.

## Explicitly deferred
Returns/refunds/credit notes, automated backorder allocation, legacy dispatch reconciliation, archiving historically used records, managed material taxonomy tables, comprehensive audit/retention/security hardening, server-side pagination, purchasing/payables enhancements and other prior backlog features. These need a separate tested release. This is a presentation candidate, not a claim of production certification.
