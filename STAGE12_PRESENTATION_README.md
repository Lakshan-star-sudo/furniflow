# FurniFlow — Stage 12 presentation candidate

## Scope and safe upgrade
The tested Stage 11 backend (179 tests reported passing after the explicit Order import) and Android workflow (phone authentication, real GPS, dispatch and completion reported working after the HTTP 415 fix) are the baseline. Stage 12 deliberately avoids rewriting purchasing, production, QA, finance, inventory and reservation transactions on the eve of the presentation. It includes both local fixes, optional handwritten signature evidence, an Android visual redesign, web visual/wording cleanup and environment-variable overrides for DB credentials. This is a presentation candidate, not a claim of full production deployment readiness.

1. Stop the running Stage 11 backend and frontend. Keep the working Stage 11 source and Android project, including your local fixes. Export/back up your current MySQL database using Workbench or your normal backup method; do not delete it, reset it, or reseed data. A new nullable `proof_signature_png` TEXT field is added to `deliveries` by existing Hibernate schema update. Existing orders, proof records and stocks are retained; test the schema update and inspect the startup log. Verify a backup before changing a live database.
2. Extract the web ZIP into a new folder. From `furniflow` in external PowerShell, with VS Code closed during clean compilation:
   ```powershell
   .\mvnw.cmd clean test-compile
   .\mvnw.cmd surefire:test '-DforkCount=0'
   .\mvnw.cmd spring-boot:run
   ```
   Expected regression count: 194 tests (179 previous + 15 new). Do not ignore test or startup failures. The container could not run Maven with real dependencies or MySQL.
3. Separate PowerShell, from the same project's frontend:
   ```powershell
   npm ci
   node .\node_modules\vite\bin\vite.js build
   node .\node_modules\vite\bin\vite.js --host 0.0.0.0 --strictPort
   ```
4. Open the new Android project's directory containing `settings.gradle` in Android Studio. Gradle/SDK settings and application ID stay the same. Sync, build, run the debug `app` on the same phone. The original ZIP did not contain Gradle wrapper scripts/JAR; use your existing Android Studio Gradle distribution as in Stage 11. Install over the previous debug app with the same signing key, or reinstall only if needed. Keep the same trusted hotspot and use the laptop's current Wi-Fi IPv4 (`ipconfig`), not a stale IP from yesterday. Phone browser `http://<PC-IP>:8080/api/auth/me` should show the auth prompt before app login. Keep the local debug port restricted to the trusted network; do not expose it to the internet.

## Stage 12 acceptance — short, in this order
- Verify old data and order timeline on web as ADMIN. Confirm Sales Staff sees Sales and Delivery reports only. Check web layout at normal zoom, including reservation filter and delivery register.
- Use an existing unfulfilled, properly reserved test delivery if available, otherwise create ONE new STANDARD / DELIVERY order for a single resale chair from an available showroom. Record payment if needed; assign the active driver. Note the physical, reserved and available stock and delivery reference before dispatch. Do not reuse delivered or legacy unissued deliveries.
- Sign in on the Android device, verify header, summary cards, status filters, detail view, and navigation. Refresh assignments; start the pending delivery and confirm. Verify stock decreases once; start location sharing and verify a recent point on web. Test screen-off tracking and stop sharing if not already verified. Share only with consent, and avoid exposing home/private coordinates to a presentation audience.
- Complete handover: recipient optional, notes optional, signature optional. Have a consenting test participant draw a clearly nonblank test signature in the pad, or draw a clearly labeled non-identifying demo mark yourself. Test Clear signature first, then capture a new mark and confirm. Do not collect a real third party's signature without permission. Backend records actual completion time and driver. Web Deliveries > View signature shows saved image for this DLV. Order Timeline mentions captured signature; Android delivered history shows the recorded flag. Refresh/restart to verify persistence. Stock must not decrease again. Tracking disappears from active list. A signed delivery must not allow replacing its original proof via a repeated completion request.
- Check an existing unsigned delivered record (no signature shown); if time permits use another properly reserved test delivery and complete with no signature. Optionality is also covered in the new unit tests. Check a different driver cannot see other assignments or retrieve signature images. If a request fails, refresh state before retry; the app has no offline completion queue and may require re-entering handover information.

## Presentation plan (14 December 2026)
- 1 min: Explain problem, five staff roles and architecture: React + Spring Boot REST + MySQL + Android Java/GPS.
- 2 min: Sales Staff create/confirm an order with reservation, quotation/price and payment examples. Use already completed order history instead of waiting for manufacture in the viva.
- 2 min: Production Manager and QA Supervisor show a completed job and QA/rework evidence, then order timeline.
- 2 min: Sales assign the prepared pending test delivery; driver logs in on physical phone, dispatches, shares GPS; admin opens tracking map. Use only a consented non-sensitive demo location; a screenshot or recording is a fallback if networking fails, clearly identify it as recorded.
- 1 min: Driver completes handover with optional demo signature; admin opens saved evidence and shows stock and order synchronization. Finish with business reports and test result.
- Prepare accounts, IP address, charge phone, keep laptop connected, and keep a known-good Stage 11 folder and database backup. Have the existing 179-test result and the new result available. Avoid changing source again after acceptance unless a blocking defect is found.

## Technical and deployment limits
- Signature data is a bounded, validated 600×220 PNG, normalized server-side, not arbitrary file upload. It is stored only at the first successful assigned-driver completion in the existing transaction. The register returns a boolean; ADMIN/SALES_STAFF can fetch the image via `GET /api/deliveries/{id}/signature` (no-store). Driver sees only the captured flag. Legacy/unsigned records are not modified. Handwritten evidence is not independent identity verification or a certified digital signature. Restrict database/backup access, use HTTPS and define retention/deletion policies before real deployment.
- Existing defaults allow local DB setup. Set `FURNIFLOW_DB_URL`, `FURNIFLOW_DB_USER`, `FURNIFLOW_DB_PASSWORD` environment variables for deployment and use a least-privilege database account. Basic auth over debug HTTP is unencrypted; use TLS in deployment. Demo data seeding remains disabled by default. No public production deployment, release APK signing, session-token migration, versioned schema migration, backup restore drill, privacy retention policy or concurrent transaction stress run was performed here.
- Existing advanced items (automated backorder retry, partial fulfillment/QC, returns/credit notes, supplier payables, advanced purchasing documents, route history/ETA, offline completion) remain in the backlog. This release favors stability over introducing new cross-module business rules before the viva.
- Container validation: JDK parser checked all 243 backend and 4 Android Java source files; TypeScript parser checked 26 JS/JSX files; XML parsing and 21 frontend logic tests passed; six real JDK PNG-validation smoke cases passed. Fifteen new JUnit test methods cover optionality/PNG validation, first-completion persistence/no overwrite, no stock effects for invalid input, and image role authorization. Full real Maven, MySQL migration, Vite build, Android SDK compilation and visual/device acceptance are pending locally. Do not claim they passed until you run them.
