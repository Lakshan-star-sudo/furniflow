# FurniFlow Product Source Edit Fix

- Product Catalogue > Edit product: Product Source selection is now enabled.
- Error messages from the product-save API are shown within the edit modal.
- Backend inventory safeguard remains unchanged: once any finished-product stock movement exists for a product, its source (MANUFACTURED/RESALE) cannot be switched. A new product record is the safe alternative if such a switch is necessary.
- All original project files and the previous delivery stock deduction changes are retained.

## Installation
1. Back up your current project and database.
2. Extract this ZIP into a new folder and open the `furniflow` project directory.
3. Run `npm install` in `frontend` if needed, then `npm run dev`.
4. Test changing the source on a newly created product with no stock movements.
5. Test changing the source on a product with existing movement history; the API should reject the attempt with a visible message.
