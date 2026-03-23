## Local Service Connect (run locally)

### Prerequisites
- Java 17+
- MySQL running locally
- Maven (or IDE Maven support)

### 1. Create database (MySQL)
```sql
CREATE DATABASE local_service_connect;
```

### 2. Set environment variables (PowerShell)
```powershell
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
$env:JWT_SECRET_KEY = [Convert]::ToBase64String((1..64 | ForEach-Object { Get-Random -Maximum 256 }))
```

### 3. Run backend
```powershell
mvn spring-boot:run
```

App URL:
- `http://localhost:8082`

### 4. Open UI
- `http://localhost:8082/auth.html`

### 5. Quick end-to-end check
1. Register Customer and Provider.
2. Customer creates request.
3. Provider accepts, starts, and finishes with OTP.
4. Customer rates provider.
5. Open Help Center and submit a ticket.

### Notes
- `application.properties` uses env vars for secrets.
- Do not commit real secrets.
- Use `.env.example` as template.

## Deploy Online (Recommended: Railway)

This project serves the frontend from Spring Boot, so you can deploy the whole app as a single service.

### Why Railway
- simple Spring Boot deployment
- managed MySQL available
- good for first live startup version

### 1. Push code to GitHub
Create a GitHub repo and push this project.

### 2. Create Railway project
1. Sign in to Railway.
2. Create a new project.
3. Add a MySQL database service.
4. Add a service from your GitHub repo for this Spring Boot app.

### 3. Set app environment variables
Add these variables in Railway for the app service:

```text
JWT_SECRET_KEY=your_base64_secret
ADMIN_EMAIL=admin@localserviceconnect.com
ADMIN_PASSWORD=Admin@12345
ADMIN_NAME=Platform Admin
```

Do not manually set `PORT`.
Railway provides it automatically.

You usually also do not need to manually set MySQL host/user/password if Railway shared variables are linked into the app service.
This app supports Railway-style variables automatically:

```text
MYSQLHOST
MYSQLPORT
MYSQLDATABASE
MYSQLUSER
MYSQLPASSWORD
```

It also supports direct Spring overrides:

```text
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
```

### 4. Build and start
This repo now includes a `Dockerfile`, so Railway can deploy it without depending on Railpack image pulls.

Expected:
- Railway builds from the included `Dockerfile`
- app starts on `server.port=${PORT}`

### 5. First live login
After first successful deploy, open:

- `/auth.html`

Default admin account:
- email: `admin@localserviceconnect.com`
- password: `Admin@12345`

### 6. Live smoke test
1. Register a customer.
2. Register a provider.
3. Submit provider verification.
4. Login as admin and approve provider.
5. Create customer request.
6. Provider accepts, starts, and finishes with OTP.
7. Customer rates provider.
8. Open help center and submit ticket.

### Deployment readiness already added
- dynamic `PORT` support
- cloud-friendly datasource env support
- admin bootstrap account
- static frontend served from Spring Boot
- Docker-based Railway deployment support
