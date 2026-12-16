# FurniFlow Iteration 3 — Unified Furniture Catalogue

## Included

- Product origin `MANUFACTURED` or `RESALE` in the existing Product entity; old records with null values are treated as manufactured.
- One catalogue with category, item reference, price, stock, image and description.
- Card and table views, free-text search, category and origin filters.
- 16 bundled **illustrative SVG** product images and sample products (not actual product photography).
- Admin-only `POST /api/products/demo-seed` to populate example products once. Repeat requests skip matching names/categories.
- Seeded opening inventory is recorded via existing `STOCK_IN` product stock movements. The movement remarks explicitly identify it as demo opening balance, not a manufacturing/QA transaction.
- Product stock changes through the existing `/api/product-stock-movements` API, with an explicit remarks/reason field.
- Existing backend entities, controllers, and modules retained.

## How to test

1. Extract to a separate folder, not on top of your production/original source.
2. Run backend in the project root using `./mvnw.cmd clean spring-boot:run` on Windows.
3. In `frontend`, run `npm install` then `npm run dev` (your npm script-shell workaround may be needed again).
4. Sign in as ADMIN. Navigate to **Inventory → Product Catalogue**.
5. Click **Load demo products** to create up to 16 sample products. This modifies your connected database, so use your demonstration database or a backup.
6. Verify card/table views, search and category/source filters, images, editing, and stock movement recording.
7. Verify that manually created resale items do not create production work orders automatically.

## Known limits

- Images are references to files under the React frontend `public/catalog/`, or URLs supplied by staff. No binary image upload endpoint exists yet. Bundled images are illustrations, not photographs.
- Manufacturing completion and QA acceptance do not yet automatically increase product stock. That requires a separate backend transaction linking work order completion, QA and an idempotent finished-goods receipt.
- Opening inventory demo entries are sample data; these are not purchases or completed manufacturing lots.
- This archive could not be compiled or installed automatically in the artifact environment because Maven/npm dependency downloads were unavailable. Validate locally before using it for assessment.
