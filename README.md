# Auth service

Identity and authentication service for Thread & Form.

## Current scope

The API supports `POST /api/auth/register`, `POST /api/auth/login`, and
authenticated `GET` and `PUT /api/auth/me`. The profile update accepts first
and last name, phone, optional gender, and India shipping address; it does not
change the sign-in email or password. It can also update a profile image.
Registration requires a valid email, a password of 8–72 UTF-8 bytes, contact
details, an India shipping address, and explicit terms acceptance. Gender and
profile image are optional. JPEG and PNG images are validated and limited to
1 MB and 2048 × 2048 pixels, then stored with the account in MongoDB. Login
returns a one-hour HS256 JWT; the raw password is never returned or stored.

Set `JWT_SECRET` to Base64 encoding of at least 32 random bytes. The Auth
service and API Gateway must use the same value. Keep it in an ignored local
`.env` file or a deployment secret manager; never commit it.

Example requests:

```json
{
  "email": "you@example.com",
  "password": "a-long-password",
  "firstName": "Asha",
  "lastName": "Sharma",
  "phone": "+919876543210",
  "gender": "Prefer not to say",
  "address": {
    "addressLine1": "10 Main Street",
    "addressLine2": "Apartment 2",
    "city": "Bengaluru",
    "state": "Karnataka",
    "postalCode": "560001",
    "country": "India"
  },
  "profileImage": null,
  "termsAccepted": true
}
```

`gender` may be omitted or set to `Female`, `Male`, or `Prefer not to say`.
Indian state/union-territory names and six-digit postal codes are validated by
the service. Existing accounts created before profile fields were added remain
valid and can complete their details through the profile update endpoint.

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
