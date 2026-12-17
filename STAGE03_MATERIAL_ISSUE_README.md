# FurniFlow Stage 3 — BOM Material Issue

Built on Stage 2 (BOM planning) and Stage 1 (driver API authorization).

## Features
- `Material Issue` in the left navigation for ADMIN / PRODUCTION_MANAGER / QUALITY_SUPERVISOR. QA is read-only.
- Select an existing work order (WO) and preview aggregated BOM raw-material requirements, current stock and shortages.
- ADMIN / PRODUCTION_MANAGER can issue the entire work order's BOM **once**.
- Transactionally decreases raw-material stock and creates a `STOCK_OUT` ledger entry for each material, linked to a unique material-issue header.
- Protects against missing BOMs, insufficient stock, invalid quantities, non-pending/non-in-progress work orders, repeated issues, and historical manual issues.
- Pessimistic row locks on work orders and materials, consistent material lock ordering, and a database unique constraint on `material_issues.work_order_id`.

## Install & test on Windows
1. **Back up your Stage 2 source and MySQL/MariaDB database first.** Stage 3 creates a new table and changes stock levels during actual issues. Use a separate project folder.
2. In `furniflow`, run:
   ` .\mvnw.cmd "-Dtest=MaterialIssueServiceUnitTests,BomServiceUnitTests,OrderApiAuthorizationTests,BusinessRuleUnitTests,DeliveryStockIntegrationUnitTests" test `
3. If tests pass, run ` .\mvnw.cmd clean test `.
4. In `furniflow/frontend`, run `npm ci --no-audit --no-fund` (or `npm install` if no lockfile), followed by `npm run build` and `npm run dev`.
5. Run backend with ` .\mvnw.cmd spring-boot:run `.
6. Log in as ADMIN. Confirm a sales order containing a manufactured furniture product with a BOM. In Production Workspace, **plan manufacturing** for the confirmed order, creating a work order. Then open **Material Issue**, choose that work order, preview, and issue.
7. Verify `Raw Materials` stock and `Material Movements` ledger entries. Refresh and ensure the same work order cannot be issued twice.
8. Create a test BOM shortage to verify stock is NOT reduced when the issue is blocked.

## MySQL decimal precision IMPORTANT
BOM quantities allow 3 decimal places. The entity now requests `materials.quantity_in_stock` as `DECIMAL(16,3)`. An existing database created with scale 2 may not be automatically migrated by `spring.jpa.hibernate.ddl-auto=update`. Before testing with fractional units, check:

```sql
SHOW COLUMNS FROM materials LIKE 'quantity_in_stock';
```

If the type is `decimal(...,2)`, **after backing up your database**, run:

```sql
ALTER TABLE materials MODIFY COLUMN quantity_in_stock DECIMAL(16,3) NOT NULL DEFAULT 0.000;
```

Otherwise 2.008 m² could be rounded by the database. Check the actual table definition; do not run schema changes blindly.

## API
- `GET /api/material-issues/work-orders/{workOrderId}/preview` read preview / history
- `POST /api/material-issues/work-orders/{workOrderId}` issue all materials

## Scope / known limitations
- One full BOM issue per work order. Partial issuing, returns and revisions are not implemented. Work order edits after issue cannot retroactively update the issued quantities.
- BOM edits do not version/snapshot recipes. Do not edit a BOM while an issue is underway.
- Legacy work-order-item-linked manual STOCK_OUT records block new BOM issuing for the same work order, to avoid double deductions.
- Standalone manual raw-material stock movements still exist for receiving, stock correction and non-production purposes.
- Existing finished goods and delivery processes remain unchanged.
- The container environment could not execute the Maven tests or finish npm dependency installation. Do not treat this package as verified until the Windows commands succeed.
