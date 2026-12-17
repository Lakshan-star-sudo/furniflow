\# FurniFlow



FurniFlow is a web-based Enterprise Resource Planning (ERP) system designed for furniture manufacturing businesses. It integrates sales, production, inventory, purchasing, quality control, and order fulfillment into a centralized platform.



\## Key Features



\- Customer and sales order management

\- Bill of Materials (BOM)

\- Production planning and work order management

\- Automated production routing

\- Quality control and rework management

\- Raw material and finished goods inventory

\- Stock reservation and allocation

\- Supplier and purchase order management

\- Goods receiving

\- Payment management

\- Delivery and customer pickup

\- Order tracking and reporting

\- Role-based access control



\## Technology Stack



| Component | Technology |

|---|---|

| Backend | Java, Spring Boot |

| Frontend | React, Vite |

| Database | MySQL |

| Build Tools | Maven, npm |

| Testing | JUnit, Mockito |

| Version Control | Git, GitHub |



\## Project Structure



```text

furniflow/

├── src/          # Spring Boot backend

├── frontend/     # React web application

├── mobile/       # Reserved for mobile development

├── scripts/      # Supporting scripts

├── pom.xml

└── README.md

```



\## Getting Started



\### Prerequisites



\- JDK 17 or compatible newer version

\- Node.js and npm

\- MySQL

\- Git



\### Backend Configuration



Configure the following environment variables with your local MySQL connection details:



\- `DB\_URL`

\- `DB\_USERNAME`

\- `DB\_PASSWORD`



Example PowerShell configuration:



```powershell

$env:DB\_URL = "jdbc:mysql://localhost:3306/furniflow"

$env:DB\_USERNAME = Read-Host "Database username"

$env:DB\_PASSWORD = Read-Host "Database password" -MaskInput

```



Start the backend:



```powershell

.\\mvnw.cmd spring-boot:run

```



\### Frontend Setup



Open a separate terminal:



```powershell

cd frontend

npm ci

npm run dev

```



\## Testing



Run backend tests:



```powershell

.\\mvnw.cmd clean test

```



Build the frontend:



```powershell

cd frontend

npm run build

```



\### Latest Verification



\- Backend: 212 tests passed across separate test runs.

\- Frontend: Production build completed successfully.



\## Future Development



\- Android mobile application

\- Enhanced delivery and GPS tracking

\- Printable invoices and PDF exports

\- Improved invoice and payment automation

\- Further ERP workflow optimization



\## Project Status



Stage 13 — Final Release Candidate.



The current version represents an academic ERP project with ongoing potential for further development into a comprehensive manufacturing management solution.



\## Security



Database credentials must be configured locally and must not be committed to version control.



\## Author



Lakshan



Software Engineering Project

