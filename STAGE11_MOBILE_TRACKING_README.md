# FurniFlow — Stage 11: mobile deliveries and location tracking

## Install without losing data
Back up the existing `furniflow` MySQL database and Stage 10 source first. Extract this release into a new folder. Keep your existing database and credentials; no records are deleted or reset. Hibernate `ddl-auto=update` adds seven nullable columns to `deliveries` (five latest-position fields, two handover fields). Verify schema update and persistence on your machine. Sample business-data seeding now defaults to false; existing seed records remain. A new empty database still requires the existing initial-administrator setup. Do not import a fresh demo database over your working one.

Use external PowerShell, from the `furniflow` folder:
```powershell
.\mvnw.cmd clean test-compile
.\mvnw.cmd surefire:test '-DforkCount=0'
.\mvnw.cmd spring-boot:run
```
In a separate PowerShell:
```powershell
cd frontend
npm ci
node .\node_modules\vite\bin\vite.js build
node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
```
Verify backend startup on port 8080, and open the web workspace on port 5173. Keep the same existing user accounts.

## Android driver app (separate ZIP)
Open the folder containing `settings.gradle` in Android Studio. Retains Java 17, AGP 8.7.3, Gradle 8.9, compile SDK 35, min SDK 24; target SDK 34 for current foreground-location requirements. Like the supplied prototype, the ZIP has wrapper properties but no wrapper JAR or scripts; use Android Studio's Gradle distribution setup, or an installed Gradle 8.9 distribution. Sync, choose `app` and run the debug variant. Install Android SDK 35 if prompted. No external map SDK, Firebase, or Google API key is required.

Server address on the sign-in page:
- Android Studio emulator: `http://10.0.2.2:8080`.
- USB-connected Android phone: run `adb reverse tcp:8080 tcp:8080` with the phone authorized; enter `http://127.0.0.1:8080`. Run adb from Android SDK platform-tools if not on PATH.
- Trusted local Wi-Fi: use `ipconfig` on the PC and enter `http://<PC-LAN-IPv4>:8080`. Both devices must be on the same LAN; permit TCP 8080 only on the trusted private network if necessary.
- Production: configure trusted HTTPS on the backend/reverse proxy and use the HTTPS address. HTTP is allowed only in debug builds for controlled local use; Basic auth over HTTP is not encrypted. Never expose the local development server to the public internet.

## Acceptance test
1. ADMIN and SALES_STAFF should see Business Reports and Delivery Vehicle Tracking. Sales has only Sales and Deliveries report tabs; finance, inventory (raw material report), production and purchasing endpoints remain denied. Sales still has its existing product/location stock and invoice/payment workflows.
2. Sales: create a **STANDARD / DELIVERY** sales order for one resale chair from a showroom with verified available stock. Confirm, verify reservation, record payment as needed. Schedule delivery and assign an active driver. Do not dispatch from the web.
3. Android: sign in with that driver's existing email and password. Verify the same DLV reference, actual customer, date, address and furniture quantity. Non-driver or inactive accounts must not sign in. Other drivers' assignments must not appear.
4. Select the pending delivery, physically confirm loading in the controlled scenario, and start delivery. Web status becomes IN_TRANSIT, stock is deducted once using the existing Stage 08 reservation transaction. Tracking requires separate consent and location/notification permissions. Allow location while using the app (precise preferred); keep device Location enabled. The foreground service runs with an ongoing notification, including when the screen is off.
5. On web, open Delivery Vehicle Tracking. It polls every five seconds and shows only active delivery positions, with accuracy, device fix time and server receipt time. A driver without a fix has no invented location. Click Show map to opt in to an OpenStreetMap view (internet required; coordinates sent to that provider). If offline, coordinates and timestamps still work. Android can open the destination in an installed maps app. Emulator Extended Controls > Location can supply a test location; this is emulator simulation, not proof of physical GPS accuracy. Test a real phone for actual GPS.
6. Stop sharing from Android or notification; server clears the latest position if reachable. Resume sharing, then confirm delivery with optional recipient and notes. Verify DELIVERED and actor/time/handover on web Deliveries and Order Timeline. The delivery disappears from active tracking; coordinates are cleared and stock is not deducted again. Re-login/restart and verify status/notes persisted.
7. Test denial of location permission, no connection, invalid credentials, stale fix, sign-out, notification stop, delivery completion, different driver login, sales cannot dispatch, finance reports denied to sales. When network drops, GPS positions become stale after 60 seconds; no fake live status. Android does not queue historical fixes or silently mark delivered offline. Check state via refresh before retrying failed status requests.

## Technical design and limits
- `GET /api/tracking/active` is ADMIN/SALES_STAFF only. `POST /api/tracking/{id}/location` and `/stop` require active assigned DELIVERY_DRIVER; updates require IN_TRANSIT. Pessimistic delivery row locking is reused; invalid coordinates, unreasonable accuracy, old/future fixes rejected; out-of-order/duplicate fixes ignored. No inventory writes in GPS service.
- Latest point only, not journey history. No location is shared before explicit consent or after successful completion. Explicit stop clears the server point if connected; on abrupt termination or failed stop it may remain as a stale last-known point until stop/completion. No always-on, boot-start or hidden tracking. Phone coordinates are device-reported, not independent vehicle telemetry or anti-spoof evidence.
- Handover uses existing authorized status transaction with optional recipient/notes, actor and server timestamp; no duplicate stock issue or replacement proof on repeated completion. This is driver-attested receipt, not customer signature/photo evidence. Signature/photo capture, offline queues, GPS route history, ETA and road-routing remain future work.
- Existing schema changes and full real integration must be validated locally. The container has no Android SDK/Gradle/Maven dependency cache for a complete build. Java syntax, selected backend type-check using framework stubs, tracking smoke checks, XML parsing, frontend syntax/relative imports and 21 frontend logic tests passed. New backend tests added (18 test methods; local execution pending). No APK or fully tested deployment is claimed. Release security/TLS, production database credentials, data retention and additional concurrency tests are Stage 12 tasks.
