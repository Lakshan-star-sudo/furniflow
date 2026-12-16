# FurniFlow — Iteration 2 (workflow clarity)

## Improvements in this package
- Contextual operational explanations for customers, quotations, orders, products, production and stock movements.
- Material and product stock movement tables resolve names from the existing API while retaining stable reference IDs, including when names duplicate.
- Production and finance tables resolve linked references where API permissions permit.
- LocalDateTime timestamps are displayed as readable day/month/year and hour/minute without inventing timezone offsets.
- Material and finished product movements can be filtered by start/end date locally (on the records returned by existing APIs).

## Still requires backend workflow integration
- Full quotation specifications (line items, optional pictures, validity, tax/discount, payment and delivery terms) and PDF output.
- Quote acceptance/confirmation to sales order with associated traceable links.
- Production release, consumption, quality approval and *idempotent* finished-goods receipt into stock.
- Production jobs/stages logging details beyond current limited backend fields.
- Supplier/material purchase order integration and user acceptance tests.

This is an intermediate functional iteration, not the final validated ERP. Do not treat illustrative business guidance as completed automation.
