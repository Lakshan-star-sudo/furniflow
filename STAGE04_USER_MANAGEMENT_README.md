# FurniFlow Stage 04 — Persistent User Management

## Scope
This release extends the uploaded `FurniFlow_Stage03_With_Web_UI_Previews(1).zip`, keeping the existing manufacturing, inventory, QA, invoices, and delivery workflows intact. The user directory is no longer a frontend-only prototype. Reports and tracking remain explicitly marked as demonstration previews. The Android app and live location tracking are deferred.

## Implemented
- `GET /api/users` and `GET /api/users/{id}`: live staff directory, no password fields in responses.
- `POST /api/users`: staff account creation with validation, unique normalized email and BCrypt password encoding.
- `PUT /api/users/{id}`: update name, phone, email and role together in one transaction.
- `PATCH /api/users/{id}/role`: change role.
- `PATCH /api/users/{id}/status`: activate or deactivate.
- All endpoints are restricted to **ADMIN** in `SecurityConfig`.
- Block self-deactivation, self-demotion, and removing the last active administrator.
- Existing `User`, `UserRepository`, and `UserResponse` remain compatible with the prior database.
- User Management React page loads real account records and performs persistent operations through the existing authenticated API helper.
- Added `StaffManagementServiceTests` for critical business rules.

## Important warnings
- An admin cannot change their own sign-in email while authenticated. Other administrators can change that account email. Existing HTTP Basic auth is intended for local testing, not internet-facing deployment without HTTPS and a stronger session strategy.
- Staff update does **not** reset passwords. Password change/reset with audited administrator flow is reserved for a later security iteration.
- Cross-request last-administrator concurrency protection is not yet implemented; perform high-assurance administration operations serially. Database versioned migrations, audit logging, rate limits, and other hardening remain future work.
- No destructive user delete operation was implemented. Inactivate accounts to preserve references.
- Preview reports still contain hardcoded figures; the vehicle map is simulated.

## Run on Windows
1. Back up the existing database and code; extract this archive into a **new** directory.
2. Ensure MySQL/MariaDB and Java 17+ are available. Configure `src/main/resources/application.properties` for your local database (do not expose credentials).
3. From `furniflow`: `./mvnw.cmd clean test` (PowerShell: `.\\mvnw.cmd clean test`).
4. From `furniflow/frontend`: `npm ci`, then `npm run build`, then `npm run dev`.
5. Run backend from `furniflow`: `.\\mvnw.cmd spring-boot:run`.
6. Sign in as an existing admin and choose **User Management**. Test add, edit, activate, deactivate, and role changes. Verify re-login with new accounts and disabled-account rejection.

## Build verification in this environment
Java/Maven compilation and JUnit tests could **not** run here: the Maven wrapper needed to download Maven from a blocked external URL. Frontend build could **not** run here: `npm ci` had no cached `yallist` package and dependency download failed. These are **unverified**, not passing. Execute both commands locally before accepting the release as tested.

## Example API requests
`POST /api/users` (ADMIN Basic auth):
```
{"name":"Sample Staff","phone":"0700000000","email":"sample@example.com","password":"replace-with-secure-password","role":"SALES_STAFF"}
```
`PUT /api/users/2`:
```
{"name":"Sample Staff","phone":"0710000000","email":"sample@example.com","role":"SALES_STAFF"}
```
`PATCH /api/users/2/status`:
```
{"active":false}
```

## Next release
Stage 04 verification/regression → Stage 05 database-backed reports → business workflow improvements → mobile app and location tracking as final phase.
