# FurniFlow Stage 07 — Sales, pickup and advances

Candidate built on Stage 06 source and its reported successful local acceptance. Back up the existing MySQL database and extract to a new folder. Existing records are not rewritten. Hibernate creates nullable order/quotation fields and the new quotation_lines table on startup (current project's ddl-auto=update). Review schema startup logs; do not drop existing tables.

## Run
Use a separate PowerShell with VS Code closed to avoid the earlier class-loading symptoms:

```powershell
.\mvnw.cmd clean test-compile
.\mvnw.cmd surefire:test '-DforkCount=0'
.\mvnw.cmd spring-boot:run
```

In frontend directory in a separate terminal:

```powershell
npm ci
node .\node_modules\vite\bin\vite.js build
node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
```

## Quick acceptance test
1. Quotations → New quotation. Choose a customer and existing product, quantity and price. Set DELIVERY and e.g. LKR 3,500 delivery fee. Save draft, approve as ADMIN (simulate customer acceptance). Quote total must be furniture subtotal + fee. Print preview lists the agreed lines and fee. Approved quote cannot be edited; Revise as new creates a separate draft requiring approval.
2. Convert to order from quote register, choose showroom, required date and order type. Confirm copied lines/total, ensure a second conversion is unavailable/rejected. Confirm the order. From Sales Orders → View items, record an advance of a small amount. Verify one invoice exists with full agreed total and PARTIALLY_PAID; remaining balance = total minus payment. Overpayment must be rejected; subsequent advances reuse invoice. Standard Payments handles later settlement.
3. Create a separate direct CUSTOMER_PICKUP order for a resale product with enough global stock, or manufacture/QA/receive a manufactured product using the existing workflow. Fee must be zero. Confirm order. Delivery scheduling must exclude/reject pickup. From Sales Orders → View items → Confirm customer collection, enter physical handover evidence. Verify order COMPLETED and stock decreased by ordered quantity once, no delivery created; repeat collection rejected. Record payments separately if required. Verify outgoing Product Movements ledger and collected timestamp/user/notes.
4. Test a delivery order and ensure driver assignment, dispatch and delivered lifecycle still works, with the delivery fee included in invoice but never in stock quantity. Verify old delivered orders retain their original totals/statuses. Test driver/production manager cannot call sales collection/advance APIs.
5. Run existing purchasing, production and QA regressions. Do not use real customer orders for tests.

## Scope / limitations
- Manual agreed delivery fee including zero; tariffs/distance pricing later. No tax calculation changes. Legacy approved text-only quote can only be manually linked at matching total; structured quote is required for automatic line conversion. Legacy amounts are not retrospectively corrected.
- Pickup inventory is still global, not showroom-specific. Staff must physically verify goods at selected showroom; reservation, transfers, order-level stock allocation and return workflow are Stage 08. Existing manufacturing receipt guard remains; ready-made resale can be collected from stock, manufactured products still require recorded production receipts under existing rules.
- No payment gateway: advances record money already received. Payment status independent from collection/delivery. Existing credit policy unchanged; no minimum deposit mandated yet.
- Stage 06 receipt automation/printable POs and supplier finance noted in DEVELOPMENT_BACKLOG.md, not changed in this stage.
- Validation in authoring environment: Java syntax parser, selected Java type-check with framework stubs, in-memory sales/manufacturing/purchasing smoke runs, JSX syntax parser, existing Node tests. Real Spring/JPA/Maven and Vite builds and database/browser integration must be run locally. 16 new JUnit/authorization tests added, not executed here; old quote/order-line tests updated to use locked repository lookups. No tests disabled.
