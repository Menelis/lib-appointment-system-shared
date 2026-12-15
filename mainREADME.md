# Branch Appointment System

A microservices-based system that enables customers to schedule, manage, and receive notifications for branch appointments.

---

## Overview & Core Features

### Customers
* **Account Management:** Register and authenticate into the system.
* **Schedule Appointments:** Create new appointments with the option to select a preferred time slot.
* **Cancel Appointments:** Cancel existing appointments at any time—even after branch confirmation—by providing a cancellation reason.

### Branch Admins
* **Confirm Appointments:** Approve customer appointment requests, triggering a confirmation email to the customer.
* **Cancel Appointments:** Cancel appointments with a reason that is automatically included in the customer's cancellation notification.

### Notifications & Statuses
Automated email notifications are dispatched whenever a customer creates an appointment, or when an admin confirms or cancels one.

| Status | Description |
| :--- | :--- |
| `PENDING CONFIRMATION` | Initial state when a customer submits an appointment request. |
| `CONFIRMED` | Set when a branch admin approves the appointment. |
| `CANCELLED` | Set when either the customer or branch admin cancels the appointment. |

---

## Prerequisites & Setup Order

Before starting any of the core microservices, ensure your environment is configured and the foundational infrastructure, libraries, and configuration services are running in the following order:

### 1. System Prerequisites
* **Docker & Docker Compose:** Must be installed and running on your machine.

