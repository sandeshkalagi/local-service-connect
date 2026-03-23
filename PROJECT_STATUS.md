# Local Service Connect - Project Status

This file is the working memory for the project.
If we continue this project later, read this file first.

## Project Goal

Build a real platform where:
- customers create local service requests
- providers view matching jobs nearby
- providers accept and complete work
- customers track progress and confirm completion

## Tech Stack

### Backend
- Java
- Spring Boot
- REST APIs
- MySQL
- Spring Data JPA / Hibernate
- Spring Security
- JWT authentication

### Frontend
- HTML
- CSS
- JavaScript
- Static pages served from Spring Boot

### Tools
- IntelliJ
- Git / GitHub
- Postman
- PowerShell

## Current Project Structure

- `src/main/java/com/localserviceconnect/controller`
- `src/main/java/com/localserviceconnect/service`
- `src/main/java/com/localserviceconnect/repository`
- `src/main/java/com/localserviceconnect/entity`
- `src/main/java/com/localserviceconnect/dto`
- `src/main/java/com/localserviceconnect/config`
- `src/main/java/com/localserviceconnect/enums`
- `src/main/java/com/localserviceconnect/auth`
- `src/main/java/com/localserviceconnect/security`
- `src/main/resources/static`
- `README.md`
- `.env.example`

## Features Completed

### 1. Project Setup
- Spring Boot project created
- MySQL connected
- JPA entities created
- app runs on configurable port
- app now supports deployment-friendly environment variables for cloud hosting

### 2. Authentication
- customer register
- provider register
- admin bootstrap account created automatically on startup
- login with JWT
- password hashing
- role-based login flow
- login UI enforces selected role:
  - customer login only for customer account
  - provider login only for provider account
  - admin login only for admin account

### 3. Core Database Entities

#### User
- `id`
- `name`
- `email`
- `password`
- `role`
- `serviceCategory`
- provider work-area fields:
  - `workLocation`
  - `workLatitude`
  - `workLongitude`
- `serviceRadiusKm`
- provider verification fields:
  - `providerBusinessName`
  - `providerGovernmentId`
  - `providerServiceProof`
  - `providerBio`
  - `providerExperienceYears`
  - `providerVerificationStatus`
  - `providerVerificationReviewNotes`
  - `providerVerificationSubmittedAt`
  - `providerVerificationReviewedAt`
- profile fields:
  - `phoneNumber`
  - `gender`
  - `addressLine`
  - `city`
  - `state`
  - `postalCode`
  - `country`

#### ServiceCategory
- `id`
- `name`

#### ServiceRequest
- `id`
- `customer`
- `provider`
- `category`
- `description`
- `location`
- `publicLocation`
- `latitude`
- `longitude`
- `completionOtp`
- `completionOtpGeneratedAt`
- `status`
- `createdAt`
- `skippedProviders`

### 4. Customer Request Flow
- customer creates service request
- customer views own requests
- customer edits request while still `REQUESTED`
- customer deletes request while still `REQUESTED`
- duplicate submit protection added

### 5. Provider Request Flow
- provider sees matching available requests
- provider can accept request
- provider can skip request
- skipped request disappears from that provider’s list
- provider sees assigned jobs

### 6. Safer Completion Flow

Current status lifecycle:
- `REQUESTED`
- `ACCEPTED`
- `IN_PROGRESS`
- `AWAITING_CONFIRMATION`
- `COMPLETED`
- `CANCELLED`

Flow:
1. customer creates request -> `REQUESTED`
2. provider accepts -> `ACCEPTED`
3. provider starts work -> `IN_PROGRESS`
4. provider enters customer OTP to finish the job
5. request becomes `COMPLETED`

Customer can also:
- report issue at `AWAITING_CONFIRMATION`
- request moves back to `IN_PROGRESS`

OTP layer:
- when provider starts a job, a 6-digit completion OTP is generated
- customer sees the OTP while the request is `IN_PROGRESS`
- provider must enter that OTP to complete the request

Cancellation:
- customer can cancel while request is still `REQUESTED`
- if provider already accepted but work has not started, cancellation resets job back to `REQUESTED`
- cancellation is not allowed after work starts

Important MySQL note:
- because MySQL enum columns were created earlier, `service_requests.status` had to be updated manually after adding:
  - `IN_PROGRESS`
  - `AWAITING_CONFIRMATION`
  - `CANCELLED`
