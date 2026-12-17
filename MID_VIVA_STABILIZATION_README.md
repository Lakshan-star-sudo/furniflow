# FurniFlow — Mid-Viva Stabilization Update (2026-12-02)

## Start-up
This is an updated copy of the uploaded full FurniFlow source project. Your existing MariaDB `furniflow` database is **not** included or reset; existing test data should remain in your local database.

1. **Back up your existing project folder and database** before replacing files.
2. Extract this ZIP to a **new** folder; do not merge over a running project.
3. Backend (Windows project root): `mvnw.cmd spring-boot:run` (or `./mvnw spring-boot:run` in a compatible shell).
4. Frontend (inside `frontend`): `npm install` then `npm run dev`.
5. Keep your existing backend application.properties / DB credentials. Verify they are correct for your local setup.

`node_modules`, `target`, and frontend build outputs are generated dependencies and deliberately omitted from this deliverable. **All project source files, configuration, static catalogue images and mobile materials from the extracted source tree are included.**

## Changes
- Business-first language throughout key screens: product catalogue, sales-order help, payments, general registries, dashboard overview and production workspace.
- Dashboard KPI labels clarify that order totals span statuses and stock represents current stored quantities. The dashboard endpoints in the provided backend query live order, work order, invoice, payment, product and delivery repositories. Their correctness with your running DB must still be verified.
- Payment register now includes **current invoice balance** for each payment's invoice. This is *current* balance, not balance immediately after that historical transaction.
- Quality inspection: frontend blocks repeat submissions for an already-inspected stage; backend also rejects duplicate checks, using a row lock on the parent production stage to serialize submissions. Existing historical duplicates are **preserved**. Genuine reinspection following rework is not yet supported; create a formal rework feature in the final iteration rather than bypassing safeguards.
- Finished-goods receipt: backend provides read-only received item IDs; production workspace now displays **Already received** and prevents another click. It displays the next outstanding readiness requirement instead of allowing a predictable failure. The backend's unique receipt constraint remains in place.

## Mid-viva walkthrough: existing records (do not recreate)
1. ADMIN: Overview / Catalogue — 29 furniture products, manufactured vs resale.
2. SALES: SO-0006 Perera Home Furnishings, three product lines, LKR 145,900.
3. PRODUCTION_MANAGER: WO-0005 / ITEM-0005 / JOB-0005, completed manufacturing stages STG-0007–0010.
4. QUALITY_SUPERVISOR: passed final inspection for STG-0010. Point out independent inspection and traceability.
5. PRODUCTION_MANAGER: finished goods already received; movement #33 for one Solid Oak Dining Table.
6. ADMIN: INV-0006 LKR 145,900; PAY-0006 LKR 50,000; expected outstanding LKR 95,900.
7. DELIVERY_DRIVER: DLV-0006 delivered to Nugegoda.

## Honest limitations to mention if asked
- The Android delivery app is not evidenced as finished by these updates.
- Resale/finished goods stock *deduction on delivery* has not been established by the prior end-to-end test. Do not claim automatic stock reservations or dispatch deductions.
- Final inspection is still recognized through a stage-name convention in the backend; a formal `stageType=FINAL_INSPECTION` field is a future improvement.
- Current dashboard totals aggregate persisted data, but some old orders may have no linked line items. Dashboard values depend on database contents.
- You must run both backend and frontend and perform a brief role-based smoke test on Windows. Java full build and browser-based integration test could not be executed in this generation environment; JSX syntax was successfully parsed.

## Smoke test after replacing
- ADMIN: overview loads without errors; Product Catalogue green banner has no database/API references.
- ADMIN: Finance > Payments displays 'Current invoice balance' and INV-0006 outstanding LKR 95,900 (if data unchanged).
- QUALITY_SUPERVISOR: choose passed STG-0010; button reads 'Already inspected' and is disabled; earlier results remain in history.
- PRODUCTION_MANAGER: WO-0005 should show 'Already received'. A different pending item should show the missing readiness prerequisite.
- SALES: SO-0006 and product lines remain visible.

## Development advice
Avoid making additional demo records before the mid viva. After the presentation, implement proper rework/reinspection, typed manufacturing stages, invoice/stock fulfilment guardrails, and product inventory decrements upon controlled dispatch.
