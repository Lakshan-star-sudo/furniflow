# FurniFlow — Iteration 4: Connected demonstration and production workspace

This package is a **development/demo build**. It is based on Iteration 3 with the existing Spring Boot backend and React frontend preserved.

## Changes

- The **Load demo products** button and its confirmation popup are gone. React renders products returned by the real `/api/products` endpoint automatically.
- On Spring Boot startup, `furniflow.demo.enabled=true` loads **28 catalogue items** (16 previous + 12 additional). The initializer is idempotent: it matches existing items by name and category and does not re-add opening stock on restart.
- Twelve products have **bundled photorealistic AI-generated renders** in `frontend/public/catalog/*.jpg`. These are illustrative reference visuals, **not actual photographed inventory or verified furniture models**. Remaining items retain local illustrated images. Product images can be replaced via the Product editor.
- Demonstration records, clearly marked `DEMO |`, are added for 5 suppliers, 5 customers, 7 raw materials, 4 supplier-material relationships, 5 quotations, 3 orders, 5 order lines, 2 work orders, 2 work-order items, production jobs/stages, a passed quality inspection, 3 invoices, 2 payments, and 2 pending deliveries. Previously existing records are retained.
- Seed material receipts and one issue to a work-order item are recorded through the stock-movement services.
- `GET /api/production/overview` returns a read-only, nested production tree (work order → furniture item → job → stage → quality check). ADMIN, PRODUCTION_MANAGER and QUALITY_SUPERVISOR can view it.
- New **Production Workspace** in React with work-order queue, manufacturing tasks, stages and inspection history. It is not a substitute for fully automated manufacturing logic.
- **Order Items** and **Work Order Items** screens expose the missing business links for creating production tasks. Production/quality roles now have read-only access to order line items.
- Quotation editor adds optional image and commercial terms; quotation list includes customer and validity date. **Preview / Print PDF** is available from each quotation row. Database `ddl-auto=update` adds optional quotation columns.
- Corrected quality-check form to use backend values `PASSED` and `FAILED`, not `PASS` and `FAIL`.
- Product stock-action controls follow backend permissions; sales staff cannot post inventory adjustments.
- Security log verbosity reset from TRACE to INFO.

## Start locally

1. **Back up the `furniflow` database** before using a new demo version. This build automatically inserts sample records into that database on startup.
2. Start MariaDB/MySQL.
3. In the `furniflow` directory, run `./mvnw.cmd clean spring-boot:run` in Windows PowerShell.
4. Watch for `[FurniFlow DEMO]` in startup logs; there should be no `APPLICATION FAILED TO START`.
5. In another terminal, `cd frontend && npm install && npm run dev`.
6. Open `http://localhost:5173` and sign in with an existing ACTIVE account.
7. To **disable any further demo seeding** later, set `furniflow.demo.enabled=false` in `src/main/resources/application.properties` (existing rows remain). Remove demo records deliberately; do not drop production business data.

## Multi-role acceptance tests

| Role | Account from earlier tests | Action | Expected |
|---|---|---|---|
| ADMIN | admin@furniflow.com | Open Overview | Five real dashboard aggregates appear; demo orders/invoices are included |
| ADMIN | same | Product Catalogue | 28+ products if old records exist; no seed button; photo cards + categories |
| ADMIN | same | Quotations | Open preview icon; customer, specs, validity, amount, image, terms; print |
| ADMIN | same | Deliveries | View all demo deliveries; assign an ACTIVE driver to a PENDING delivery |
| SALES_STAFF | testemployee2@example.com | Customers → Quotations → Sales Orders → Order Items | Can create and browse sales records; cannot see ADMIN dashboard |
| PRODUCTION_MANAGER | productionmanager1@example.com | Production Workspace | Work orders, items, linked jobs, stages and quality results visible |
| PRODUCTION_MANAGER | same | Work Order Items → Production Jobs → Stages | Able to create work item/task/stage where valid, see material stock |
| QUALITY_SUPERVISOR | qualitysupervisor1@example.com | Production Workspace / Quality Checks | Inspect stages marked COMPLETED; choose PASSED/FAILED; cannot edit materials |
| DELIVERY_DRIVER | deliverydriver1@example.com | My Deliveries | Only explicitly assigned deliveries shown; update own PENDING → IN_TRANSIT → DELIVERED |
| DELIVERY_DRIVER | same | `/api/payments` | 403 Forbidden |

Use each role's actual password (not included in the archive). **Do not reuse the test passwords in a deployed system.**

## Traceable demonstration walkthrough

1. **Customer/Quotation:** Find `DEMO | Lakeside Apartments` and its custom dining quotation. Check specification and proposed amount.
2. **Order/Order items:** Find the Lakeside `CUSTOM` sales order; its oak dining table and chair lines sum to the order total.
3. **Production:** Open Production Workspace; find the linked work order, oak table item, cutting/assembly/finishing stages and passed cutting inspection.
4. **Materials:** Check `DEMO | Kiln-dried Oak Timber`. Its opening receipt and issue to the work-order item are recorded.
5. **Finance:** Find the Lakeside invoice (PARTIALLY_PAID with a smaller payment), Perera resale invoice (PAID), and Horizon office invoice (UNPAID).
6. **Logistics:** An ADMIN assigns the PENDING demo delivery to the driver, who sees it under My Deliveries. Changing it to DELIVERED is final.
7. **Resale path:** Perera's outdoor furniture order has no manufacturing work order, illustrating direct purchased-for-resale sales.
8. **Customer prospect:** `DEMO | Walk-in Enquiry Customer` has a draft quotation and no sale.

## Known limitations — do not claim these are implemented

- Completed quality checks **do not** automatically create finished-goods stock receipts.
- Material requirements (BOM), purchasing, reservation, and automatic raw-material consumption are not fully automated.
- Quotations are not directly linked to accepted sales orders in the present database schema. The demo links them conceptually through the customer and matching specifications.
- The sample images are AI-generated demonstration renders, not authentic manufacturer photographs.
- The new dataset is intended for evaluation only; the full backend/frontend builds and end-to-end workflows still need local verification. Backend Maven compilation and frontend Vite build could not complete in the artifact environment due unavailable package registries.
- `furniflow.demo.enabled=true` is **not appropriate for production deployments**.