- this SQL was needed:

```sql
ALTER TABLE service_requests
MODIFY COLUMN status ENUM(
  'REQUESTED',
  'ACCEPTED',
  'IN_PROGRESS',
  'AWAITING_CONFIRMATION',
  'COMPLETED',
  'CANCELLED'
) NOT NULL;
```

### 7. Categories
- many service categories added
- categories API available
- category search input added in customer form
- service categories are seeded automatically

### 8. Location and Map Features

Customer can:
- use current location
- search on map
- click map
- drag pin for exact point

Stored in request:
- exact address
- approximate public location
- latitude
- longitude

Provider sees:
- before accept: approximate area only
- after accept: exact address + map

Map support:
- `Open Map` button opens Google Maps
- exact coordinates used when available

### 9. Provider Work Area and Distance
- provider can save base work location
- provider can use current location
- provider can search work location
- provider can set service radius
- available jobs show distance in km when provider location exists
- available jobs are filtered by provider radius when radius is set

### 10. Better Dashboard Data
- service request responses now include customer and provider names
- dashboards are moving away from raw IDs toward readable request details

### 11. Frontend Pages

Separate pages exist:
- `/auth.html`
- `/admin.html`
- `/customer.html`
- `/customer-requests.html`
- `/provider.html`
- `/provider-workarea.html`
- `/provider-verification.html`
- `/provider-reviews.html`
- `/help.html`
- `/profile.html`

Frontend assets:
- `src/main/resources/static/auth.html`
- `src/main/resources/static/admin.html`
- `src/main/resources/static/customer.html`
- `src/main/resources/static/customer-requests.html`
- `src/main/resources/static/provider.html`
- `src/main/resources/static/provider-workarea.html`
- `src/main/resources/static/provider-verification.html`
- `src/main/resources/static/provider-reviews.html`
- `src/main/resources/static/help.html`
- `src/main/resources/static/profile.html`
- `src/main/resources/static/styles.css`
- `src/main/resources/static/app.js`

Responsive UI improvements now added:
- workspace sidebar collapses into horizontal mobile nav
- topbars stack cleanly on small screens
- dashboard grids collapse to single-column layouts
- action buttons expand to full width on phones
- forms and search rows stack properly on narrow screens
- request cards and panels resize more safely on mobile

### 12. Ratings & Reviews
- customer can rate completed jobs with 1-5 stars and optional comment
- each customer can review a request only once
- provider dashboard now shows:
  - average rating
  - total reviews
- recent customer feedback list
- review flow is linked to completed requests and assigned provider

### 13. Help Center + Support Tickets
- dedicated help center page at `/help.html`
- customer/provider can raise support tickets
- admin can also access help page from admin workspace
- ticket fields:
  - subject
  - category
  - priority
  - related request id (optional)
  - detailed message
- users can view their own ticket list and status
- support ticket flow is now in-app only
- email and WhatsApp notification delivery was removed from active feature flow
- legacy DB columns `email_notified` and `whatsapp_notified` still exist only to keep old database schema compatible

### 14. Provider Verification + Admin Approval
- `ADMIN` role added to platform
- default admin bootstrap account is created if missing:
  - email: `admin@localserviceconnect.com`
  - password: `Admin@12345`
  - name: `Platform Admin`
- provider verification lifecycle added:
  - `NOT_SUBMITTED`
  - `PENDING_APPROVAL`
  - `APPROVED`
  - `REJECTED`
- provider can open `/provider-verification.html`
- provider can submit:
  - business name
  - government ID / license
  - service proof
  - short bio
  - years of experience
- admin can open `/admin.html`
- admin can:
  - view all provider applications
  - review provider details
  - approve providers
  - reject providers
  - add review notes
- provider profile now shows verification status
- provider request APIs are blocked until provider is approved
- pending/rejected providers can still complete:
  - profile
  - work area setup
  - verification submission

### 15. Deployment Preparation
- Spring Boot now reads dynamic cloud port from `PORT`
- datasource now supports:
  - local `DB_PASSWORD`
  - Railway-style `MYSQLHOST`, `MYSQLPORT`, `MYSQLDATABASE`, `MYSQLUSER`, `MYSQLPASSWORD`
  - direct `SPRING_DATASOURCE_*` overrides
- `README.md` now includes first deployment steps
- `.env.example` now includes local and cloud variable templates
- `Dockerfile`, `.dockerignore`, and `railway.json` added for more reliable Railway deployment

