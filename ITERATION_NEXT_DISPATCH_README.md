# FurniFlow — Dispatch Stock Integration (development iteration)

## Scope
This incremental release fixes the confirmed missing link between driver dispatch and finished-product inventory. On `PENDING -> IN_TRANSIT`, the delivery service now issues one `STOCK_OUT` movement for each distinct ordered product, aggregating repeated lines. The movements, delivery status and `stockIssued` marker are written inside one Spring transaction. Subsequent `IN_TRANSIT -> DELIVERED` does not issue stock again. An older delivery already `IN_TRANSIT` but without a stock-issued marker will issue once when changed to `DELIVERED`, subject to available stock. Existing completed deliveries are **not** retroactively modified.

- Validates that a delivery has actual furniture order lines and an assigned driver before dispatch.
- Rejects dispatch if any item lacks sufficient stock. Transaction rollback is required for the whole batch.
- Uses existing per-product pessimistic locks in `ProductStockMovementServiceImpl`.
- Uses a delivery row lock to avoid concurrent status transitions double-issuing stock.
- Prevents creation of a second delivery for the same sales order.
- Disallows cancellation after physical dispatch via the generic form; returns require an explicit return-to-stock process (not yet implemented).
- Adds backend JUnit/Mockito unit tests for dispatch, repeated transitions, no lines, stock failure and duplicate scheduling.

## Safety before running
1. Back up your previous working project and the **furniflow database**.
2. Extract to a separate folder. Confirm DB settings in `src/main/resources/application.properties` and use the same existing database deliberately; `spring.jpa.hibernate.ddl-auto=update` may add a nullable `stock_issued` column to `deliveries`.
3. Run the backend tests: `./mvnw.cmd -Dtest=BusinessRuleUnitTests,DeliveryStockIntegrationUnitTests test` (Windows PowerShell: `./mvnw.cmd` or `.\\mvnw.cmd`).
4. Start Spring Boot, then React in `frontend`. Use a new small test order (one product, sufficient stock) and advance delivery from PENDING to IN_TRANSIT.
5. Verify exactly one new STOCK_OUT movement in Product Movements; mark DELIVERED and confirm no additional movement. Test insufficient-stock dispatch with a separate test order.

## Known limitations
- Tests added, but full Maven compilation and DB integration could not be run in the packaging environment. Validate before relying on this release.
- There is no reservation of stock at order confirmation, and no supplier purchase-order or make-to-stock manufacturing workflow.
- Dispatched delivery cancellation and returns require a controlled return/stock reversal workflow.
- The field is nullable so historical deliveries are not automatically interpreted as newly dispatched. Completed historical delivery data is not backfilled.
- Existing manual STOCK_OUT movements for a *pending or in-transit* delivery should be reconciled before transitioning it; this release cannot recognize manual deductions from before this marker was introduced.
