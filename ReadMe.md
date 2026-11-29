# `lib-appointment-system-shared`

Shared core library for the **Appointment System** microservices ecosystem. This module centralizes cross-cutting concerns, domain DTOs, Protobuf/gRPC service definitions, security configurations, OpenAPI models, and Kafka messaging contracts.

---

## Tech Stack & Core Versions

| Technology | Version | Purpose |
| :--- | :--- | :--- |
| **Java** | `25` | Base language runtime |
| **Spring Boot** | `4.1.2` | Parent BOM & core starters |
| **gRPC & Protobuf** | `5.1.11` (plugin) | Inter-service RPC stubs & message generation |
| **Apache Kafka** | Spring Boot managed | Event-driven messaging contracts |
| **Spring Security** | Spring Boot managed | OAuth2 Resource Server & security utilities |
| **Swagger / OpenAPI** | `2.2.55` | Jakarta API documentation models |
| **Lombok** | Spring Boot managed | Boilerplate reduction (compile-time only) |

---

## Key Capabilities

* **gRPC & Protobuf Generation:** Compiles `.proto` definitions automatically via `protobuf-maven-plugin` (`io.github.ascopes`) for synchronous service-to-service communication.
* **Event-Driven Contracts:** Provides shared Kafka messaging models and configuration support (`spring-boot-starter-kafka`).
* **Security & OAuth2:** Houses shared security primitives and OAuth2 Resource Server configurations (`spring-boot-starter-oauth2-resource-server`).
* **Web & Pagination Utilities:** Includes Spring WebMVC (`spring-boot-starter-webmvc`), Spring Data Commons (`spring-data-commons`), and OpenAPI Jakarta models (`swagger-models-jakarta`) for standardized REST responses, exception handling, and pagination.

---

## Prerequisites

* **JDK 25** installed and configured (`JAVA_HOME`).
* **Apache Maven 3.9+** (or Maven Wrapper `./mvnw`).
* Access to the internal/local Maven repository containing `za.co:code-format:1.0.0` (required for Checkstyle validation).

---

## Build & Installation

Because this is a shared library consumed by downstream services, install it into your local Maven repository (`~/.m2`) before building dependent microservices:

```bash
mvn clean install