# LoanFlow — Loan Origination & Processing Service

LoanFlow is a production-grade, event-driven microservices system designed for processing loan applications through a structured lifecycle: **Submission → Review → Underwriting → Decision**. 

Transitions between lifecycle stages are driven by Kafka events, ensuring loose coupling, high scalability, and robust audit trails.

---

## Technical Stack

- **Languages & Frameworks**: Java 17, Spring Boot 3.3.5, Spring Cloud Gateway 2023.0.3
- **Data & Migration**: PostgreSQL 16 (three independent databases), Flyway for schema migrations
- **Messaging**: Apache Kafka (event serialization via JSON, key-based partitioning for ordering guarantees)
- **Security**: Spring Security 6 (JWT authorization, role-based access control: `BORROWER`, `LOAN_OFFICER`, `UNDERWRITER`)
- **Containers & Orchestration**: Docker, Docker Compose, Kubernetes (EKS deployments)
- **CI/CD**: Jenkins Pipeline

---

## Architectural Diagram

```
                              ┌──────────────────┐
                              │    API Gateway   │  (Spring Cloud Gateway)
                              │    Port 8080     │
                              └────────┬─────────┘
                                       │
                ┌──────────────────────┼──────────────────────┐
                │                      │                      │
         ┌──────▼──────┐        ┌──────▼──────┐        ┌──────▼────────┐
         │ auth-service │        │ loan-service │        │ underwriting- │
         │ Port 8081    │        │ Port 8082     │        │ service       │
         │              │        │               │        │ Port 8083      │
         └──────┬───────┘        └──────┬────────┘        └───────┬────────┘
                │                       │                         │
                │                ┌──────▼──────┐                  │
                │                │    Kafka    │◄─────────────────┘
                │                │  Cluster   │
                │                └─────────────┘
                │                       │
         ┌──────▼───────┐        ┌──────▼────────┐        ┌───────────────┐
         │   auth_db    │        │    loan_db    │        │underwriting_db│
         │ (PostgreSQL) │        │ (PostgreSQL)  │        │ (PostgreSQL)  │
         └──────────────┘        └───────────────┘        └───────────────┘
```

---

## Repository Structure

```
loanflow/
├── pom.xml                          # Parent POM (Dependency management)
├── docker-compose.yml               # Local infra: Postgres (x3), Kafka, Zookeeper
├── Jenkinsfile                      # Jenkins CI/CD declarative pipeline
├── common/                          # Shared library (DTOs, JWT verification, Exception handling)
├── api-gateway/                     # Spring Cloud Gateway (Port 8080, handles JWT validation & routing)
├── auth-service/                    # Authentication microservice (Port 8081, issues JWTs)
├── loan-service/                    # Core Loan microservice (Port 8082, manages loan records & states)
├── underwriting-service/            # Underwriting microservice (Port 8083, consumes events & scores loans)
└── k8s/                             # Kubernetes manifests (Namespace, Secrets, Deployments, Services)
```

---

## Core Lifecycle State Machine & Event Flow

The system coordinates transitions across the following statuses:

`SUBMITTED` ──(assign)──► `IN_REVIEW` ──(send to underwriting)──► `UNDERWRITING` ──(auto-eval)──► `APPROVED` / `DENIED` / `REFERRED`

### Kafka Integration Details

| Topic Name | Producer | Consumer | Purpose | Key |
|---|---|---|---|---|
| `loan.submitted` | `loan-service` | `loan-service` (logging) | Logs new submissions for auditing | `trackingNumber` |
| `loan.sent-to-underwriting` | `loan-service` | `underwriting-service` | Triggers credit scoring evaluation | `trackingNumber` |
| `underwriting.decision-made` | `underwriting-service` | `loan-service` | Delivers the evaluation decision | `trackingNumber` |

> [!NOTE]
> All Kafka producers are configured with `enable.idempotence=true` and `acks=all` for reliability.
> Message partition key is set to the `trackingNumber` of the loan, guaranteeing sequential ordering of events for any given loan.
> Dual-writes (DB update + Kafka publish) in `loan-service` are secured via the **Transactional Outbox / Event Listener pattern** (`@TransactionalEventListener` executing `AFTER_COMMIT`).

---

## Local Setup & Run Guide

### 1. Prerequisites
- Java 17 JDK
- Maven 3.8+
- Docker & Docker Compose

### 2. Start Infrastructure
Launch the databases and Kafka broker using Docker Compose:
```bash
docker-compose up -d
```
This starts:
- `postgres-auth` on port `5433`
- `postgres-loan` on port `5434`
- `postgres-underwriting` on port `5435`
- `zookeeper` and `kafka` (broker port `9092`)

### 3. Build the Services
From the root directory, compile and package the modules:
```bash
mvn clean package
```

### 4. Running the Applications
Run each service in a separate terminal window or IDE process. The Flyway migrations will run automatically on startup.

