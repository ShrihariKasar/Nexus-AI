# Nexus Backend

Spring Boot 3.5 (Java 21 LTS) modular monolith backend for the **Nexus** AI Knowledge Management & RAG SaaS platform.

## Local Development

```powershell
cd backend
$env:DB_PASSWORD="your_db_password"
$env:JWT_SECRET="your_at_least_32_byte_jwt_secret_key_here"
.\mvnw.cmd spring-boot:run
```

Swagger UI (dev profile): `http://localhost:8080/swagger-ui.html`  
Actuator Health: `http://localhost:8080/actuator/health`

## Testing

```powershell
cd backend
.\mvnw.cmd test
```
