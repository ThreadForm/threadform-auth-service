# Auth service

Identity and authentication service for Thread & Form.

## Current scope

The API supports `POST /api/auth/register`, `POST /api/auth/login`, and
authenticated `GET /api/auth/me`. Passwords are BCrypt-hashed. Registration
requires a valid email and a password of 8–72 UTF-8 bytes. Login returns a
one-hour HS256 JWT; the raw password is never returned or stored.

Set `JWT_SECRET` to Base64 encoding of at least 32 random bytes. The Auth
service and API Gateway must use the same value. Keep it in an ignored local
`.env` file or a deployment secret manager; never commit it.

Example requests:

```json
{ "email": "you@example.com", "password": "a-long-password" }
```

## Local development

Prerequisites: Java 21, MongoDB, and `JWT_SECRET`. The default database is
`threadform_auth`; set `MONGODB_URI` to override the connection string.

```powershell
.\mvnw.cmd spring-boot:run
```

The service listens on port `8082`; health is available at
`http://localhost:8082/actuator/health`.

## Checks

```powershell
.\mvnw.cmd test
```