- **Auth Service**:
  ```bash
  mvn -pl auth-service spring-boot:run
  ```
- **Loan Service**:
  ```bash
  mvn -pl loan-service spring-boot:run
  ```
- **Underwriting Service**:
  ```bash
  mvn -pl underwriting-service spring-boot:run
  ```
- **API Gateway**:
  ```bash
  mvn -pl api-gateway spring-boot:run
  ```

---

## API Reference Documentation

All requests (except Auth public routes) must go through the API Gateway on port `8080` and include the header:
`Authorization: Bearer <JWT_TOKEN>`

### 1. Auth Service Public Endpoints

#### Register User
`POST /api/v1/auth/register`
- **Request Body**:
```json
{
  "email": "borrower@example.com",
  "password": "SecurePassword123",
  "fullName": "John Borrower",
  "role": "BORROWER"
}
```
*Roles can be `BORROWER`, `LOAN_OFFICER`, or `UNDERWRITER`.*

- **Response (201 Created)**:
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "expiresIn": 3600000,
  "role": "BORROWER"
}
```

#### Login User
`POST /api/v1/auth/login`
- **Request Body**:
```json
{
  "email": "borrower@example.com",
  "password": "SecurePassword123"
}
```
- **Response (200 OK)**:
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "expiresIn": 3600000,
  "role": "BORROWER"
}
```

---

### 2. Loan Service Protected Endpoints

#### Submit Loan Application (Borrower Only)
`POST /api/v1/loans`
- **Request Body**:
```json
{
  "loanType": "PERSONAL",
  "requestedAmount": 15000.00,
  "annualIncome": 75000.00,
  "creditScore": 720,
  "employmentStatus": "EMPLOYED"
}
```
- **Response (201 Created)**:
```json
{
  "id": 1,
  "trackingNumber": "LF-20260613-0001",
  "borrowerId": 1,
  "borrowerEmail": "borrower@example.com",
  "borrowerName": "John Borrower",
  "loanType": "PERSONAL",
  "requestedAmount": 15000.00,
  "annualIncome": 75000.00,
  "creditScore": 720,
  "employmentStatus": "EMPLOYED",
  "status": "SUBMITTED",
  "assignedOfficerId": null,
  "notes": null,
  "createdAt": "2026-06-13T00:00:00Z",
  "updatedAt": "2026-06-13T00:00:00Z"
}
```

#### View Own Loan Applications (Borrower Only)
`GET /api/v1/loans/my`
- **Response (200 OK)**: A list of loan applications submitted by the authenticated borrower.

#### List All Loan Applications (Loan Officer Only)
`GET /api/v1/loans?status=SUBMITTED&page=0&size=10`
- **Response (200 OK)**: Paginated results of applications filtered optionally by status.

#### Get Loan Application By ID (Authenticated Users)
`GET /api/v1/loans/{id}`
- **Security constraint**: Borrowers can only view their own loans. Loan Officers and Underwriters can view any loan.

#### Assign Loan Officer & Move to Review (Loan Officer Only)
`PUT /api/v1/loans/{id}/review`
- **Response (200 OK)**: Updates status to `IN_REVIEW` and assigns the loan to the authenticated loan officer.

#### Send Loan to Underwriting (Assigned Loan Officer Only)
`PUT /api/v1/loans/{id}/send-to-underwriting`
- **Response (200 OK)**: Updates status to `UNDERWRITING` and fires the Kafka event `loan.sent-to-underwriting`.

#### Get Loan Status History (Officer & Underwriter Only)
`GET /api/v1/loans/{id}/history`
- **Response (200 OK)**: A chronological log of state transitions for the specified loan application.

---

## Underwriting Scoring Rules

The Underwriting Engine calculates a composite risk score (0-100 points, higher is safer) using these rules:

1. **Credit Score Component (0-40 pts)**:
   - `750+`: 40 pts
   - `700-749`: 30 pts
   - `650-699`: 20 pts
   - `600-649`: 10 pts
   - `<600`: 0 pts

2. **Debt-to-Income (DTI) Component (0-35 pts)**:
   - `DTI <= 20%`: 35 pts
   - `20% < DTI <= 35%`: 25 pts
   - `35% < DTI <= 43%`: 15 pts
   - `43% < DTI <= 50%`: 5 pts
   - `DTI > 50%`: 0 pts

3. **Employment Component (0-25 pts)**:
   - `EMPLOYED`: 25 pts
   - `SELF_EMPLOYED`: 20 pts
   - `PART_TIME`: 15 pts
   - `RETIRED`: 10 pts
   - `UNEMPLOYED`: 0 pts

### Decision Thresholds
- **APPROVED**: Risk score `>= 75` AND credit score `>= 700` AND DTI `<= 43%`.
- **DENIED**: Credit score `< 580` OR DTI `> 60%`.
- **REFERRED** (Manual Review): Any applications falling in between.