### 2. Infrastructure Initialization (Docker Compose)
Start the foundational infrastructure (databases, Kafka, etc.) first using the initialization compose file:
* **Docker Compose File:** [init/docker-compose.yaml](https://github.com/Menelis/lib-appointment-system-shared/blob/main/init/docker-compose.yaml)

> **Note:** The HashiCorp Vault instance in this setup runs in development mode (root-dev-token) solely to verify that microservices can read required secrets from Vault. Because it is configured for development only, all stored Vault data is lost when the container stops. Do not use this configuration in production.

```bash
docker compose -f init/docker-compose.yaml up -d
```

> **Note:** Kafka Topics(dev-appointment-notifications,dev-appointment-notifications-dlt) are already created on the created kafka container for flowing system notifications.

### 3. Shared Libraries & Build Dependencies
If you are building the Java services from source (rather than pulling pre-built public images), clone and build/publish these dependencies to your local Maven repository (`mvn clean install`) or artifact registry first:
* **Shared Library:** [lib-appointment-system-shared](https://github.com/Menelis/lib-appointment-system-shared) ([README](https://github.com/Menelis/lib-appointment-system-shared/blob/main/ReadMe.md)) — Contains shared utilities and [Protobuf](https://protobuf.dev/) definitions used for inter-service communication.
* **Code Formatting & Checkstyle Rules:** [lib-java-code-format](https://github.com/Menelis/lib-java-code-format) ([README](https://github.com/Menelis/lib-java-code-format/blob/main/ReadME.md)) — Required by Maven build plugins for code style verification.


### 4. Centralized Configuration
Start the Config Server before booting the business microservices so they can fetch their environment properties:
* **Config Repository:** [appointment_system-config](https://github.com/Menelis/appointment_system-config) — Stores externalized configuration files for all services.
* **Config Server:** [appointment_system-config-server](https://github.com/Menelis/appointment_system-config-server) — Serves configuration properties from the config repository to each microservice at startup.

---

## Architecture

The system uses a **microservices architecture** with database-per-service isolation, allowing independent scaling, faster development cycles, and isolated deployments.

### Core Microservices

* **Keycloak Identity Provider (appointment_idP)**
  * Runs Keycloak 26.8 in Docker (`http://localhost:9090`, admin credentials: `admin` / `password`) and is automatically provisioned on startup by `keycloak-init` (`./keycloak-init/init-keycloak.sh`). **Note: The default admin credentials (`admin` / `password`) are not recommended for production and are strictly intended for local development and testing.**
  * Configures the `DEV` realm (`Appointment System DEV realm`), OIDC clients (`appointment-system-dev` for backend services, realm roles (`ADMINISTATOR`, `CUSTOMER`, `TELLER`), and a default test user (`sarah.jenkins@test.appointment.co` / `TestCustomer123` with the `CUSTOMER` role).
  * Applies custom OIDC protocol mappers so issued JWTs include `appointment-system-dev` in the audience (`aud`) claim and flatten realm roles into a top-level `roles` claim.
  * Internal Keycloak administrators can also log directly into the Keycloak Admin Console UI (`http://localhost:9090`) to manually create internal or administrative users (such as `ADMINISTATOR` or `TELLER` accounts) and map them to their corresponding realm roles.
* **Auth BFF (registration-service)**([README](https://github.com/Menelis/appointment_system-auth-BFF/blob/main/REAME.md))
  * Runs on port 9000 (Swagger UI: http://localhost:9000/swagger-ui.html) and acts as a secure intermediary between external client applications and the central Keycloak identity provider—allowing external bank customers and the frontend to self-register without exposing Keycloak or its administrative APIs to the public internet.
  * Exposes POST /api/v1/auth/sign-up (requiring X-Correlation-Id), validating payloads and orchestrating a 4-step Keycloak onboarding flow: verifying the CUSTOMER role, creating the user (POST /admin/realms/{realm}/users), retrieving the generated user ID, and mapping the default CUSTOMER realm role so the user can book appointments.
  * Manages automated service-to-service OAuth2 authentication against Keycloak's token endpoint with thread-safe in-memory token caching and proactive JWT expiration checks.
  * Test Users & Role Assignment
    * You can register the following sample test users via POST /api/v1/auth/sign-up:
      ```json
        [
          {
             "email": "john.doe@appointment.local",
             "firstName": "John",
             "lastName": "Doe",
             "password": "vK9#mP2$xL7@qR4!"
          },
          {
            "email": "jane.smith@appointment.local",
            "firstName": "Jane",
            "lastName": "Smith",
            "password": "T8@wN3$pZ6^cB9*hM2!gF5&k"
          },
          {
            "email": "admin.user@appointment.local",
            "firstName": "Alex",
            "lastName": "Taylor",
            "password": "rP9#kL2$mX7@vN4!wQ8^zB5*tH3&jC6(fD1)gS9_yM4-pW7+nK2=xR8#cV5$bL3!"
          }
      ]
      ```
    * Note: All users registered through POST /api/v1/auth/sign-up are assigned the CUSTOMER role by default. To grant administrative privileges (such as admin.user@appointment.local), you must manually assign the ADMINISTRATOR realm role to that user in the Keycloak Admin Console (http://localhost:9090), as only users with the ADMINISTRATOR role can confirm or cancel appointments on behalf of a branch.
      * **Preferred user to be assigned ADMINISTRATOR role is Alex Taylor**
  * **Generate Tokens**
    * After registering a user via `POST /api/v1/auth/sign-up` (or using a pre-seeded account such as `sarah.jenkins@test.appointment.co` / `TestCustomer123`), obtain a JWT access token from Keycloak's OpenID Connect token endpoint to authenticate requests routed through the **API Gateway**.
      * Generate Token via cURL
      ```shell
        curl -X POST "http://localhost:9090/realms/DEV/protocol/openid-connect/token" \
        -H "Content-Type: application/x-www-form-urlencoded" \
        -d "client_id=appointment-system-dev" \
        -d "grant_type=password" \
        -d "username=john.doe@appointment.local" \
        -d "password=vK9#mP2$xL7@qR4!"
      ```
      * Example Response(``200 OK``)
      ```json
      {
        "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCIgOiAiSldUIiwia2lkIiA6IC...",
        "expires_in": 7200,
        "refresh_expires_in": 7200,
        "refresh_token": "eyJhbGciOiJIUzUxMiIsInR5cCIgOiAiSldUIiwia2lkIiA6IC...",
        "token_type": "Bearer",
        "not-before-policy": 0,
        "session_state": "8f2a9c41-4c7d-4e9b-9a12-1c8b3f4e5d6a",
        "scope": "profile email"
      }
      ```
* **Branch Service** ([README](https://github.com/Menelis/appointment_system-branch-service/blob/main/README.md))
    * Manages branch details and availability. Only admins can create or update branches.
* **Appointment Service** ([README](https://github.com/Menelis/appointment_system-appointment-service/blob/main/README.md))
    * Handles appointment scheduling, confirmations, and cancellations.
* **Notification Service** ([README](https://github.com/Menelis/appointment_system-notification-service))
    * Consumes events from [Apache Kafka](https://kafka.apache.org/) to dispatch transactional emails (account verification, password recovery, appointment creation, confirmations, and cancellations).

### Inter-Service Communication (gRPC and RestClient)
Internal synchronous communication uses [gRPC](https://grpc.io/) over HTTP/2 with Protocol Buffers for low-latency, strongly typed binary serialization:
* **gRPC Client:** **Appointment Service** requests customer and branch details before publishing notification events.
* **gRPC Servers:** **Branch Service** (serves branch details).
* **RestClient:** **Http call to Keycloak Admin Api** (serves customer details)

### Gateway & Frontend
* **API Gateway** ([README](https://github.com/Menelis/appointment_system-gateway/blob/main/README.md)) — Single entry point that routes client requests to the appropriate backend microservices.
---
Before starting all services, these are the global environment variables required to be set instead of setting in each service:

| Variable | Required | Example Value | Description |
| :--- | :---: | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | Yes | `default` | Active Spring profile(s) for the auth server. |
| `SPRING_CLOUD_CONFIG_LABEL` | Yes | `dev` | Git branch/label used by Spring Cloud Config Server to load the configuration. |
| `VAULT_TOKEN` | Yes | `root-dev-token` | Authentication dev token used to read secrets from HashiCorp Vault. |
| `VAULT_URI` | Yes | `http://localhost:8200` | Vault Host |

---

## Running services(in order)
* Before running application please set these environments variables globally instead of each service:
  * Windows
    * `SET SPRING_PROFILES_ACTIVE=default`
    * `SET SPRING_CLOUD_CONFIG_LABEL=dev`
    * `SET VAULT_TOKEN=root-dev-token`
    * `SET VAULT_URI=http://localhost:8200`
  * Linux
    * `export SPRING_PROFILES_ACTIVE=default`
    * `export SPRING_CLOUD_CONFIG_LABEL=dev`
    * `export VAULT_TOKEN=root-dev-token`
    * `export VAULT_URI=http://localhost:8200`
* Services in order(once docker containers are up and healthy)
  * [lib-java-code-format](https://github.com/Menelis/lib-java-code-format)
    * `mvn clean install`
  * [lib-appointment-system-shared](https://github.com/Menelis/lib-appointment-system-shared)
    * `mvn clean install`
  * [appointment_system-config-server](https://github.com/Menelis/appointment_system-config-server)
    * `mvn spring-boot:run`
  * [auth-server](https://github.com/Menelis/appointment_system-auth-server)
    * `mvn spring-boot:run`
  * [branch-service](https://github.com/Menelis/appointment_system-branch-service)
    * `mvn spring-boot:run`
  * [appointment-service](https://github.com/Menelis/appointment_system-appointment-service)
    * `mvn spring-boot:run`
  * [notification-service](https://github.com/Menelis/appointment_system-notification-service)
    * `mvn spring-boot:run`
  * [gateway](https://github.com/Menelis/appointment_system-gateway)
    * `mvn spring-boot:run` - **You can access all microservices on the gateway swagger url(http://localhost:9001/swagger-ui/index.htm)**

