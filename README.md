# FurniFlow

![Java 17+](https://img.shields.io/badge/Java-17%2B-orange)
![Spring Boot](https://img.shields.io/badge/Backend-Spring%20Boot-brightgreen)
![React + Vite](https://img.shields.io/badge/Frontend-React%20%2B%20Vite-blue)
![MySQL](https://img.shields.io/badge/Database-MySQL-4479A1)
![Status](https://img.shields.io/badge/Status-Final%20Release%20Candidate-lightgrey)

FurniFlow is a web-based Enterprise Resource Planning (ERP) system designed for furniture manufacturing businesses. It integrates sales, production, inventory, purchasing, quality control, and order fulfillment into a centralized platform.

[Key Features](#key-features) • [Technology Stack](#technology-stack) • [Project Structure](#project-structure) • [Getting Started](#getting-started) • [Testing](#testing) • [Future Development](#future-development)

## Key Features

**Sales & Order Fulfillment**
- Customer and sales order management
- Payment management
- Delivery and customer pickup
- Order tracking and reporting

**Production & Quality Control**
- Bill of Materials (BOM)
- Production planning and work order management
- Automated production routing
- Quality control and rework management

**Inventory & Purchasing**
- Raw material and finished goods inventory
- Stock reservation and allocation
- Supplier and purchase order management
- Goods receiving

**Access Control**
- Role-based access control

## Technology Stack

| Component | Technology |
| --- | --- |
| Backend | Java, Spring Boot |
| Frontend | React, Vite |
| Database | MySQL |
| Build Tools | Maven, npm |
| Testing | JUnit, Mockito |
| Version Control | Git, GitHub |

## Project Structure

```text
furniflow/
├── src/          # Spring Boot backend
├── frontend/     # React web application
├── mobile/       # Reserved for mobile development
├── scripts/      # Supporting scripts
├── pom.xml
└── README.md
```

## Getting Started

### Prerequisites

- JDK 17 or compatible newer version
- Node.js and npm
- MySQL
- Git

### Backend Configuration

Configure the following environment variables with your local MySQL connection details:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`

Example PowerShell configuration:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/furniflow"
$env:DB_USERNAME = Read-Host "Database username"
$env:DB_PASSWORD = Read-Host "Database password" -MaskInput
```

Start the backend:

```powershell
.\mvnw.cmd spring-boot:run
```

### Frontend Setup

Open a separate terminal:

```powershell
cd frontend
npm ci
npm run dev
```

## Testing

Run backend tests:

```powershell
.\mvnw.cmd clean test
```

Build the frontend:

```powershell
cd frontend
npm run build
```

### Latest Verification

| Area | Result |
| --- | --- |
| Backend | 212 tests passed across separate test runs. |
| Frontend | Production build completed successfully. |

## Future Development

- Android mobile application
- Enhanced delivery and GPS tracking
- Printable invoices and PDF exports
- Improved invoice and payment automation
- Further ERP workflow optimization

## Project Status

> **Stage 13 — Final Release Candidate.**
>
> The current version represents an academic ERP project with ongoing potential for further development into a comprehensive manufacturing management solution.

## Security

> Database credentials must be configured locally and must not be committed to version control.

## Author

**Kavisha Lakshan**  
Software Engineering Project
