# Stage 09 — Order Timeline and Stage 08 follow-up

Baseline: Stage 08 Inventory and Roles candidate; browser workflow completed by user, with noted reservation UX and role issues. This release is a testing candidate, not a fully verified production deployment.

## Implemented
- ADMIN and SALES_STAFF can open Order Timeline from Workspace or Sales Orders > View items > View order timeline. Finance information is deliberately not exposed to production managers, QA or drivers through this endpoint; existing departmental views remain unchanged.
- Timeline is a read-only projection of the selected order's linked quotation, order, work orders, material issues, shortage-linked purchasing and supplier receipts, production stages, QC and corrective work, finished goods receipts, inventory events/reservations, invoice/payments, delivery and collection. No historical statuses, stock or payments are changed by opening it.
- Uses persisted dates and actors where present. Historical undated records are shown as current evidence with “Time not recorded”; a scheduled or planned date is not represented as actual completion. Newly scheduled/dispatched/delivered records receive server-generated nullable timestamps and staff identity. Historical fields remain null. Exact historical order confirmation/approval timestamps, operation actors, full audit of changes, actor stamps for payments, and assignment/reassignment history remain outstanding; this is not an immutable full audit log.
- Sales Staff can list/schedule deliveries, assign active drivers and edit pending date/address via a dedicated schedule endpoint. Sales Staff cannot use generic delivery status updates or driver-only status updates. The driver ownership check remains unchanged. Pending schedule edits do not touch inventory/status. ADMIN retains its existing exception permissions.
- Sales order count now shows product lines and total units. Stock readiness is separate from the lifecycle status (confirmed backorders remain CONFIRMED), with advisory available/required quantities, alternative showrooms, and a disabled collection button until the exact reservation at the selected showroom exists. Backend reservation/consumption checks remain authoritative. Inventory active reservations show all by default, with explicit selected-order filter and empty-state text. Clears stale success messages on failed sales actions.
- Automatic reservation policies from Stage 08 are preserved. Backorders require an explicit reserve/retry after physical stock is available; automatic queue priority and fulfillment status persistence are future work. No fake transfers or automatic physical handover.

## Run on Windows
Stop old backend and frontend, back up current project and MySQL DB, extract to a new folder. No dependency versions changed. Nullable columns on deliveries (scheduled_at/by, dispatched_at/by, delivered_at/by) are added by existing Hibernate update setting; inspect startup schema logs and do not drop tables if a migration fails.

From external PowerShell (VS Code closed if auto-build interferes):

```powershell
.\mvnw.cmd clean test-compile
.\mvnw.cmd surefire:test '-DforkCount=0'
.\mvnw.cmd spring-boot:run
```

Separate terminal in frontend:

```powershell
npm ci
node .\node_modules\vite\bin\vite.js build
node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
```

## Fast acceptance test
1. Sales Staff: Order Timeline -> SO-0010 (completed manufactured order); verify manufacturing, QA failure/rework/pass, receipt, invoice/payment, delivery current status. Older date/actor fields may be missing; do not alter history. Check SO-0014 pickup/cancellation/reservation events separately. No stock/payment changes after refreshing timeline.
2. Sales Staff: open a backorder (e.g. SO-0015 if still active); verify awaiting stock/collection disabled and product lines/units. Location Inventory > Order reservations shows all active entries; selected-only filter explicitly states no matches. Before creating another order, verify showroom availability and alternatives.
3. Sales Staff: schedule a new delivery for an eligible order with reserved stock; edit pending date/address and assign driver. Driver: only own assignments; start and complete delivery. Sales: verify timeline shows actual new dispatch and completion timestamps and actor. Stock must decrease exactly once. Sales may not dispatch via API or access driver-only route.
4. Run full Maven suite and Vite build. Verify QA and Production Manager still use existing workspaces; driver cannot access general order timeline. Stage 09 adds 17 backend test methods (13 MVC authorization, 4 timeline tests), and five frontend logic tests.

## Local validation performed during packaging
232 Java files parsed with Java 17 compiler API; selected actual entities, repositories, timeline/delivery/lifecycle services and controllers compiled against temporary minimal framework API stubs (not a Spring integration build); in-memory timeline and delivery timestamp smoke checks passed; 23 JS/JSX files parsed using TypeScript parser; 14/14 Node frontend logic tests passed. Maven dependencies and npm packages unavailable in packaging environment (registry DNS resolution failed), so full Maven/real Spring, MySQL migration, Vite build, browser and cross-role tests remain required locally. Stub files are not included in the application.
