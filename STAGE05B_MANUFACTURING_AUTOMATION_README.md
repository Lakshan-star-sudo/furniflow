# Stage 05B — Manufacturing automation (candidate)

Baseline: corrected Stage 05A archive. Existing MySQL records, historical production/QC/receipt data and prior features are retained. This version adds the `production_routings` table and nullable `work_orders.managed_routing` column through the existing Hibernate update configuration. Back up source and database; test against a copy first. Do not use `create` or `create-drop` on the existing database.

## Start

Stop previous Java/Vite processes. From `furniflow` (PowerShell):

```powershell
# Recommended: point to a prepared copy of the database for testing.
# $env:SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/furniflow_test'
# $env:FURNIFLOW_DEMO_ENABLED='false'
.\mvnw.cmd clean test '-DforkCount=0'
.\mvnw.cmd spring-boot:run
```

Second terminal:

```powershell
cd frontend
npm ci
node --test tests/quality-workflow.test.mjs
node .\node_modules\vite\bin\vite.js build
node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
```

Open http://localhost:5173/. A previous payments foreign-key/constraint warning and Surefire fork issue remain separate; stop and inspect schema errors rather than dropping data.

## Existing SO-0009 / WO-0008 status fix

1. Login as ADMIN. Open Production Workspace, select WO-0008 (SO-0009).
2. Click **Review and reconcile statuses**. The preview explains the proposed change. Confirm only if DLV-0008 really shows DELIVERED and the stock receipt is correct.
3. Expected: sales order COMPLETED if exactly one delivery has recorded dispatch evidence and DELIVERED; work order COMPLETED if each item has a matching receipt. No stock movement, payment, delivery or QA records are added or altered. A conflicting/missing dispatch record requires review; do not redispatch to fix a status. Refresh Sales Orders and Product Movements.

## New automated order test

1. Production Workspace → **Production routing templates**. Select a manufactured product (e.g. Solid Oak Dining Table). Enter one manufacturing operation per line, in order: Material Cutting, Table Assembly, Sanding and Finishing. Save routing. Do not add Final Inspection: it is created by the system.
2. Create and confirm a NEW sales order for that product. Confirm enough material stock using the existing BOM; if needed choose a product with a correct BOM. Existing unrealistic demo recipes are not corrected automatically.
3. Production Workspace: select confirmed order. Review BOM availability and shortages, then **Create manufacturing plan**. The plan creates work order, item, job and ordered operations together; all operations start PENDING. The workspace selects the new plan. Creating a duplicate plan is rejected. Missing template prevents plan creation; missing material allows planning but blocks issue/start.
4. Review material readiness. Confirm physical material issue once. The same transaction-based BOM issue and stock movement rules apply. Try to start before issue or skip earlier operations: rejected.
5. Start/complete each operation in Production Workspace; actual dates are recorded and job/item statuses derived. Completing the last operation creates the final QA handoff automatically, once. No manual job/stage/status entry needed. Work order stays IN_PROGRESS until all furniture items have approved stock receipts.
6. Quality Control: record final FAILED inspection (a defective criterion with remarks). Production Workspace: record correction; return to QA, re-inspect and PASS. Intermediate inspections optional, unresolved failures block progression. QA does not complete production work and production managers cannot approve QA.
7. Receive approved finished goods explicitly. Check stock + quantity once and ledger. All received items → work order COMPLETED; all manufactured lines fully received → sales order READY_FOR_FULFILLMENT. This is readiness for dispatch, not a stock reservation.
8. Schedule delivery, assign active driver, start delivery with driver account. Dispatch requires a confirmed order, matching manufactured receipts for ordered quantities and sufficient current stock. At dispatch sales order IN_TRANSIT; delivery confirmation sets it COMPLETED. Payment remains independent. No repeat stock deduction. Duplicate/ambiguous historic dispatches are blocked for manual audit.

## Compatibility / scope

- New plans are managed; old work orders are not retroactively regenerated. Legacy recovery links are under the selected old work order in Production Workspace. Draft order-line editing remains available under Sales Orders > View items > Manage draft lines. Legacy manual APIs remain for recovery; managed items/jobs/stages cannot be manually changed through them.
- One configurable ordered routing per manufactured product, copied into each new job. Duration estimates, template revision metadata, reservation/location stock, purchase receiving, pickup, partial QA/receipt/fulfillment, cancellation/returns, reports and mobile/GPS remain on backlog. All manufactured lines currently require order-specific receipt evidence; selling manufactured items from pre-existing unreserved stock requires the future allocation workflow. Reconciliation is explicit, not an automatic bulk data migration.
- This candidate is not a fully verified release. Java source parsing, selected Java type-check against temporary framework-interface stubs, an in-memory Java smoke scenario using fake repositories, JS/JSX parsing and the existing 9 Node quality tests passed locally. Full Maven/JPA/MySQL integration and Vite production build were not run: dependency registries unavailable here. The added Java tests must be run on the target machine. Existing test suite includes a Spring context test against the configured database, hence use a backup/copy.
