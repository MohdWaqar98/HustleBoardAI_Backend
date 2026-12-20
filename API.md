## HustleBoardAI Backend API

Base URL: `http://localhost:8080`

- Content-Type: `application/json`
- Authentication: Bearer JWT in header `Authorization: Bearer <token>` where required

### Common envelope (used by most non-auth endpoints)

ApiResponse

```json
{
  "success": true,
  "message": "string",
  "data": {}
}
```

Validation errors (400)

```json
{
  "fieldName": "error message",
  "anotherField": "error message"
}
```

Generic error shape (when handled by global handler)

```json
{
  "success": false,
  "message": "An unexpected error occurred: <details>",
  "data": null
}
```

Note: Some auth endpoints return `AuthResponse` directly instead of `ApiResponse`.

## Authentication

### Register

- Method: POST
- Path: `/auth/register`
- Auth: Not required

Request

```json
{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "secret123",
  "confirmPassword": "secret123"
}
```

Success Response 200 (AuthResponse)

```json
{
  "token": "<jwt>",
  "message": "User registered successfully",
  "user": {
    "id": "string",
    "name": "John Doe",
    "email": "john@example.com",
    "provider": "SELF"
  }
}
```

Possible Errors

- 400: validation errors (map of field -> message)
- 400: when email already exists or passwords mismatch, returns `AuthResponse` with `token: null` and `message` set

### Login

- Method: POST
- Path: `/auth/login`
- Auth: Not required

Request

```json
{
  "email": "john@example.com",
  "password": "secret123"
}
```

Success Response 200 (AuthResponse)

```json
{
  "token": "<jwt>",
  "message": "Login successful",
  "user": {
    "id": "string",
    "name": "John Doe",
    "email": "john@example.com",
    "provider": "SELF"
  }
}
```

Possible Errors

- 400: validation errors (map of field -> message)
- 400: invalid credentials, returns `AuthResponse` with `token: null` and `message`

### Current user (placeholder)

- Method: GET
- Path: `/auth/me`
- Auth: Not required (endpoint simply returns a placeholder string)

Success Response 200

```json
"User info endpoint"
```

## OAuth2 Login (Google / GitHub)

Initiate login

- GET `/oauth2/authorization/google`
- GET `/oauth2/authorization/github`

On success, backend redirects to configured client redirect URI with query params:

```
token=<jwt>&email=<email>&name=<name>&provider=<GOOGLE|GITHUB>
```

Callback endpoints handled by Spring Security

- `/oauth2/callback/google`
- `/oauth2/callback/github`

Client redirect URI is configured via property `app.oauth2.authorized-redirect-uri`.

## Dashboard

Requires Bearer JWT.

### Dashboard Home

- Method: GET
- Path: `/dashboard/home`

Success Response 200

```json
{
  "message": "Welcome to Dashboard!",
  "user": "john@example.com"
}
```

### User Profile

- Method: GET
- Path: `/dashboard/profile`

Success Response 200

```json
{
  "message": "User Profile",
  "email": "john@example.com"
}
```

## Ideas

Base path: `/api/ideas` — Requires Bearer JWT.

IdeaRequest

```json
{
  "title": "AI Notes App",
  "category": "Productivity",
  "targetMarket": "Students",
  "budgetRange": "$5k-$10k",
  "timeline": "3 months",
  "description": "An app that auto-summarizes lectures."
}
```

IdeaResponse

```json
{
  "id": "string",
  "title": "AI Notes App",
  "category": "Productivity",
  "targetMarket": "Students",
  "budgetRange": "$5k-$10k",
  "timeline": "3 months",
  "description": "An app that auto-summarizes lectures.",
  "marketAnalysis": "string|null",
  "targetAudience": "string|null",
  "revenueModel": "string|null",
  "risks": ["string"]|null,
  "opportunities": ["string"]|null,
  "score": 7.5,
  "status": "ANALYZING|COMPLETED|FAILED",
  "createdAt": "2025-01-01T12:00:00",
  "updatedAt": "2025-01-01T12:05:00"
}
```

Notes

- On submit/update, analysis runs asynchronously. Initial response has `status: "ANALYZING"` and AI fields may be null or show placeholder values.

### Submit idea

- Method: POST
- Path: `/api/ideas/submit`

Request: IdeaRequest (above)

Success Response 201 (ApiResponse<IdeaResponse>)

```json
{
  "success": true,
  "message": "Idea submitted! AI analysis in progress.",
  "data": { /* IdeaResponse */ }
}
```

Validation Errors 400: field -> message map

### List my ideas

- Method: GET
- Path: `/api/ideas`

Success Response 200 (ApiResponse<List<IdeaResponse>>)

```json
{
  "success": true,
  "message": "Ideas fetched successfully",
  "data": [ { /* IdeaResponse */ } ]
}
```

### Get idea by id

- Method: GET
- Path: `/api/ideas/{ideaId}`

Success Response 200 (ApiResponse<IdeaResponse>)

```json
{
  "success": true,
  "message": "Idea fetched successfully",
  "data": { /* IdeaResponse */ }
}
```

Possible Errors

- If idea not found (current implementation throws generic runtime error), response is 500 with generic error envelope.

### Update idea

- Method: PUT
- Path: `/api/ideas/{ideaId}`

Request: IdeaRequest (above)

Success Response 200 (ApiResponse<IdeaResponse>)

```json
{
  "success": true,
  "message": "Idea updated! Re-analyzing...",
  "data": { /* IdeaResponse */ }
}
```

### Delete idea

- Method: DELETE
- Path: `/api/ideas/{ideaId}`

Success Response 200 (ApiResponse<Void>)

```json
{
  "success": true,
  "message": "Idea deleted successfully",
  "data": null
}
```

## Security overview

- Public: `/auth/**`, `/oauth2/**`, `/error`, and `OPTIONS /**`
- Secured (Bearer JWT required): `/api/**`, `/dashboard/**`, and all other endpoints by default
- JWT header: `Authorization: Bearer <token>`

