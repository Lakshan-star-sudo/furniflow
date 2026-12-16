# FurniFlow Stage 05 — Quality Rework and Re-inspection

## Status
Development candidate based on Stage 04 ZIP; no existing project code intentionally removed. Backend build and frontend build MUST be run locally before production use. This environment has no cached Maven/npm dependencies, so these builds were not executed here.

## What changed
- `quality_reworks` new relational table stores one corrective task per failed inspection. Created automatically when an authorized QA inspection fails. Original QC rows remain immutable.
- A failed stage is NOT eligible for reinspection until the linked rework task has been completed with nonempty correction notes by ADMIN or PRODUCTION_MANAGER.
- Once corrective work is completed, QA / ADMIN can submit another inspection for the same completed stage. Each new failure produces its own rework record. Once latest QC passes, repeat inspection is prohibited.
- Completed QC stages cannot be edited or deleted through the production-stage update/delete APIs.
- Finished goods cannot be received if a stage's latest QC is failed or there are unfinished rework tasks. Existing unique receipt rules remain in place.
- React Quality Desk displays corrective tasks, completion notes, QA reinspection availability and full inspection history.
- Legacy failures: ADMIN may POST `/api/quality-reworks/recover-legacy-failures` ONCE after backing up MySQL. This idempotently generates OPEN tasks only for stages whose latest recorded inspection is FAILED, which lack that task, and whose work item has not already been received. The endpoint can be safely re-run: it returns the count created.

## API
- GET `/api/quality-reworks` — ADMIN, PRODUCTION_MANAGER, QUALITY_SUPERVISOR
- GET `/api/quality-reworks/stage/{stageId}` — same
- POST `/api/quality-reworks/{reworkId}/complete` body `{"completionNotes":"Replaced damaged joint and verified alignment"}` — ADMIN or PRODUCTION_MANAGER
- POST `/api/quality-reworks/recover-legacy-failures` — ADMIN only
- POST `/api/quality-checks?stageId={id}` — ADMIN or QUALITY_SUPERVISOR (as before)

## Getting started on Windows
1. BACK UP your existing `furniflow` MySQL database using MySQL Workbench or mysqldump. Keep Stage 04 ZIP intact.
2. Extract Stage 05 to a NEW directory, do not overwrite Stage 04. Start MySQL.
3. In `furniflow`, run `./mvnw.cmd clean test '-DforkCount=0'` in PowerShell (previous machine required forkCount=0). Expect all tests to succeed, not merely zero individual test failures. Investigate any schema error before going live.
4. Start backend with `./mvnw.cmd spring-boot:run`. With Spring `ddl-auto=update`, Hibernate attempts to create the new `quality_reworks` table. Check the startup log for SQL schema errors and inspect the table in MySQL. Do NOT drop existing tables to resolve a constraint error.
5. In `frontend`, run `npm ci`, then `npm run build`, then `npm run dev` (on machines with low RAM, close heavy applications first). Browser: http://localhost:5173.
6. Login as ADMIN or QUALITY_SUPERVISOR. Complete a production stage, record FAILED QC with reasons. Confirm exactly one OPEN task appears. Login as PRODUCTION_MANAGER / ADMIN, complete it with clear notes. Return to QA and record PASSED reinspection. Verify the historical FAILED row remains and the finished-goods receipt becomes available only when all other production checks are satisfied.
7. Test a second FAILED reinspection followed by another rework; test that a passed stage cannot be inspected twice; test that unauthorized sales/driver accounts cannot access rework APIs.

## Cautions and follow-ups
- This release does not fix the independent MySQL `payments` table errno 121 warning observed previously. Investigate with `SHOW ENGINE INNODB STATUS` and `SHOW CREATE TABLE payments` without destroying data.
- This release does not fix Surefire JVM native-stream crash on default forking; use `-DforkCount=0` for diagnostics, and investigate before final release.
- `ddl-auto=update` is still used by existing project; use reviewed SQL/Flyway migrations before deployment.
- `rework completion` records performed corrections; it is NOT automated material consumption or a supplier purchasing workflow. Those remain future stages.
- Android/location tracking is explicitly deferred to the final phase.
