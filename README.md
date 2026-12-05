# Auth service

Identity and authentication service foundation for Thread & Form.

## Current scope

The service has Spring Boot, MongoDB configuration, and an Actuator health
endpoint. Registration, password handling, token issuance, and authorization
are intentionally not implemented yet; do not send credentials to this
scaffold.

## Local development

Prerequisites: Java 21 and MongoDB. The default database is `threadform_auth`;
set `MONGODB_URI` to override the connection string.

```powershell
.\mvnw.cmd spring-boot:run
```

The service listens on port `8082`; health is available at
`http://localhost:8082/actuator/health`.

## Checks

```powershell
.\mvnw.cmd test
```
