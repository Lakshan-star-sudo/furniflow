# FurniFlow Web — Iteration 1

Responsive React + Vite ERP interface powered by the actual Spring Boot APIs. No mock API data.

## Prerequisites
- Node.js 20+
- Java 17, MariaDB/MySQL and the FurniFlow Spring Boot backend running on http://localhost:8080

## Start
```powershell
cd frontend
npm install
npm run dev
```
Open http://localhost:5173, sign in with an ACTIVE FurniFlow user's email/password.

Vite proxies `/api` to `http://localhost:8080` during development. Keep the Spring Boot process running.

## Backend integration patch
This package includes a small backend change:
- `GET /api/auth/me` — returns the logged-in user's safe `UserResponse` DTO (no password)
- a matching authenticated rule in `SecurityConfig.java`

You **must** use the accompanying patched backend for the frontend login to work.

## Current features
- Role-aware login and navigation (server enforces permissions)
- Live dashboards (admin) using all five dashboard endpoints
- Searchable records for sales, production, stock, quality, payments, and delivery modules
- Create/update/delete workflows for modules where backend permits
- Admin delivery driver assignment
- Driver-specific delivery board and progress updates
- Responsive desktop/mobile layout, loading/empty/error states

## Planned QA for next iteration
- Verify all create/edit form values against real backend validators and enum strings
- Improve rich workflows for quotation-to-order, material consumption, stock movements, payment collection and cross-entity links
- Add admin staff registration view, better analytics visualizations, and polish based on your testing
- Add mobile Android client and final report

## Important
- This is an early, testable iteration, not a production-ready release.
- HTTP Basic credentials are held in React state only and cleared on sign-out or refresh; do not use real credentials on untrusted networks. Use HTTPS for deployment.
- Never publish database secrets or user password hashes.
