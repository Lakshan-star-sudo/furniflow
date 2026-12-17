# Stage 3 workflow fix — Automatic Work Order Items

This patch builds on Stage 3 Raw Material Issue. It does not change BOM mathematics, issue transactions, or inventory quantities by itself.

- New work orders automatically allocate the remaining quantities of manufactured lines on their linked sales order. Resale products are skipped.
- A pre-existing PENDING work order with missing manufacturing items can be repaired via `POST /api/work-orders/{id}/populate-items` (Admin or Production Manager only). It allocates only unallocated quantities and doesn't overwrite existing work-order items.
- The Material Issue screen presents a **Populate missing items** action when the selected work order reports it has no manufacturing items.
- Repeated requests do not create duplicate allocations after the ordered quantity is allocated. Completed/non-pending work orders cannot be backfilled.
- Includes JUnit/Mockito tests and the `mock-maker-subclass` Mockito test configuration for Windows Java 17.

## Run

From `furniflow`:

```powershell
.\mvnw.cmd clean test
```

In `frontend` run `npm ci` if node_modules is missing, then `npm run dev`.

## Fix existing WO-0007 / SO-0008

Open Material Issue, select WO-0007, then click **Populate missing items**. The BOM stock preview should then list the materials needed for its manufactured furniture lines. Check the quantities before clicking **Issue materials to production**. No stock is deducted by the Populate operation.

## Safety and limitations

Back up your database before testing. This is a code change requiring local Maven and browser verification. It does not add advanced manufacturing reservation/MRP or allow reallocation of work-order lines already allocated elsewhere. For legacy work orders with a nonempty but incomplete list of work-order items, use the API endpoint explicitly to populate missing lines.
