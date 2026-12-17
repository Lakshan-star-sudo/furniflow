# FurniFlow Stage 05A — Final Product Quality Control (candidate)

Based on FurniFlow_Stage05_Quality_Rework_JSX_Fixed. The project remains Spring Boot / MySQL / React. No new database tables or persistent columns are introduced by this change. Existing quality checks, reworks, users and stock receipt records are retained; no migration deletes data. Back up the database before running the candidate. Do not start a second backend against the same DB or port.

## Workflow
1. Production Manager: use the existing Production Stages, Production Jobs and Work Order Items screens to finish the operations, jobs and item (COMPLETED). Cutting, assembly, finishing etc. do not require independent QC unless an optional inspection is requested. Intermediate failures already recorded must be corrected and re-inspected before final QC.
2. Production Workspace: select the work order. If no completed final-inspection marker exists, use **Send to final inspection** on the completed furniture item. This creates a completed Final Inspection marker (meaning manufacturing handoff, NOT quality approval), or completes an existing pending final marker. If a completed final marker already exists the item automatically appears in the ready queue when all required manufacturing operations, jobs and the item are completed. Older items with multiple final markers retain them all; all must pass before stock receipt.
3. Quality Control: select Inspection queue -> Inspect. Assess dimensions, structural stability, surface finish, assembly/joints, and customer specifications for the entire quantity. Select Pass, Fail, or Not applicable (explanation required). At least one criterion must apply. Any failed criterion determines FAILED automatically. Enter actual defect notes (maximum 140 characters) and submit. The five results are persisted in the existing inspection remarks field (prefix `[Final QC: ...]`), not a separate database column. History shows the stored values. Older inspections do not have this prefix and are preserved.
4. Failed inspection creates a corrective task. Production Manager opens Production Workspace -> Corrective work queue, records the work performed, then clicks Complete corrective work. Quality Supervisor has read-only access to rework in Quality Control; a completed corrective task does not itself approve a product.
5. Quality Control -> Inspection queue -> Re-inspect. Record the checklist again. A further failure creates another task. A pass preserves all old failed records, then enables the existing controlled finished-goods receipt subject to all release rules.
6. Production Workspace -> Receive approved finished goods. Quantity is received once. Receipt is separate from QA approval. Before receipt, all existing inspection failures and open rework must be resolved and final approval must be recorded. Test duplicate receipt attempts and unauthorized operations. Existing general stock movement functionality is unchanged.

## Local validation on Windows
Extract to a new folder and stop old Vite / Spring Boot processes. Keep the Stage05 corrected folder unchanged. Back up MySQL. From furniflow:

```powershell
.\mvnw.cmd clean test '-DforkCount=0'
.\mvnw.cmd spring-boot:run
```

Use another PowerShell in frontend:

```powershell
npm ci
node --test tests/quality-workflow.test.mjs
node .\node_modules\vite\bin\vite.js build
node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
```

Open http://localhost:5173/ only after backend and frontend startup succeed. The direct Node invocation is intentional because this PC previously showed silent exits from npm-run Vite commands. If the port is in use, stop the confirmed old instance first. Do not drop existing tables.

## Regression checks
- QA cannot inspect an unfinished batch even if a final marker exists; production cannot approve QC via the API.
- Missing/contradictory checklist is rejected by the server. Optional inspections do not become mandatory. A recorded intermediate failure does block final QC.
- Final failure creates corrective work; QA cannot complete it, production cannot approve QC. Reinspection is blocked until the latest failure's work is completed.
- After a new checklist-based final inspection, changes to the item quantity/status, jobs and stages are rejected through those management services. Corrections use the rework process. Legacy rows are not retroactively frozen. New intermediate checks are blocked after the new final inspection begins.
- Verify history survives reload, stock is unchanged on failure, successful receipt increases inventory by the work-order item quantity and duplicate receipt is rejected.
- Check QA as QUALITY_SUPERVISOR and correction completion as PRODUCTION_MANAGER, not just ADMIN. Admin can exercise both for testing.

## Limitations / compatibility decisions
- Inspection is per work-order item (batch). Partial pass, partial receipt, unit-level serial tracking, scrap and cancellation/reopening are future enhancements. A failed unit requires batch rework for now.
- Final marker names recognised: Final Inspection, Final Quality Inspection, Final Quality, Final QC (case-insensitive exact names). Other historic names can remain optional stage records; no automatic renaming. The handoff uses existing stage storage.
- Final-inspection readiness is computed from existing production data. No scheduled processes and no new inventory movements from QC itself.
- Existing failed stages without rework may require the existing administrator recovery endpoint `/api/quality-reworks/recover-legacy-failures` (POST); it preserves original checks. Review legacy records before recovery.
- The previously observed payments schema warning and default Surefire fork issue are not fixed here. This release does not address general ERP stock reservations, purchase orders, reports, the mobile app, or vehicle tracking.
- Validation in the packaging environment: JDK compiler syntax parser for all Java sources, TypeScript JSX parser for all frontend JS/JSX, nine dependency-free Node workflow tests. Maven / npm registries are not reachable here; Java unit/security tests, Vite production build, MySQL runtime, browser and concurrent-transaction behaviour must be checked locally. No claim of a fully verified release.
