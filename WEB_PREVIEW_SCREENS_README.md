# FurniFlow — Web Interface Preview Additions

This release is based on `FurniFlow_Stage03_WorkOrder_AutoItems_Fix.zip` and adds three **frontend-only prototype areas** for final-report interface screenshots.

## New screens
- **Delivery Vehicle Tracking** — illustrative road map, clickable delivery vehicle markers, driver cards, filtering and an assigned-delivery summary. The map does not show real GPS positions.
- **User Management** — sample staff directory with role badges, search, role filter, and locally interactive Add Staff/Activate/Deactivate prototype. No users are created or changed in the database.
- **Business Reports** — tabs for **Sales Report**, **Inventory Report**, and **Production Report**, with metrics, a small visual chart, formatted data tables, print view, and sample-CSV export. Values are illustrative, not pulled from live sales or inventory.

## How to run
1. Extract the ZIP into a **new folder**. Keep your current working version as a backup.
2. In the extracted `furniflow` folder, start the Java Spring Boot backend as usual (MySQL/MariaDB must be running). The Gradle-based Android app is separate.
3. Open another terminal in `furniflow/frontend`.
4. Run `npm install` (only if dependencies not installed), followed by `npm run dev`.
5. Open the local Vite URL, typically http://localhost:5173.
6. Sign in as **ADMIN**. New pages are in the sidebar under **PLANNED INTERFACES**. The vehicle-tracking preview is also visible to **SALES_STAFF**.
7. For reports, click each of the three tabs and capture one screenshot of each report.

## Screenshot checklist
- User Management Interface: open the User Management page.
- Delivery Vehicle Tracking Interface: open the Delivery Vehicle Tracking page.
- Sales Report Layout: open Business Reports > Sales Report.
- Inventory Report Layout: open Business Reports > Inventory Report.
- Production Report Layout: open Business Reports > Production Report.

## Important report integrity notes
All these new screens are **UI prototypes** using **example data**. They are useful as *proposed interface/report layout designs*. They do not demonstrate finished production features. Do not claim live GPS, persisted user management or live financial reporting until the actual backend integrations are implemented and tested.

## Changes
- Added `frontend/src/ProjectPreviewPages.jsx`
- Added `frontend/src/project-preview.css`
- Updated `frontend/src/main.jsx` to import/render new screens and show sidebar links for admin/sales users.

No existing backend Java source or database schema was changed.

## Validation
JSX parsing checked for both modified .jsx files. Full `npm run build` was not executable here because package installation stalled in the tool environment. Android Studio and the Java backend are not required to display the new sample-only interfaces, but existing web login does require the backend to run.
