# Enterprise HCM Platform — Deployment & Operations Guide

## 1. Local Development Setup

### Prerequisites
- **JDK 21+** (`JAVA_HOME` configured) & **Apache Maven 3.9+**
- **Node.js 20 LTS** & **npm 10+**
- **MySQL 8.0** (for `dev` profile) or **Oracle Database 23ai / 26ai Free** (for `prod` profile)

### 1.1 Environment Variables
Copy `.env.example` to `.env` at the repository root and set strong values:
```bash
cp .env.example .env
```
Required secrets:
- `JWT_SECRET` — Cryptographically random 64+ character secret (`openssl rand -base64 64`)
- `DB_PASSWORD` — MySQL 8 root/app password (`dev` profile)
- `ORACLE_DB_USERNAME` / `ORACLE_DB_PASSWORD` — Oracle DB schema owner credentials (`prod` profile)

### 1.2 Clean MySQL 8 Initialization (`dev` profile)
> If upgrading from the earlier MVP `hcm_db` schema, back up existing tables before running Flyway V1/V2 against a clean `hcm_db`:
```powershell
# Export backup of legacy schema if present
mysqldump -u root -p hcm_db > hcm_db_v1_backup.sql
mysql -u root -p -e "DROP DATABASE IF EXISTS hcm_db; CREATE DATABASE hcm_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

### 1.3 Start Backend & Frontend Locally
Backend (`dev` profile against MySQL 8):
```powershell
$env:DB_PASSWORD="your-mysql-password"
$env:JWT_SECRET="your-64-byte-base64-jwt-secret"
mvn -f backend/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"
```
Frontend (`hcm-frontend/.env` uses `VITE_API_BASE_URL=/api/v1` proxied cleanly to `http://localhost:8080`):
```powershell
cd hcm-frontend
npm install
npm run dev
```

## 2. Oracle 23ai / 26ai Production Profile (`prod`)
Activate `SPRING_PROFILES_ACTIVE=prod` with environment variables:
```bash
export SPRING_PROFILES_ACTIVE=prod
export ORACLE_DB_URL=jdbc:oracle:thin:@<db-host>:1521/FREEPDB1
export ORACLE_DB_USERNAME=hcm_app
export ORACLE_DB_PASSWORD="<strong-password>"
export JWT_SECRET="<64-byte-secret>"
export COOKIE_SECURE=true
export SWAGGER_ENABLED=false
java -jar backend/target/hcm-backend-1.0.0.jar
```
Flyway automatically applies `classpath:db/migration/oracle/V1__init_schema.sql`, `V2__seed_reference_data.sql`, and `V3__enterprise_intelligence_and_events.sql`. Demo seeding (`DataInitializer`) is disabled in `prod`.

### 2.1 Oracle Database PL/SQL & Oracle Forms 12c/14c Deployment
Execute schema grants, packages (`PKG_HCM_*`), immutability triggers, and indexes via `sqlplus`, then compile `.fmb`/`.mmb`/`.pll` modules into runtime `.fmx`/`.mmx` against your live Oracle DB & WebLogic Forms Managed Server:
```powershell
sqlplus sys/<sys_password>@<host>:1521/FREEPDB1 as sysdba @oracle/database/schema/00_users_and_grants.sql
# Apply packages (01 through 10), triggers, indexes, and reconcile_oracle_migration.sql
powershell -ExecutionPolicy Bypass -File oracle/tests/compile_forms.ps1
```
Deploy `oracle/deployment/formsweb.cfg` and `oracle/deployment/default.env` into `$DOMAIN_HOME/config/fmwconfig/servers/WLS_FORMS/applications/formsapp_14.1.2/config/`.
> **Note**: Generating binary `.olb`/`.mmb`/`.fmb` files via `frmxml2f.bat` works offline, while `frmcmp.exe` (`.fmx`/`.mmx` compilation) and PL/SQL package compilation strictly require a running Oracle Database & WebLogic domain.

## 3. Containerized Stack (`docker-compose.yml`)
- **MySQL Dev Stack**:
  ```bash
  docker compose --profile dev up -d --build
  ```
- **Oracle Free 23ai Stack**:
  ```bash
  SPRING_PROFILES_ACTIVE=prod docker compose --profile oracle up -d --build
  ```
- Frontend Nginx container listens on port `80` (mapped to `3000`) and reverse-proxies `/api/` to `backend:8080`.
- Liveness & Readiness checks: `GET /actuator/health/liveness`, `GET /actuator/health/readiness`.