## Important Business Logic Decisions

### Privacy vs provider decision-making
- provider should not see full exact customer address before acceptance
- provider sees approximate public location first
- provider can skip if area is not suitable
- exact address unlocks only after accept

### Completion trust issue
- provider should not directly mark a job fully completed
- customer OTP is required before completion
- this is already implemented

## Main APIs Already Present

### Auth
- `POST /api/auth/register`
- `POST /api/auth/login`

### Customer Requests
- `POST /api/requests`
- `GET /api/requests/my`
- `PUT /api/requests/{id}`
- `DELETE /api/requests/{id}`
- `PUT /api/requests/{id}/confirm`
- `PUT /api/requests/{id}/report-issue`
- `PUT /api/requests/{id}/cancel`

### Provider Requests
- `GET /api/provider/requests`
- `GET /api/provider/requests/my`
- `PUT /api/provider/requests/{id}/accept`
- `PUT /api/provider/requests/{id}/skip`
- `PUT /api/provider/requests/{id}/start`
- `PUT /api/provider/requests/{id}/finish`

### Provider Profile
- `GET /api/provider/profile`
- `PUT /api/provider/profile`

### Provider Verification
- `GET /api/provider/verification`
- `PUT /api/provider/verification`

### Admin Provider Review
- `GET /api/admin/providers`
- `PUT /api/admin/providers/{providerId}/review`

### User Profile
- `GET /api/profile/me`
- `PUT /api/profile/me`

### Reviews
- `POST /api/reviews/requests/{requestId}/submit`
- `GET /api/reviews/requests/{requestId}`
- `GET /api/reviews/my`
- `GET /api/reviews/provider/me`

### Support Tickets
- `POST /api/support/tickets`
- `GET /api/support/tickets/my`

### Categories
- `GET /api/categories`

## Current Enum Columns In MySQL

There are currently 2 enum-backed fields:

1. `users.role`
Current values:
- `CUSTOMER`
- `PROVIDER`
- `ADMIN`

2. `service_requests.status`
Current values:
- `REQUESTED`
- `ACCEPTED`
- `IN_PROGRESS`
- `AWAITING_CONFIRMATION`
- `COMPLETED`
- `CANCELLED`

## Important Frontend Behaviors

### Auth page
- separate customer/provider/admin role toggle
- login and register forms
- show/hide password
- role-specific login text

### Customer dashboard
- create request
- map-based location selection
- edit/delete requested jobs
- cancel request
- review completed jobs
- report issue
- search own requests
- auto-refresh updates

### Provider dashboard
- available jobs
- assigned jobs
- accept
- skip
- start job
- finish work with OTP
- open map
- save provider work area
- radius-based job filtering
- review summary cards
- provider job actions are blocked until admin approval

### Provider verification page
- submit verification details
- see verification status
- see admin review notes
- refresh status while waiting for review

### Admin dashboard
- review all provider applications
- pending/approved/rejected summary cards
- approve/reject actions with notes

## Known Limitations / Next Improvements

These are not fully solved yet:
- provider/customer names were improved, but a quick UI pass may still be needed anywhere old ID wording appears
- no photo proof upload
- no in-app notifications
- no pricing or quotation flow
- no real payment flow
- UI is now much more mobile-friendly, but still needs device-by-device polish before public launch
- provider radius works, but can still be improved with stricter matching/business rules if needed
- help center does not yet notify owner externally
- current-location detection depends on browser/device permissions and can still vary by machine

## Recommended Next Steps

Best next improvements:
1. complete first live deployment and test on real mobile devices
2. add admin dashboard for support tickets
3. add quotation and pricing flow
4. add in-app notifications
5. add proof-of-work upload before completion
6. add request detail drawer or modal
7. add real payment flow later
8. add provider document/image upload instead of text-only proof

## Important Files To Read First Next Time

If continuing later, read these first:
- `PROJECT_STATUS.md`
- `src/main/resources/static/app.js`
- `src/main/java/com/localserviceconnect/service/ServiceRequestService.java`
- `src/main/java/com/localserviceconnect/service/ProviderRequestService.java`
- `src/main/java/com/localserviceconnect/security/SecurityConfig.java`

## How To Resume Later

If you tell the assistant later:
- "read PROJECT_STATUS.md first"

then the project context can be rebuilt quickly from this file.
