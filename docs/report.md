# Software Architecture (2026) — Assignment 2

## Hotel Pricing System: ADD 3.0 Architecture Design via a Single Agent

| Field | Value |
|---|---|
| AI paradigm | **Single agent** (sequential reasoning + self-reflection) |
| Base LLM | `anthropic--claude-4.6-sonnet` (accessed via LiteLLM proxy) |
| Framework | Spring AI Alibaba Agent Framework (`ReactAgent` + `ModelInterceptor`) |
| Source code | `src/` — Spring Boot project (`com.seda.hps`) |
| Conversation log | `logs/conversation-final.jsonl` — 12 ISO-8601-timestamped turns |
| Group members | _TODO 姓名 1, 姓名 2, 姓名 3_ |

---

## Table of contents

1. [Introduction](#introduction)
2. [Part I — ADD Output Results](#part-i--add-output-results)
   - ADD Step 1 — Inputs review
   - Iteration 1 — Establishing the overall system structure
   - Iteration 2 — Identifying structures to support primary functionality
   - Iteration 3 — Addressing reliability and availability quality attributes
   - Iteration 4 — Addressing development and operations
3. [Part II — Interaction Cost Analysis](#part-ii--interaction-cost-analysis)
4. [Part III — Individual Reflection](#part-iii--individual-reflection)

---

## Introduction

This report presents the architecture design of the Hotel Pricing System
produced by a single LLM-driven agent that follows the ADD 3.0 method.
The agent is one Spring AI Alibaba `ReactAgent` reused across all four
iterations; per-iteration state is kept by `MemorySaver`, and the
system message is rewritten on every model call by an
`IterationConfigInterceptor` so that the agent operates in a
**draft → reflect → revise** cycle within each iteration. A second
interceptor (`ContinueOnLengthInterceptor`) lets a single revise
output exceed the LiteLLM 4096-token completion ceiling without
breaking the 12-turn structure visible to the conversation log.

Inputs supplied to the agent through its prior-knowledge bundle were
(i) the ADD 3.0 method, (ii) the Hotel Pricing System case study, and
(iii) the iteration plan — exactly as specified in the assignment
brief. No external knowledge, few-shot examples or hand-crafted
demonstrations were added to the prompt. Every design decision in the
output below is therefore traceable to a driver (HPS-_n_, QA-_n_,
CRN-_n_ or CON-_n_) listed in the brief.

---

# Part I — ADD Output Results

## ADD Step 1 — Inputs Review

ADD Step 1 (input review) is fixed for this assignment and is not produced by the agent at runtime. The inputs are:

- **Design purpose:** greenfield development; full replacement of an existing system.
- **Primary functional requirements:** HPS-1..HPS-6 (Login, Modify Prices, Query Prices, Manage Hotels, Manage Rates, Manage Users).
- **Quality attribute drivers:** QA-1..QA-9 (performance, reliability, availability, scalability, security, modifiability, deployability, monitorability, testability).
- **Architectural concerns:** CRN-1..CRN-5 (initial structure, leverage Java/Angular/Kafka, work allocation, avoid technical debt, continuous deployment).
- **Constraints:** CON-1..CON-6 (browser UI, cloud identity & hosting, proprietary Git platform, MVP in 2 months / full delivery in 6 months, REST initially, cloud-native).

These inputs were supplied to the agent verbatim through the prior-knowledge bundle and are echoed in every system prompt.

---

## Iteration 1 — Establishing the Overall System Structure

_revise turn 3 @ 2026-06-09T04:27:19.869790Z_  
_reflect turn 2 @ 2026-06-09T04:25:18.765888Z_

### ADD Steps 2..6 (revised design)

### ADD Step 2 — Iteration Goal & Selected Drivers

**Iteration Goal:** Establish the overall initial structure of the Hotel Pricing System by selecting a top-level architectural pattern and decomposing the system into its primary structural elements. This iteration sets the foundation upon which all subsequent iterations will build.

**Selected Drivers:**

| Driver | Description | Rationale for inclusion |
|--------|-------------|------------------------|
| CRN-1 | Establish the overall initial system structure | Core concern of this iteration |
| CRN-2 | Leverage team knowledge of Java, Angular, and Kafka | Technology choices must be reflected in the structure |
| CON-1 | Users interact via web browser across platforms/devices | Mandates a web-accessible front-end tier |
| CON-2 | Users managed via cloud identity service; resources hosted in cloud | Mandates integration with an external identity service and cloud hosting |
| CON-3 | Code hosted on the company's proprietary Git platform | Constrains repository structure and CI/CD topology |
| CON-6 | Prefer cloud-native approach | Influences deployment topology and structural choices |
| QA-5 | Security — credentials validated by identity service; role-based access | Requires an authentication/authorisation boundary in the structure |
| QA-7 | Deployability — no code changes when migrating between environments | Requires environment-agnostic configuration and containerisation |

---

### ADD Step 3 — Element(s) to Refine

**Element selected:** The system itself (the entire HPS), treated as a single black box.

This is a greenfield system (complete replacement of an existing system — see Design Purpose). No internal structure has been established yet. The refinement activity in this iteration decomposes the black-box system into its top-level structural elements by applying an appropriate architectural pattern.

---

### ADD Step 4 — Candidate Design Concepts and Chosen One(s) with Rationale

#### Candidate Concepts Considered

##### Candidate A — Monolithic Three-Tier Architecture
A single deployable back-end application with a relational database and an Angular SPA front-end.

- **Pros:** Simple to develop initially; team familiarity.
- **Cons:** Conflicts with CON-6 (cloud-native preference); makes QA-4 (scalability) and QA-3 (availability) harder to achieve; does not naturally accommodate Kafka (CRN-2); creates a single point of failure; difficult to scale individual concerns independently.

##### Candidate B — Microservices Architecture
Each business capability is an independently deployable service.

- **Pros:** Aligns with CON-6 (cloud-native); enables independent scaling; supports Kafka-based async communication (CRN-2).
- **Cons:** Higher operational complexity; the 2-month MVP deadline (CON-4) is tight for a full microservices decomposition; risk of introducing technical debt if service boundaries are wrong (CRN-4).

##### Candidate C — Modular Back-end with Coarse-Grained Service Decomposition (chosen)
A well-structured back-end composed of clearly separated modules (domain services) deployed as a small number of independently deployable units, fronted by an API Gateway, with an Angular SPA, and Kafka as the internal/external event bus. The decomposition is coarse-grained enough to meet the MVP deadline (CON-4) while preserving the ability to extract finer-grained microservices later (CRN-4, CON-6).

- **Pros:**
  - Aligns with CON-6 (cloud-native) through containerisation and cloud hosting.
  - Accommodates CRN-2 (Java back-end, Angular front-end, Kafka).
  - Achievable within the 2-month MVP window (CON-4).
  - Avoids premature over-decomposition (CRN-4).
  - API Gateway provides a single security enforcement point (QA-5).
  - Environment-specific configuration externalised via cloud-native config mechanisms (QA-7).
- **Cons:** Some coupling remains within the back-end modules; must be managed through disciplined module boundaries.

**Trade-offs made explicit:**
- Full microservices (Candidate B) would better serve long-term scalability but conflicts with the 2-month MVP constraint (CON-4) and risks technical debt from premature decomposition (CRN-4). Candidate C defers that decomposition without foreclosing it.
- A monolith (Candidate A) would be fastest to build but conflicts with CON-6 and makes QA-3/QA-4 harder to satisfy later.

#### Additional Design Concepts Chosen

| Concept | Justification |
|---------|--------------|
| **Angular SPA** as the front-end | CON-1 (browser-based, cross-platform), CRN-2 (team Angular knowledge) |
| **API Gateway** (cloud-managed) | QA-5 (single auth enforcement point), CON-2 (cloud identity integration), CON-5 (REST API surface), QA-6 (future protocol extension point) |
| **Kafka** as the event/messaging bus | CRN-2 (team Kafka knowledge), QA-1 (fast price publication), QA-2 (reliable delivery) |
| **Cloud identity service** for authentication | CON-2 (users managed via cloud provider identity service) |
| **Containerised deployment** (Docker + cloud container orchestration) | CON-6 (cloud-native), QA-7 (no code changes across environments) |
| **External configuration** (environment variables / cloud config service) | QA-7 (deployability — no code changes between environments) |

---

### ADD Step 5 — Instantiated Elements, Responsibilities, and Interfaces

#### Instantiated Elements

| Element ID | Element Name | Type | Responsibilities |
|------------|-------------|------|-----------------|
| EL-1 | **HPS Web Application (SPA)** | Front-end (Angular) | Renders the UI for business users and administrators; communicates with the back-end exclusively through the API Gateway; handles login redirect to the cloud identity service. |
| EL-2 | **API Gateway** | Infrastructure / Cross-cutting | Single entry point for all HTTP/REST traffic from the SPA and external systems; enforces authentication (JWT validation against cloud identity service); performs per-request authorisation checks against EL-5; routes requests to back-end services; provides rate limiting and TLS termination. |
| EL-3 | **Pricing Service** | Back-end module (Java) | Manages base prices and fixed prices per hotel/date; computes derived rate prices; exposes REST endpoints for price modification and price query; publishes price-change events to Kafka. |
| EL-4 | **Hotel & Rate Management Service** | Back-end module (Java) | Manages hotel information, room types, tax rates, and rate definitions/business rules (HPS-4, HPS-5). |
| EL-5 | **User Management Service** | Back-end module (Java) | Manages user permissions and hotel authorisations (HPS-6); delegates credential validation to the cloud identity service; responds to per-request authorisation queries from the API Gateway. |
| EL-6 | **Price Publication Consumer** | Back-end module (Java) | Consumes price-change events from Kafka; pushes updated prices to the Channel Management System via REST; makes prices available for external query. |
| EL-7 | **Kafka Event Bus** | Messaging infrastructure | Durable, ordered event log for price-change events; decouples the Pricing Service from downstream consumers. |
| EL-8 | **Cloud Identity Service** | External system (cloud provider) | Validates user credentials; issues JWT tokens; manages user identities. |
| EL-9 | **Channel Management System** | External system | Receives pushed price updates from HPS; external system not owned by HPS. |
| EL-10 | **HPS Database** | Data store (cloud-hosted relational DB) | Persistent storage for hotel data, rate definitions, prices, and user permissions. |

#### Interfaces

| Interface | From | To | Protocol / Mechanism | Notes |
|-----------|------|----|---------------------|-------|
| IF-1 | EL-1 (SPA) | EL-2 (API Gateway) | HTTPS / REST (JSON) | All SPA traffic goes through the gateway |
| IF-2 | EL-2 (API Gateway) | EL-3 (Pricing Service) | HTTP / REST (internal) | Routed price query and modification requests |
| IF-3 | EL-2 (API Gateway) | EL-4 (Hotel & Rate Mgmt) | HTTP / REST (internal) | Routed hotel/rate management requests |
| IF-4 | EL-2 (API Gateway) | EL-5 (User Mgmt Service) | HTTP / REST (internal) | Routed user administration requests (HPS-6) |
| IF-5 | EL-2 (API Gateway) | EL-8 (Cloud Identity) | HTTPS / OAuth 2.0 / OIDC | JWT validation on every inbound request |
| IF-6 | EL-3 (Pricing Service) | EL-7 (Kafka) | Kafka Producer API | Publishes `PriceChanged` events |
| IF-7 | EL-7 (Kafka) | EL-6 (Price Publication Consumer) | Kafka Consumer API | Delivers `PriceChanged` events |
| IF-8 | EL-6 (Price Publication Consumer) | EL-9 (Channel Mgmt System) | HTTPS / REST | Pushes price updates (CON-5) |
| IF-9 | EL-3, EL-4, EL-5, EL-6 | EL-10 (HPS Database) | JDBC / SQL | Persistent read/write operations |
| IF-10 | External Systems | EL-2 (API Gateway) | HTTPS / REST | External price query API (HPS-3) |
| IF-11 | EL-2 (API Gateway) | EL-5 (User Mgmt Service) | HTTP / REST (internal) | Per-request authorisation check: "does this JWT holder have permission to perform this action on this hotel?" Detail of the authorisation flow deferred to Iteration 2. |

---

### ADD Step 6 — Views and Design Decisions

#### View 1 — System Context Diagram

```plantuml
@startuml HPS_Context
skinparam rectangle {
  BackgroundColor #DDEEFF
  BorderColor #336699
}
skinparam actor {
  BackgroundColor #FFFFCC
  BorderColor #999900
}

title Hotel Pricing System — System Context

actor "Business User /\nAdministrator" as User
actor "External System\n(Price Query)" as ExtSys

rectangle "Hotel Pricing System\n(HPS)" as HPS

rectangle "Cloud Identity\nService" as IdSvc #FFEECC
rectangle "Channel Management\nSystem" as CMS #FFEECC

User --> HPS : Uses via\nweb browser\n(HTTPS/REST)
ExtSys --> HPS : Queries prices\n(HTTPS/REST)
HPS --> IdSvc : Validates credentials /\nJWT issuance\n(OAuth 2.0 / OIDC)
HPS --> CMS : Pushes price updates\n(HTTPS/REST)

note right of HPS
  Hosted in cloud (CON-2, CON-6)
  Code on proprietary Git (CON-3)
end note
@enduml
```

---

#### View 2 — Top-Level Component Diagram

```plantuml
@startuml HPS_TopLevel_Components
skinparam component {
  BackgroundColor #DDEEFF
  BorderColor #336699
}
skinparam database {
  BackgroundColor #E8F5E9
  BorderColor #388E3C
}
skinparam queue {
  BackgroundColor #FFF9C4
  BorderColor #F9A825
}
skinparam rectangle {
  BackgroundColor #FFEECC
  BorderColor #CC8800
}

title Hotel Pricing System — Top-Level Component View

actor "Business User /\nAdministrator" as User
actor "External System" as ExtSys

rectangle "Cloud Identity Service\n[EL-8] (CON-2)" as IdSvc
rectangle "Channel Management\nSystem [EL-9] (CON-5)" as CMS

package "HPS — Cloud-Hosted (CON-6)" {

  component "[EL-1]\nHPS Web Application\n(Angular SPA)" as SPA

  component "[EL-2]\nAPI Gateway\n(Auth + Authorisation\n+ Routing)" as GW

  component "[EL-3]\nPricing Service\n(Java)" as PS

  component "[EL-4]\nHotel & Rate\nManagement Service\n(Java)" as HRM

  component "[EL-5]\nUser Management\nService (Java)" as UMS

  component "[EL-6]\nPrice Publication\nConsumer (Java)" as PPC

  queue "[EL-7]\nKafka Event Bus" as Kafka

  database "[EL-10]\nHPS Database\n(Cloud Relational DB)" as DB
}

User --> SPA : HTTPS (browser)\n(CON-1)
ExtSys --> GW : HTTPS/REST (IF-10)

SPA --> GW : HTTPS/REST (IF-1)

GW --> IdSvc : OAuth2/OIDC\nJWT validation (IF-5)
GW --> UMS : Authorisation check\n(IF-11)
GW --> PS  : HTTP/REST (IF-2)
GW --> HRM : HTTP/REST (IF-3)
GW --> UMS : HTTP/REST\nAdmin (IF-4)

PS  --> Kafka : Kafka Producer (IF-6)
Kafka --> PPC : Kafka Consumer (IF-7)
PPC --> CMS : HTTPS/REST (IF-8)

PS  --> DB : JDBC (IF-9)
HRM --> DB : JDBC (IF-9)
UMS --> DB : JDBC (IF-9)
PPC --> DB : JDBC (IF-9)
@enduml
```

---

#### View 3 — Deployment Sketch

```plantuml
@startuml HPS_Deployment
skinparam node {
  BackgroundColor #E3F2FD
  BorderColor #1565C0
}
skinparam component {
  BackgroundColor #DDEEFF
  BorderColor #336699
}
skinparam database {
  BackgroundColor #E8F5E9
  BorderColor #388E3C
}

title Hotel Pricing System — Deployment View (Iteration 1 Sketch)

node "User Device\n(Browser — CON-1)" as Browser {
  component "Angular SPA\n[EL-1]" as SPA
}

node "Cloud Provider (CON-2, CON-6)" {

  node "Container Orchestration\n(e.g. Kubernetes)" as K8s {
    component "API Gateway [EL-2]\n(Auth + Authorisation\n+ Routing)" as GW
    component "Pricing Service\n[EL-3]" as PS
    component "Hotel & Rate Mgmt\n[EL-4]" as HRM
    component "User Mgmt Service\n[EL-5]" as UMS
    component "Price Publication\nConsumer [EL-6]" as PPC
  }

  node "Managed Kafka\n[EL-7]" as Kafka

  database "Cloud Relational DB\n[EL-10]" as DB

  node "Cloud Identity\nService [EL-8]" as IdSvc
}

node "External\nChannel Mgmt System\n[EL-9]" as CMS

Browser --> GW : HTTPS (IF-1)
GW --> IdSvc : OIDC/OAuth2 (IF-5)
GW --> UMS : Authorisation\ncheck (IF-11)
GW --> PS : HTTP/REST (IF-2)
GW --> HRM : HTTP/REST (IF-3)
GW --> UMS : HTTP/REST\nAdmin (IF-4)
PS --> Kafka : Kafka Producer (IF-6)
Kafka --> PPC : Kafka Consumer (IF-7)
PPC --> CMS : HTTPS/REST (IF-8)
PS --> DB : JDBC (IF-9)
HRM --> DB : JDBC (IF-9)
UMS --> DB : JDBC (IF-9)
PPC --> DB : JDBC (IF-9)

note bottom of K8s
  Each container reads config from
  environment variables / cloud config
  service — no code changes between
  environments (QA-7)
end note
@enduml
```

---

#### View 4 — Candidate Repository Structure (CON-3)

```plantuml
@startuml HPS_Repositories
skinparam rectangle {
  BackgroundColor #EDE7F6
  BorderColor #4527A0
}
skinparam note {
  BackgroundColor #FFF9C4
  BorderColor #F9A825
}

title HPS — Candidate Repository Structure (CON-3)

rectangle "Proprietary Git Platform" as Git {
  rectangle "hps-spa\n(Angular SPA — EL-1)" as R1
  rectangle "hps-pricing-service\n(Pricing Service — EL-3)" as R2
  rectangle "hps-hotel-rate-service\n(Hotel & Rate Mgmt — EL-4)" as R3
  rectangle "hps-user-service\n(User Mgmt Service — EL-5)" as R4
  rectangle "hps-publication-consumer\n(Price Publication Consumer — EL-6)" as R5
  rectangle "hps-infrastructure\n(IaC, Kafka config,\nDB migrations)" as R6
}

note bottom of Git
  One repository per deployable unit.
  Confirmed structure deferred to Iteration 4
  (CRN-3, CRN-5). All repos hosted on the
  company proprietary Git platform (CON-3).
end note
@enduml
```

---

#### Design Decisions

| ID | Decision | Rationale | Drivers |
|----|----------|-----------|---------|
| DD-1 | Adopt a **modular back-end with coarse-grained service decomposition** (four Java back-end modules) rather than a full monolith or fine-grained microservices | Balances the 2-month MVP deadline with the need for a cloud-native, evolvable structure; avoids premature decomposition that would introduce technical debt | CRN-1, CRN-4, CON-4, CON-6 |
| DD-2 | Use **Angular SPA** as the front-end | Team has Angular knowledge; browser-based access satisfies cross-platform requirement | CRN-2, CON-1 |
| DD-3 | Use **Java** for all back-end modules | Team has Java knowledge; consistent technology stack reduces cognitive overhead | CRN-2 |
| DD-4 | Introduce an **API Gateway** as the single entry point | Provides a single authentication and authorisation enforcement point; decouples external protocol from internal routing; enables future protocol extension without modifying core components | QA-5, CON-2, CON-5, QA-6 |
| DD-5 | Use **Kafka** as the internal event bus for price-change events | Team has Kafka knowledge; provides durable, ordered, reliable event delivery between Pricing Service and Price Publication Consumer; decouples producers from consumers | CRN-2, QA-1, QA-2 |
| DD-6 | Delegate authentication to the **Cloud Identity Service** via OAuth 2.0 / OIDC | Users are managed via the cloud provider's identity service per constraint; JWT tokens validated at the API Gateway enforce role-based access | CON-2, QA-5 |
| DD-7 | Host all back-end components in **cloud container orchestration** (e.g. Kubernetes) | Aligns with cloud-native preference; enables environment-agnostic deployments via externalised configuration; supports future independent scaling of modules | CON-6, QA-7, CRN-1 |
| DD-8 | Externalise all environment-specific configuration via **environment variables / cloud config service** | Ensures no code modifications are needed when migrating between non-production environments | QA-7 |
| DD-9 | Use a **single cloud-hosted relational database** shared across back-end modules at this stage | Sufficient for the initial structure; avoids premature data-store decomposition while module boundaries are still being established; can be split per service in later iterations if needed | CRN-1, CRN-4, CON-4 |
| DD-10 | Interact with the **Channel Management System via REST** | Existing systems are accessed via REST APIs per constraint; the Price Publication Consumer encapsulates this integration so the protocol can be changed later without affecting other modules | CON-5, QA-6 |
| DD-11 | Host source code on the **company's proprietary Git platform**, with one repository per deployable unit as the candidate structure | Mandated by constraint; candidate structure is: hps-spa, hps-pricing-service, hps-hotel-rate-service, hps-user-service, hps-publication-consumer, hps-infrastructure. Final repository structure and branching strategy to be confirmed in Iteration 4 (CRN-3, CRN-5) | CON-3, CRN-3, CRN-5 |
| DD-12 | Introduce **IF-11** as a dedicated per-request authorisation interface between the API Gateway (EL-2) and the User Management Service (EL-5) | Ensures that after JWT validation, every request is checked against per-hotel permission data held in EL-5 before being routed to a back-end module; satisfies the structural requirement of QA-5 at this level of detail; the authorisation flow internals are deferred to Iteration 2 | QA-5, HPS-1, HPS-6 |

---

### ADD Step 7 — Analysis of Current Design

#### Driver-by-Driver Verdict

| # | Driver ID | One-line restatement | Verdict | Justification |
|---|-----------|---------------------|---------|---------------|
| 1 | **CRN-1** | Establish the overall initial system structure. | **SATISFIED** | Ten named elements (EL-1 through EL-10) with explicit responsibilities and eleven interfaces (IF-1 through IF-11) are defined. Four complementary views (context, component, deployment, repository) together establish a coherent initial structure. DD-1 records the governing structural decision. |
| 2 | **CRN-2** | Leverage team knowledge of Java, Angular, and Kafka. | **SATISFIED** | DD-2 selects Angular for EL-1; DD-3 selects Java for EL-3, EL-4, EL-5, EL-6; DD-5 selects Kafka for EL-7. All three technologies are explicitly instantiated as named elements and appear in the component and deployment views. |
| 3 | **CON-1** | Users interact via web browser across platforms and devices. | **SATISFIED** | EL-1 is an Angular SPA delivered to the browser over HTTPS (IF-1). The deployment view shows the SPA running in the user's browser node. No platform-specific technology is introduced. DD-2 records the rationale. |
| 4 | **CON-2** | Users managed via cloud identity service; resources hosted in cloud. | **SATISFIED** | EL-8 (Cloud Identity Service) is instantiated as an external element; IF-5 defines the OAuth 2.0 / OIDC interface between EL-2 and EL-8. DD-6 records the delegation decision. All back-end elements are placed inside the "Cloud Provider" node in the deployment view. |
| 5 | **CON-3** | Code hosted on the company's proprietary Git platform. | **SATISFIED** | DD-11 records the decision and defines a candidate repository structure (one repo per deployable unit, plus one infrastructure repo) hosted on the proprietary Git platform. View 4 illustrates this structure. Final confirmation of branching strategy and pipeline topology is deferred to Iteration 4 as a residual issue, but the structural implication of CON-3 is now concretely addressed. |
| 6 | **CON-6** | Prefer a cloud-native approach. | **SATISFIED** | DD-7 selects cloud container orchestration (Kubernetes) for all back-end modules; DD-8 externalises configuration; DD-9 uses a cloud-hosted relational database; the deployment view places all elements inside a "Cloud Provider" node. The modular decomposition (DD-1) is explicitly justified against CON-6. |
| 7 | **QA-5** | Credentials validated by identity service; role-based access enforced. | **SATISFIED** | The structural boundary is fully established: EL-2 (API Gateway) validates JWTs against EL-8 via IF-5 (DD-6); EL-2 performs per-request authorisation checks against EL-5 via IF-11 (DD-12); EL-5 holds per-hotel permission data. The two-step security flow (authentication then authorisation) is structurally present. The internal detail of the authorisation flow is appropriately deferred to Iteration 2. |
| 8 | **QA-7** | No code modifications required when migrating between non-production environments. | **SATISFIED** | DD-7 (containerised deployment) and DD-8 (externalised configuration via environment variables / cloud config service) together ensure that the same container images run in any environment with only configuration changes. This is reflected in the deployment view note. |

---

#### Residual Issues

| # | Issue | Related Driver(s) | Suggested Iteration |
|---|-------|-------------------|---------------------|
| R-1 | **CI/CD pipeline topology and branching strategy not yet defined.** The candidate repository structure is established (DD-11, View 4) but the pipeline stages, branching model, and environment promotion flow are unspecified. | CON-3, CRN-3, CRN-5 | Iteration 4 (Development and Operations) |
| R-2 | **Authorisation flow internals are unspecified.** IF-11 establishes the structural interface for per-request authorisation checks between EL-2 and EL-5, but the mechanism by which JWT claims are mapped to per-hotel permissions, and how EL-5 responds, is not yet designed. | QA-5, HPS-1, HPS-6 | Iteration 2 (Primary Functionality) |
| R-3 | **Price publication reliability and performance not yet designed.** QA-1 (100 ms publication latency) and QA-2 (100% reliable delivery) require internal design of EL-3 and EL-6 — including retry logic, idempotency, and Kafka topic configuration — that is deferred. | QA-1, QA-2, HPS-2 | Iteration 3 (Reliability and Availability) |
| R-4 | **Availability and scalability mechanisms are absent.** QA-3 (99.9% uptime) and QA-4 (up to 1,000,000 queries/day) require replication, load balancing, and caching strategies. The container orchestration node implies these are possible but does not specify them. | QA-3, QA-4 | Iteration 3 (Reliability and Availability) |
| R-5 | **Shared database is a structural risk.** DD-9 deliberately uses a single shared relational database. This may become a bottleneck for QA-4 (scalability) and a coupling point that conflicts with future microservices extraction. Must be revisited once module boundaries are confirmed. | QA-4, CRN-4, CON-6 | Iteration 2 or 3 |
| R-6 | **Monitorability infrastructure is absent.** QA-8 (100% of price-publication metrics collectable on demand) requires a monitoring/observability component. No such element has been introduced yet. | QA-8 | Iteration 4 (Development and Operations) |
| R-7 | **Testability strategy is absent.** QA-9 (100% integration testing independent of external systems) requires test doubles or contract-testing mechanisms for EL-8 (Cloud Identity) and EL-9 (Channel Management System). No such strategy has been defined. | QA-9 | Iteration 4 (Development and Operations) |
| R-8 | **Work allocation across the team is unaddressed.** CRN-3 requires that the architecture supports parallel development. The module decomposition provides a natural basis but explicit team-to-module assignments and interface contracts have not been defined. | CRN-3 | Iteration 4 (Development and Operations) |

### ADD Step 7 — Mid-iteration self-reflection (post-draft)

_The reflection below was produced by the agent on its first draft, before applying revisions. The Step 7 verdict on the revised design appears within the revised output above._

---

#### Driver-by-Driver Verdict

| # | Driver ID | One-line restatement | Verdict | Justification |
|---|-----------|---------------------|---------|---------------|
| 1 | **CRN-1** | Establish the overall initial system structure. | **SATISFIED** | The draft decomposes the black-box HPS into ten named elements (EL-1 through EL-10) with explicit responsibilities and interfaces (IF-1 through IF-10). Three complementary views (context, component, deployment) together establish a coherent initial structure. DD-1 records the governing structural decision. |
| 2 | **CRN-2** | Leverage team knowledge of Java, Angular, and Kafka. | **SATISFIED** | DD-2 selects Angular for EL-1; DD-3 selects Java for EL-3, EL-4, EL-5, EL-6; DD-5 selects Kafka for EL-7. All three technologies are explicitly instantiated as named elements and appear in the component and deployment views. |
| 3 | **CON-1** | Users interact via web browser across platforms and devices. | **SATISFIED** | EL-1 is an Angular SPA delivered to the browser over HTTPS (IF-1). The deployment view shows the SPA running in the user's browser node. No platform-specific technology is introduced. DD-2 records the rationale. |
| 4 | **CON-2** | Users managed via cloud identity service; resources hosted in cloud. | **SATISFIED** | EL-8 (Cloud Identity Service) is instantiated as an external element; IF-5 defines the OAuth 2.0 / OIDC interface between EL-2 (API Gateway) and EL-8. DD-6 records the delegation decision. All back-end elements are placed inside the "Cloud Provider" node in the deployment view. |
| 5 | **CON-3** | Code hosted on the company's proprietary Git platform. | **PARTIALLY SATISFIED** | DD-11 records the decision and states that all HPS repositories will reside on the proprietary Git platform. However, the draft does not define the repository structure (e.g., mono-repo vs. per-module repos), nor does it show how the Git platform connects to any CI/CD pipeline. The structural implication of CON-3 is acknowledged but not elaborated. |
| 6 | **CON-6** | Prefer a cloud-native approach. | **SATISFIED** | DD-7 selects cloud container orchestration (Kubernetes) for all back-end modules; DD-8 externalises configuration; DD-9 uses a cloud-hosted relational database; the deployment view places all elements inside a "Cloud Provider" node. The modular decomposition (DD-1) is explicitly justified against CON-6. |
| 7 | **QA-5** | Credentials validated by identity service; role-based access enforced. | **PARTIALLY SATISFIED** | The structural boundary is established: EL-2 (API Gateway) is the single authentication enforcement point (DD-4, DD-6); IF-5 defines the OIDC/OAuth 2.0 link to EL-8; EL-5 (User Management Service) holds authorisation data. However, the draft does not specify *how* the JWT claims are mapped to per-hotel authorisation rules inside EL-5, nor does it define the authorisation flow between EL-2 and EL-5 at runtime. The security structure is present but the authorisation detail is deferred. |
| 8 | **QA-7** | No code modifications required when migrating between non-production environments. | **SATISFIED** | DD-7 (containerised deployment) and DD-8 (externalised configuration via environment variables / cloud config service) together ensure that the same container images run in any environment with only configuration changes. This is reflected in the deployment view note and in the interface table. |

---

#### Residual Issues

| # | Issue | Related Driver(s) | Suggested Iteration |
|---|-------|-------------------|---------------------|
| R-1 | **Repository and CI/CD structure not defined.** CON-3 is acknowledged (DD-11) but the number of repositories, branching strategy, and pipeline topology are unspecified. This is needed to support CRN-3 (work allocation) and CRN-5 (continuous deployment infrastructure). | CON-3, CRN-3, CRN-5 | Iteration 4 (Development and Operations) |
| R-2 | **Authorisation flow between API Gateway and User Management Service is unspecified.** QA-5 requires that after login users only see functions they are authorised to use. The mechanism by which JWT claims are enriched or checked against per-hotel permissions in EL-5 is not yet designed. | QA-5, HPS-1, HPS-6 | Iteration 2 (Primary Functionality) |
| R-3 | **Price publication reliability and performance not yet designed.** QA-1 (100 ms publication latency) and QA-2 (100% reliable delivery) are not in scope for Iteration 1 but the Kafka-based structure (EL-7, EL-6) only partially addresses them. The internal design of EL-3 and EL-6 — including retry logic, idempotency, and Kafka topic configuration — is deferred. | QA-1, QA-2, HPS-2 | Iteration 3 (Reliability and Availability) |
| R-4 | **Availability and scalability mechanisms are absent.** QA-3 (99.9% uptime) and QA-4 (up to 1,000,000 queries/day) require replication, load balancing, and caching strategies that are not yet addressed. The container orchestration node in the deployment view implies these are possible but does not specify them. | QA-3, QA-4 | Iteration 3 (Reliability and Availability) |
| R-5 | **Shared database is a structural risk.** DD-9 deliberately uses a single shared relational database for all back-end modules. This is a known trade-off that may become a bottleneck for QA-4 (scalability) and a coupling point that conflicts with future microservices extraction. It must be revisited once module boundaries are confirmed. | QA-4, CRN-4, CON-6 | Iteration 2 or 3 |
| R-6 | **Monitorability infrastructure is absent.** QA-8 (100% of price-publication metrics collectable on demand) requires a monitoring/observability component (e.g., metrics endpoint, tracing, log aggregation). No such element has been introduced yet. | QA-8 | Iteration 4 (Development and Operations) |
| R-7 | **Testability strategy is absent.** QA-9 (100% integration testing independent of external systems) requires test doubles or contract-testing mechanisms for EL-8 (Cloud Identity) and EL-9 (Channel Management System). No such strategy has been defined. | QA-9 | Iteration 4 (Development and Operations) |
| R-8 | **Work allocation across the team is unaddressed.** CRN-3 requires that the architecture supports parallel development by team members. The module decomposition (EL-3 through EL-6) provides a natural basis for this, but explicit team-to-module assignments and interface contracts have not been defined. | CRN-3 | Iteration 4 (Development and Operations) |

---

#### Concrete Revisions to the Draft

##### Revision 1 — Strengthen DD-11 to partially address CON-3 more concretely
**Current state:** DD-11 simply states "all HPS repositories will reside on the proprietary Git platform."
**Proposed revision:** Add a note to DD-11 stating that the repository structure (one repo per deployable module: SPA, Pricing Service, Hotel & Rate Management Service, User Management Service, Price Publication Consumer, and one infrastructure-as-code repo) is a candidate structure to be confirmed in Iteration 4. This makes the partial satisfaction of CON-3 more honest and gives Iteration 4 a concrete starting point.

##### Revision 2 — Add an interface between API Gateway and User Management Service for authorisation checks
**Current state:** IF-4 routes user-management *administration* requests from EL-2 to EL-5, but there is no interface defined for the runtime authorisation check (i.e., "does this JWT holder have permission to manage hotel X?").
**Proposed revision:** Add **IF-11: EL-2 → EL-5, HTTP/REST, purpose: per-request authorisation check** to the interface table, with a note that the detailed flow is deferred to Iteration 2. This makes QA-5 more than partially satisfied at the structural level without over-specifying the mechanism prematurely.

##### Revision 3 — No other revisions needed
All remaining residual issues (R-3 through R-8) are correctly scoped to Iterations 2–4 per the iteration plan. Addressing them now would violate the iteration boundaries. The three views are syntactically valid PlantUML and render meaningful diagrams. The element and interface tables are internally consistent. The trade-off between Candidates A, B, and C is explicit and traceable to named drivers.

---

#### Summary Judgement

The draft successfully establishes the overall system structure (CRN-1) and is internally consistent. Six of the eight in-scope drivers are **SATISFIED**; two (CON-3, QA-5) are **PARTIALLY SATISFIED** due to deliberate deferral of detail that belongs in later iterations. Two targeted revisions (above) would raise the draft's quality without overstepping the iteration boundary. No driver is **UNSATISFIED**.

---

## Iteration 2 — Identifying the Structures to Support Primary Functionality

_revise turn 6 @ 2026-06-09T04:31:55.801969Z_  
_reflect turn 5 @ 2026-06-09T04:29:26.704959Z_

### ADD Steps 2..6 (revised design)

### ADD Step 2 — Iteration Goal & Selected Drivers

**Iteration Goal:** Decompose the architectural elements identified in Iteration 1 into finer-grained components that realize all six primary use cases (HPS-1 through HPS-6) and satisfy the 100 ms price-publication performance requirement (QA-1). The decomposition must respect the REST-first integration constraint (CON-5) and leverage the team's existing technology knowledge (CRN-2).

**Selected Drivers:**

| Driver | Description |
|--------|-------------|
| HPS-1 | Login — credential validation via user identity service |
| HPS-2 | Modify prices — recompute rates, simulate, publish to channel management |
| HPS-3 | Query prices — via UI or query API |
| HPS-4 | Manage hotels — hotel info, tax rates, room types |
| HPS-5 | Manage rates — rate definitions and business rules |
| HPS-6 | Manage users — user permission management |
| QA-1  | Price publication within 100 ms after base price change |
| CON-5 | Initial integration via REST APIs; later may need other protocols |
| CRN-2 | Leverage Java, Angular, Kafka |

---

### ADD Step 3 — Element(s) to Refine

From Iteration 1, the overall system structure was established as a **cloud-native, microservices-based architecture** with the following top-level elements:

1. **Frontend (Angular SPA)** — browser-based UI
2. **API Gateway** — single entry point for all client requests
3. **Backend Services layer** — business logic services
4. **Messaging Infrastructure (Kafka)** — asynchronous event bus
5. **Data Stores** — persistent storage per service
6. **External Systems** — Cloud Identity Service, Channel Management System

The elements refined in this iteration are:

- **API Gateway** — to expose the correct endpoint groups for each use case
- **Backend Services layer** — decomposed into specific services aligned with functional domains
- **Messaging Infrastructure (Kafka)** — specific topics, producers, and consumers defined for price publication (QA-1) and configuration propagation (HPS-4, HPS-5)

The **Frontend (Angular SPA)** is refined only to the extent of identifying which backend endpoints it calls; its internal structure is deferred.

---

### ADD Step 4 — Candidate Design Concepts and Chosen Concepts with Rationale

#### 4.1 Decomposition of Backend Services

**Candidate A — Monolithic backend service**
All use cases handled in a single deployable unit.
- *Pro:* Simple deployment, no inter-service latency.
- *Con:* Contradicts the cloud-native constraint (CON-6), prevents independent scaling of the query path (QA-4), and makes it harder to allocate work across the team (CRN-3). Introduces technical debt (CRN-4).

**Candidate B — Domain-aligned microservices**
Separate services per functional domain: Auth, Price Management, Price Query, Hotel Management, Rate Management, User Management, and a dedicated Channel Management Adapter.
- *Pro:* Aligns with CON-6 (cloud-native), enables independent scaling of the query path (QA-4), supports team work allocation (CRN-3), and isolates the performance-critical price-publication path (QA-1).
- *Con:* Higher operational complexity; mitigated by cloud-native tooling (CON-6, CRN-2).

**✅ Chosen: Candidate B — Domain-aligned microservices**
*Rationale:* Drivers QA-1, QA-4, CON-6, and CRN-3 all push toward decomposition. The team already knows Java and Kafka (CRN-2), which are well-suited to building and operating microservices.

---

#### 4.2 Price Publication Mechanism (QA-1 — 100 ms)

**Candidate A — Synchronous REST chain**
Price Management Service calls Channel Management and updates the query store synchronously.
- *Pro:* Simple to reason about.
- *Con:* Cumulative latency of sequential REST calls makes the 100 ms budget very difficult to meet (QA-1). Also undermines reliability if any downstream call fails (QA-2).

**Candidate B — Event-driven publication via Kafka**
When a price change is committed, Price Management Service publishes a `PriceUpdated` event to a Kafka topic. Price Query Service and Channel Management Adapter consume the event independently and in parallel.
- *Pro:* Decouples producers from consumers; parallel consumption keeps end-to-end latency well within 100 ms (QA-1). Kafka's durable log supports QA-2. Aligns with CRN-2 (team knows Kafka).
- *Con:* Eventual consistency between write and read paths; acceptable because QA-1 specifies publication within 100 ms, not strict synchronous consistency.

**✅ Chosen: Candidate B — Event-driven publication via Kafka**
*Rationale:* QA-1 (100 ms), QA-2 (reliability), and CRN-2 (Kafka expertise) all favour this approach. The trade-off of eventual consistency is explicitly acceptable given the scenario wording.

---

#### 4.3 REST API Layer (CON-5 / QA-6)

**Candidate A — Services expose REST directly to the frontend**
Each service has its own public REST endpoint.
- *Con:* Couples the frontend to individual service addresses; complicates security (QA-5) and future protocol addition (QA-6).

**Candidate B — API Gateway with service-specific route groups**
The API Gateway routes requests to the appropriate backend service. Each service exposes an internal REST interface consumed only by the gateway.
- *Pro:* Single public surface for security enforcement (QA-5); adding a gRPC endpoint later (QA-6) only requires a new gateway route or adapter, not changes to core services.

**✅ Chosen: Candidate B — API Gateway with route groups**
*Rationale:* CON-5, QA-5, and QA-6 all support centralising protocol handling at the gateway.

---

### ADD Step 5 — Instantiated Elements, Responsibilities, and Interfaces

#### 5.1 Instantiated Elements

| Element | Type | Responsibilities |
|---------|------|-----------------|
| **Angular SPA** | Frontend | Renders login, price modification, price query, hotel/rate/user management UIs. Communicates exclusively with the API Gateway over HTTPS/REST. |
| **API Gateway** | Infrastructure | Routes inbound REST requests to the correct backend service. Validates JWT bearer tokens on every request. Exposes versioned REST route groups. Acts as the single protocol-translation point for future non-REST endpoints (QA-6). |
| **Auth Service** | Microservice | Mediates login flow (HPS-1): redirects to Cloud Identity Service, validates JWT tokens, returns session context. Enforces per-hotel authorization checks. |
| **Price Management Service** | Microservice | Handles HPS-2: accepts price-change commands, runs rate recomputation (all rates and room types from the new base price), supports price simulation (preview without persistence or publication), persists committed prices, publishes `PriceUpdated` events to Kafka. Consumes `RateUpdated` and `HotelUpdated` events to keep its local rule and configuration context current. |
| **Price Query Service** | Microservice | Handles HPS-3: maintains a read-optimized price cache updated by consuming `PriceUpdated` events; serves price queries via REST query API to both UI and external systems. |
| **Hotel Management Service** | Microservice | Handles HPS-4: CRUD for hotel entities, tax rates (sub-resource), and room types (sub-resource). Publishes `HotelUpdated` events when hotel configuration changes. |
| **Rate Management Service** | Microservice | Handles HPS-5: CRUD for rate definitions and business rules. Publishes `RateUpdated` events consumed by Price Management Service. |
| **User Management Service** | Microservice | Handles HPS-6: manages user permissions via the Cloud Identity Service API. |
| **Channel Management Adapter** | Microservice / Adapter | Consumes `PriceUpdated` events from Kafka and pushes price updates to the external Channel Management System via REST (CON-5). Isolates the external integration concern from core services. |
| **Kafka Broker** | Messaging Infrastructure | Hosts topics: `price.updated`, `hotel.updated`, `rate.updated`. Provides durable, ordered, at-least-once event delivery. |
| **Price DB** | Data Store | Write-side persistent store for Price Management Service (relational, per-service isolation). |
| **Price Cache / Read DB** | Data Store | Read-optimized store for Price Query Service (low-latency key-value store). |
| **Hotel DB** | Data Store | Persistent store for Hotel Management Service. |
| **Rate DB** | Data Store | Persistent store for Rate Management Service. |
| **Cloud Identity Service** | External | Validates user credentials and issues JWT tokens (CON-2). Stores user permission data. |
| **Channel Management System** | External | Receives pushed price updates from the Channel Management Adapter. |

---

#### 5.2 Interface Definitions

| Interface | Protocol | Direction | Description |
|-----------|----------|-----------|-------------|
| SPA → API Gateway | HTTPS / REST | Outbound from SPA | All UI-initiated calls; JWT bearer token in `Authorization` header |
| API Gateway → Auth Service | HTTP / REST (internal) | Inbound to Auth | `POST /auth/login`, `GET /auth/validate` |
| API Gateway → Price Management Service | HTTP / REST (internal) | Inbound to PMS | `POST /prices/{hotelId}` (commit change), `POST /prices/{hotelId}/simulate` (preview — no persistence, no event) |
| API Gateway → Price Query Service | HTTP / REST (internal) | Inbound to PQS | `GET /prices/{hotelId}?date={date}` |
| API Gateway → Hotel Management Service | HTTP / REST (internal) | Inbound to HMS | `GET/POST/PUT/DELETE /hotels/{hotelId}`, `GET/POST/PUT/DELETE /hotels/{hotelId}/tax-rates`, `GET/POST/PUT/DELETE /hotels/{hotelId}/room-types` |
| API Gateway → Rate Management Service | HTTP / REST (internal) | Inbound to RMS | `GET/POST/PUT/DELETE /rates/{rateId}` |
| API Gateway → User Management Service | HTTP / REST (internal) | Inbound to UMS | `GET/POST/PUT /users/{userId}/permissions` |
| Price Management Service → Kafka | Kafka Producer | Outbound | Publishes to topic `price.updated` (payload: hotelId, date, recomputed rates[]) |
| Hotel Management Service → Kafka | Kafka Producer | Outbound | Publishes to topic `hotel.updated` (payload: hotelId, changed fields) |
| Rate Management Service → Kafka | Kafka Producer | Outbound | Publishes to topic `rate.updated` (payload: rateId, updated rule definition) |
| Price Query Service ← Kafka | Kafka Consumer | Inbound | Subscribes to `price.updated`; updates Price Cache / Read DB |
| Channel Management Adapter ← Kafka | Kafka Consumer | Inbound | Subscribes to `price.updated`; forwards to Channel Management System |
| **Price Management Service ← Kafka** | Kafka Consumer | Inbound | Subscribes to `hotel.updated`; refreshes local hotel-configuration context (room types, tax rates) used in rate recomputation |
| Price Management Service ← Kafka | Kafka Consumer | Inbound | Subscribes to `rate.updated`; refreshes local rate business-rule context |
| Channel Management Adapter → Channel Management System | HTTPS / REST | Outbound | Pushes price updates (CON-5) |
| Auth Service ↔ Cloud Identity Service | HTTPS / REST | Bidirectional | Token issuance and validation (CON-2) |
| User Management Service → Cloud Identity Service | HTTPS / REST | Outbound | Permission management (CON-2) |

---

#### 5.3 Price Simulation Contract (HPS-2 elaboration)

`POST /prices/{hotelId}/simulate`

- **Input:** Same request payload as the commit endpoint — new base price, target date range.
- **Processing:** Price Management Service runs the full rate-recomputation logic against the new base price using the current rate rules and hotel configuration held in its local context.
- **Output:** A preview response containing the recomputed prices for all rates and room types, clearly labelled as a simulation result.
- **Side effects:** None — no write to Price DB, no event published to Kafka, no notification to Channel Management System.
- **Purpose:** Allows the business user to inspect the effect of a price change before committing it (HPS-2 requirement: "The system allows simulating a price change before applying it").

---

### ADD Step 6 — Views and Design Decisions

#### View 1 — Component & Connector View (Primary Functional Flows)

```plantuml
@startuml HPS_Iteration2_CC

skinparam componentStyle rectangle
skinparam defaultFontSize 12

actor "Business User /\nAdministrator" as User
actor "External System" as ExtSys

cloud "Cloud Provider" {
  component "Cloud Identity\nService" as CIS
  component "Channel Management\nSystem" as CMS
}

package "HPS — Frontend" {
  component "Angular SPA" as SPA
}

package "HPS — API Layer" {
  component "API Gateway" as GW
}

package "HPS — Backend Services" {
  component "Auth Service" as AUTH
  component "Price Management\nService" as PMS
  component "Price Query\nService" as PQS
  component "Hotel Management\nService" as HMS
  component "Rate Management\nService" as RMS
  component "User Management\nService" as UMS
  component "Channel Management\nAdapter" as CMA
}

package "HPS — Messaging" {
  queue "Kafka\nprice.updated" as KPU
  queue "Kafka\nhotel.updated" as KHU
  queue "Kafka\nrate.updated" as KRU
}

package "HPS — Data Stores" {
  database "Price DB" as PDB
  database "Price Cache /\nRead DB" as PCR
  database "Hotel DB" as HDB
  database "Rate DB" as RDB
}

User --> SPA       : HTTPS
ExtSys --> GW      : REST (HPS-3)
SPA --> GW         : HTTPS / REST

GW --> AUTH        : REST /auth
GW --> PMS         : REST /prices (commit & simulate)
GW --> PQS         : REST /prices (query)
GW --> HMS         : REST /hotels
GW --> RMS         : REST /rates
GW --> UMS         : REST /users

AUTH --> CIS       : HTTPS / REST

PMS --> PDB        : read/write
PMS --> KPU        : publish PriceUpdated

HMS --> HDB        : read/write
HMS --> KHU        : publish HotelUpdated

RMS --> RDB        : read/write
RMS --> KRU        : publish RateUpdated

KPU --> PQS        : consume
KPU --> CMA        : consume

KHU --> PMS        : consume HotelUpdated\n(refresh config context)
KRU --> PMS        : consume RateUpdated\n(refresh rule context)

PQS --> PCR        : read/write

CMA --> CMS        : HTTPS / REST

UMS --> CIS        : HTTPS / REST

@enduml
```

---

#### View 2 — Sequence Diagram: HPS-2 Modify Prices — Commit Flow with Latency Budget (QA-1)

```plantuml
@startuml HPS_Iteration2_Seq_ModifyPrices

skinparam sequenceMessageAlign center
skinparam defaultFontSize 12

actor "Business User" as User
participant "Angular SPA" as SPA
participant "API Gateway" as GW
participant "Price Management\nService" as PMS
participant "Price DB" as PDB
queue     "Kafka\nprice.updated" as KPU
participant "Price Query\nService" as PQS
participant "Price Cache" as PCR
participant "Channel Mgmt\nAdapter" as CMA
participant "Channel Mgmt\nSystem" as CMS

User -> SPA  : Enter new base price\nfor hotel / date
SPA  -> GW   : POST /prices/{hotelId}\n(JWT token)
GW   -> PMS  : POST /prices/{hotelId}

note over PMS : Budget segment A\n≤ 20 ms\nRecompute all rate prices\nfrom new base price

PMS  -> PMS  : Recompute all rate prices\nfrom new base price\n(uses local rule + config context)
PMS  -> PDB  : Persist committed prices

note over KPU : Budget segment B\n≤ 10 ms\nKafka publish + broker latency

PMS  -> KPU  : Publish PriceUpdated event\n(hotelId, date, rates[])

note over KPU : QA-1 clock starts here.\nTotal budget: 100 ms.\nSegments A+B consumed: ≤ 30 ms.\nRemaining for consumers: ≤ 70 ms.

par Parallel consumers — budget segment C ≤ 20 ms each
  KPU -> PQS : Consume PriceUpdated
  PQS -> PCR : Update price cache
  note over PCR : Prices now queryable\nEnd-to-end ≤ 50 ms\n(well within 100 ms — QA-1)
else
  KPU -> CMA : Consume PriceUpdated
  CMA -> CMS : POST price update (REST)
end

PMS --> GW   : 200 OK
GW  --> SPA  : 200 OK
SPA --> User : Confirmation displayed

@enduml
```

---

#### View 3 — Sequence Diagram: HPS-2 Simulate Price (No Side Effects)

```plantuml
@startuml HPS_Iteration2_Seq_SimulatePrice

skinparam sequenceMessageAlign center
skinparam defaultFontSize 12

actor "Business User" as User
participant "Angular SPA" as SPA
participant "API Gateway" as GW
participant "Price Management\nService" as PMS

User -> SPA : Enter proposed base price\n(simulation mode)
SPA  -> GW  : POST /prices/{hotelId}/simulate\n(JWT token)
GW   -> PMS : POST /prices/{hotelId}/simulate

note over PMS : Uses current local rule\nand config context.\nNo DB write.\nNo Kafka event.

PMS  -> PMS : Recompute all rate prices\nfrom proposed base price

PMS --> GW  : 200 OK\n{ simulation: true,\n  rates: [ {rateId, previewPrice}, … ] }
GW  --> SPA : 200 OK { simulation preview }
SPA --> User : Display preview prices\n(not yet applied)

@enduml
```

---

#### View 4 — Sequence Diagram: HPS-3 Query Prices

```plantuml
@startuml HPS_Iteration2_Seq_QueryPrices

skinparam sequenceMessageAlign center
skinparam defaultFontSize 12

actor "User / External System" as Caller
participant "API Gateway" as GW
participant "Price Query\nService" as PQS
participant "Price Cache /\nRead DB" as PCR

Caller -> GW  : GET /prices/{hotelId}?date={date}\n(REST — CON-5)
GW     -> PQS : GET /prices/{hotelId}?date={date}
PQS    -> PCR : Lookup price record
PCR   --> PQS : Price record
PQS   --> GW  : 200 OK { hotelId, date, rates[] }
GW    --> Caller : 200 OK { hotelId, date, rates[] }

@enduml
```

---

#### View 5 — Sequence Diagram: HPS-1 Login

```plantuml
@startuml HPS_Iteration2_Seq_Login

skinparam sequenceMessageAlign center
skinparam defaultFontSize 12

actor "User" as User
participant "Angular SPA" as SPA
participant "API Gateway" as GW
participant "Auth Service" as AUTH
participant "Cloud Identity\nService" as CIS

User -> SPA  : Enter credentials
SPA  -> GW   : POST /auth/login\n{ username, password }
GW   -> AUTH : POST /auth/login

AUTH -> CIS  : Validate credentials\n(HTTPS / REST — CON-2)
CIS --> AUTH : JWT token (on success)

AUTH -> AUTH : Extract authorized hotel list\nfrom token claims
AUTH --> GW  : 200 OK { jwt, authorizedHotels[] }
GW  --> SPA  : 200 OK { jwt, authorizedHotels[] }
SPA --> User : Grant access;\nrender only authorized hotels

@enduml
```

---

#### Design Decisions

| ID | Decision | Rationale | Drivers |
|----|----------|-----------|---------|
| DD-2.1 | Decompose the backend into domain-aligned microservices: Auth, Price Management, Price Query, Hotel Management, Rate Management, User Management, Channel Management Adapter | Enables independent scaling of the query path, isolates the performance-critical publication path, and supports parallel team work allocation. Avoids a monolith that would contradict cloud-native goals. | CON-6, QA-1, QA-4, CRN-2, CRN-3, CRN-4 |
| DD-2.2 | Separate Price Management Service (write side) from Price Query Service (read side) using a CQRS-inspired split | The write path (recomputation, persistence, event publication) and the read path (low-latency query serving) have different performance and scaling profiles. Separating them allows the read side to be independently scaled and optimised to meet QA-4 without affecting the write side. | QA-1, QA-4, CRN-4 |
| DD-2.3 | Use Kafka as the publication bus between Price Management Service and its downstream consumers (Price Query Service, Channel Management Adapter) | Parallel, asynchronous consumption by both downstream components keeps end-to-end publication latency within the 100 ms budget (QA-1). Kafka's durable log also supports the reliability requirement (QA-2). The team already has Kafka expertise (CRN-2). | QA-1, QA-2, CRN-2 |
| DD-2.4 | Introduce a dedicated Channel Management Adapter as a separate component that consumes Kafka events and calls the external Channel Management System via REST | Isolates the external integration concern from the core Price Management Service. If the external system's protocol changes, only the adapter is modified (supports QA-6 and CRN-4). Satisfies CON-5 for the initial REST integration. | CON-5, QA-6, CRN-4 |
| DD-2.5 | All client-facing communication (SPA and external systems) is routed through the API Gateway; backend services expose only internal REST interfaces | Centralises JWT token validation (QA-5), provides a single point for future protocol extension (QA-6), and decouples the frontend from individual service addresses. | CON-5, QA-5, QA-6 |
| DD-2.6 | Auth Service delegates credential validation and token issuance to the Cloud Identity Service; User Management Service delegates permission storage to the same service | Satisfies CON-2 (users managed via cloud provider's identity service) without duplicating identity logic inside HPS. | CON-2, QA-5, HPS-1, HPS-6 |
| DD-2.7 | Each microservice owns its own dedicated data store (Price DB, Hotel DB, Rate DB, Price Cache) | Enforces service autonomy, prevents tight coupling through a shared schema, and allows each store's technology to be chosen for its access pattern (e.g., low-latency key-value store for Price Cache). | CON-6, CRN-4, QA-1, QA-4 |
| DD-2.8 | Rate Management Service publishes `rate.updated` events consumed by Price Management Service | Keeps rate business-rule changes decoupled from the price computation engine. When a rate definition changes, Price Management Service refreshes its in-memory rule set without a synchronous call to Rate Management Service. | QA-1, CRN-4, HPS-5 |
| DD-2.9 | Backend services are implemented in Java; the frontend is implemented in Angular | Directly leverages the team's existing technology knowledge, reducing ramp-up time and technical risk within the 6-month delivery window. | CRN-2, CON-4 |
| DD-2.10 | Price Management Service consumes `hotel.updated` events published by Hotel Management Service | When hotel configuration changes (room types, tax rates), Price Management Service must refresh its local context to ensure subsequent recomputations use current data. Without this consumer, a hotel configuration change would not be reflected in newly computed prices until the service restarted or polled. | HPS-2, HPS-4, QA-1 |
| DD-2.11 | The simulate endpoint (`POST /prices/{hotelId}/simulate`) is a pure read-compute operation: it accepts the same payload as the commit endpoint, runs the full recomputation logic, and returns a preview response with no side effects (no DB write, no Kafka event) | Satisfies the HPS-2 requirement that users can inspect the effect of a price change before applying it, without polluting the event log or the persistent price store with uncommitted data. | HPS-2, CRN-4 |
| DD-2.12 | Hotel Management Service exposes sub-resource endpoints for tax rates (`/hotels/{hotelId}/tax-rates`) and room types (`/hotels/{hotelId}/room-types`) in addition to the top-level hotel endpoint | The HPS-4 use case explicitly requires managing tax rates and room types as distinct entities within a hotel. Modelling them as sub-resources makes the ownership hierarchy explicit and allows them to be modified independently without replacing the entire hotel record. | HPS-4 |
| DD-2.13 | A latency budget is allocated across the price-publication path to substantiate the QA-1 claim: (A) rate recomputation in PMS ≤ 20 ms; (B) Kafka publish and broker round-trip ≤ 10 ms; (C) parallel consumer processing and cache write ≤ 20 ms each — total ≤ 50 ms, providing 50 ms headroom within the 100 ms SLA | Without an explicit budget, the 100 ms claim is an assertion rather than a design decision. Allocating the budget identifies the dominant cost centres and makes the claim falsifiable during performance testing. | QA-1 |

---

### ADD Step 7 — Analysis of Current Design

#### Driver-by-Driver Verdict

| Driver | Verdict | Justification |
|--------|---------|---------------|
| **HPS-1** | **Satisfied** | Auth Service is instantiated with full responsibility for the login flow. The `POST /auth/login` and `GET /auth/validate` interfaces are defined. The login sequence (View 5) traces the full flow from credential entry through Cloud Identity Service token issuance to authorized-hotel list delivery. DD-2.6 records the delegation rationale. Per-hotel authorization is enforced by extracting hotel claims from the JWT. |
| **HPS-2** | **Satisfied** | Price Management Service covers both the commit flow (View 2, with latency budget) and the simulation flow (View 3, with explicit no-side-effect contract documented in Step 5.3 and DD-2.11). Rate recomputation, persistence, and Kafka publication are all assigned. The `hotel.updated` consumer (DD-2.10) ensures the recomputation context stays current. |
| **HPS-3** | **Satisfied** | Price Query Service is instantiated with a read-optimized cache. View 4 shows the full query sequence for both UI users and external systems. The `GET /prices/{hotelId}?date={date}` interface is defined. The CQRS split (DD-2.2) ensures the query path is independent of the write path. |
| **HPS-4** | **Satisfied** | Hotel Management Service is instantiated with CRUD responsibility for hotel entities, tax rates, and room types. Sub-resource endpoints `/hotels/{hotelId}/tax-rates` and `/hotels/{hotelId}/room-types` are explicitly defined in the interface table (DD-2.12). The `hotel.updated` Kafka topic propagates configuration changes downstream. |
| **HPS-5** | **Partially Satisfied** | Rate Management Service is instantiated with CRUD responsibility for rate definitions and publishes `rate.updated` events consumed by Price Management Service (DD-2.8). The interface `GET/POST/PUT/DELETE /rates/{rateId}` is defined. However, the internal mechanism by which business rules are expressed, stored, and evaluated within the service is not elaborated at this level of design — this is an internal design concern deferred to detailed design. |
| **HPS-6** | **Satisfied** | User Management Service is instantiated with explicit responsibility for permission management via the Cloud Identity Service API. The `GET/POST/PUT /users/{userId}/permissions` interface is defined. DD-2.6 records the delegation rationale. |
| **QA-1** | **Satisfied** | The event-driven publication mechanism (Kafka, parallel consumers) is chosen and justified (DD-2.3). View 2 annotates the latency budget explicitly: segment A (recomputation) ≤ 20 ms, segment B (Kafka publish) ≤ 10 ms, segment C (consumer processing) ≤ 20 ms, total ≤ 50 ms — providing 50 ms headroom within the 100 ms SLA (DD-2.13). The budget is falsifiable during performance testing. |
| **CON-5** | **Satisfied** | All external-facing interfaces (SPA→Gateway, Gateway→services, Channel Management Adapter→CMS, Auth→CIS) are defined as HTTPS/REST. The Channel Management Adapter isolates the external REST call (DD-2.4). The API Gateway is positioned as the single protocol-translation point for future non-REST additions (DD-2.5), so the constraint's forward-looking clause ("later may need other protocols") is also addressed. |
| **CRN-2** | **Satisfied** | DD-2.9 assigns Java to all backend services and Angular to the frontend. Kafka is actively used for three topics (`price.updated`, `hotel.updated`, `rate.updated`) with defined producers and consumers. All three technologies named in CRN-2 are instantiated in the design. |

---

#### Residual Issues for Subsequent Iterations

| # | Issue | Relevant Driver(s) | Target Iteration |
|---|-------|--------------------|-----------------|
| R-1 | The internal business-rule representation within Rate Management Service (how rules are expressed, stored, and evaluated) is not elaborated. This is an internal design concern not required at the architectural level but should be addressed in detailed design. | HPS-5 | Detailed design / backlog |
| R-2 | **Reliability (QA-2):** Kafka's durable log is cited as a benefit (DD-2.3) but consumer offset management, at-least-once delivery guarantees, and idempotency of the Price Query Service cache update and Channel Management Adapter are not yet addressed. | QA-2 | Iteration 3 |
| R-3 | **Availability (QA-3):** The 99.9% uptime SLA for price queries is not yet addressed. Redundancy, failover, and health-check strategies for Price Query Service and Kafka are deferred. | QA-3 | Iteration 3 |
| R-4 | **Scalability (QA-4):** The CQRS split (DD-2.2) and per-service data stores (DD-2.7) lay the groundwork, but horizontal scaling strategies, load-balancing configuration, and the specific scaling policy for Price Query Service under 1,000,000 queries/day are not yet defined. | QA-4 | Iteration 3 |
| R-5 | **Security (QA-5):** JWT token validation at the API Gateway is stated (DD-2.5) but the enforcement mechanism for per-hotel authorization at the service level (how services verify that the requesting user is authorized for the specific hotelId in the request) is not elaborated. | QA-5 | Iteration 3 or 4 |
| R-6 | **Monitorability (QA-8):** No instrumentation hooks, metrics endpoints, or observability infrastructure are defined. Price-publication performance and reliability metrics (100% collectible on demand) are not yet addressed. | QA-8 | Iteration 4 |
| R-7 | **Testability (QA-9):** No test-double strategies, contract-testing interfaces, or environment-isolation mechanisms are defined. Integration testing independently of external systems(QA-9) is not yet addressed. | QA-9 | Iteration 4 |
| R-8 | **Deployability (QA-7):** No environment-configuration strategy (e.g., externalised config, environment variables) is defined to satisfy the no-code-modification migration requirement across non-production environments. | QA-7 | Iteration 4 |
| R-9 | **Continuous deployment infrastructure (CRN-5):** No CI/CD pipeline, container strategy, or deployment topology is defined. This is correctly deferred but must be addressed before the 6-month delivery deadline (CON-4). | CRN-5, CON-4 | Iteration 4 |
| R-10 | The latency budget in DD-2.13 is a design-time allocation. Actual validation requires performance testing with realistic Kafka broker configurations, consumer group settings, and cache write latencies. The budget should be treated as a falsifiable hypothesis to be verified during integration testing. | QA-1 | Performance testing phase |

### ADD Step 7 — Mid-iteration self-reflection (post-draft)

_The reflection below was produced by the agent on its first draft, before applying revisions. The Step 7 verdict on the revised design appears within the revised output above._

---

#### Driver-by-Driver Analysis

| Driver | One-line Restatement | Verdict | Justification |
|--------|----------------------|---------|---------------|
| **HPS-1** | Login via credential validation through the Cloud Identity Service | **SATISFIED** | Auth Service is instantiated (Step 5.1) with explicit responsibility for the login flow, JWT validation, and per-hotel authorization enforcement. The interface `API Gateway → Auth Service` (`POST /auth/login`, `GET /auth/validate`) and `Auth Service ↔ Cloud Identity Service` are both defined. DD-2.6 records the delegation decision. |
| **HPS-2** | Modify prices: recompute rates, simulate, publish to channel management | **PARTIALLY SATISFIED** | Price Management Service is instantiated with responsibilities for rate recomputation, simulation, persistence, and event publication. The happy-path sequence diagram (View 2) covers the normal flow. However, the **price simulation sub-flow** (user simulates before applying) is mentioned in the responsibility table but no sequence diagram or interface detail is provided for it — only a `POST /prices/{hotelId}/simulate` endpoint is listed without elaboration of what it returns or how it differs from a committed change. |
| **HPS-3** | Query prices via UI or query API | **SATISFIED** | Price Query Service is instantiated with a read-optimized cache. View 3 shows the full query sequence. The external-system query path is shown (`ExtSys → GW : REST`). The `GET /prices/{hotelId}?date=…` interface is defined. DD-2.2 justifies the CQRS split. |
| **HPS-4** | Manage hotels: hotel info, tax rates, room types | **PARTIALLY SATISFIED** | Hotel Management Service is instantiated with CRUD responsibility and a `hotel.updated` Kafka topic. The API Gateway route group `GET/POST/PUT/DELETE /hotels/{hotelId}` is defined. However, **sub-resources for tax rates and room types** (which are explicitly called out in the use case) are not reflected in the interface definitions — the single `/hotels/{hotelId}` route does not distinguish endpoints for tax rates or room types. No sequence diagram covers this use case. |
| **HPS-5** | Manage rates: rate definitions and business rules | **PARTIALLY SATISFIED** | Rate Management Service is instantiated with CRUD responsibility and publishes `rate.updated` events consumed by Price Management Service (DD-2.8). The interface `GET/POST/PUT/DELETE /rates/{rateId}` is defined. However, the **business-rule definition mechanism** (how rules are expressed, stored, and applied) is not elaborated. No sequence diagram covers this use case. The connection between a rate change and a triggered price recomputation is described at the event level but not traced through to an end-to-end flow. |
| **HPS-6** | Manage users: modify user permissions | **SATISFIED** | User Management Service is instantiated with explicit responsibility for permission management via the Cloud Identity Service API. The interface `GET/POST/PUT /users/{userId}/permissions` is defined, and `User Management Service → Cloud Identity Service` is listed. DD-2.6 records the delegation rationale. |
| **QA-1** | Price publication available for query within 100 ms after base price change | **PARTIALLY SATISFIED** | The architectural mechanism (Kafka event bus, parallel consumers, read-optimized Price Cache) is correctly chosen and justified (DD-2.3, DD-2.2). View 2 illustrates the parallel consumption pattern. However, **no latency budget is allocated** across the steps (PMS recomputation → Kafka publish → consumer processing → cache write), so it is not demonstrated that the 100 ms budget is actually achievable with this design. The claim rests on the assertion that parallel async consumption is fast enough, without quantitative backing or identification of the dominant latency contributors. |
| **CON-5** | Initial integration via REST; later may need other protocols | **SATISFIED** | All external-facing and internal service interfaces are defined as REST (DD-2.5). The Channel Management Adapter isolates the external REST call (DD-2.4). The API Gateway is positioned as the single protocol-translation point for future protocol additions (DD-2.5, QA-6 rationale). The design does not hard-wire REST into core services, making future extension feasible. |
| **CRN-2** | Leverage Java, Angular, and Kafka | **SATISFIED** | DD-2.9 explicitly assigns Java to backend services and Angular to the frontend. Kafka is chosen as the publication bus (DD-2.3) and is used for three topics (`price.updated`, `hotel.updated`, `rate.updated`). All three technologies named in CRN-2 are actively used in the design. |

---

#### Residual Issues

| # | Issue | Relevant Driver(s) | Suggested Iteration |
|---|-------|--------------------|---------------------|
| R-1 | The **price simulation flow** (HPS-2) is not elaborated. The `simulate` endpoint is listed but its contract (what it computes, what it returns, whether it persists anything) is undefined. | HPS-2 | Revise Iteration 2 draft or address in Iteration 3 |
| R-2 | **Sub-resource endpoints for hotel tax rates and room types** (HPS-4) are absent from the interface table. The single `/hotels/{hotelId}` route is insufficient to cover the full use case. | HPS-4 | Revise Iteration 2 draft |
| R-3 | The **business-rule definition mechanism** for rates (HPS-5) is not elaborated — how rules are expressed, stored, and evaluated is unspecified. | HPS-5 | Iteration 3 or a dedicated design spike |
| R-4 | **No latency budget breakdown** is provided for QA-1. The 100 ms claim is asserted but not substantiated by allocating time across: rate recomputation, Kafka round-trip, consumer processing, and cache write. | QA-1 | Revise Iteration 2 draft |
| R-5 | **Reliability (QA-2)** is mentioned in DD-2.3 as a benefit of Kafka's durable log but is not a driver in scope for this iteration. It will need a dedicated treatment (consumer offset management, at-least-once delivery guarantees, idempotency) in Iteration 3. | QA-2 | Iteration 3 |
| R-6 | **Availability (QA-3)** and **Scalability (QA-4)** are not addressed in this iteration (correctly deferred), but the CQRS split (DD-2.2) and per-service data stores (DD-2.7) lay groundwork for them. They must be explicitly addressed in Iteration 3. | QA-3, QA-4 | Iteration 3 |
| R-7 | **Security enforcement detail** (QA-5) — specifically how the API Gateway validates JWT tokens and how per-hotel authorization is enforced at the service level — is not elaborated. Auth Service responsibilities are stated but the enforcement mechanism is not shown. | QA-5 | Iteration 3 or 4 |
| R-8 | **Monitorability (QA-8) and Testability (QA-9)** are not addressed. No instrumentation hooks, health-check endpoints, or test-double strategies are defined. | QA-8, QA-9 | Iteration 4 |
| R-9 | The `hotel.updated` Kafka topic is produced by Hotel Management Service but **no consumer is defined** for it in the current design. If Price Management Service needs to react to hotel configuration changes (e.g., new room types affecting price computation), this consumer is missing. | HPS-4, HPS-2 | Revise Iteration 2 draft |

---

#### Concrete Revisions to the Draft

| Revision | Target Section | Action |
|----------|---------------|--------|
| **Rev-1** | Step 5.2 Interface Definitions | Add sub-resource REST endpoints for HPS-4: `GET/POST/PUT/DELETE /hotels/{hotelId}/tax-rates` and `GET/POST/PUT/DELETE /hotels/{hotelId}/room-types`. |
| **Rev-2** | Step 5.1 + Step 5.2 | Elaborate the `POST /prices/{hotelId}/simulate` interface: specify that it accepts the same payload as the commit endpoint, returns a preview of recomputed rate prices, and does **not** persist or publish any event. |
| **Rev-3** | Step 6 — View 2 or new View 4 | Add a latency budget annotation to the sequence diagram (or a separate note) allocating the 100 ms across: (a) recomputation in PMS ≤ 20 ms, (b) Kafka publish + broker latency ≤ 10 ms, (c) consumer processing + cache write ≤ 20 ms, leaving headroom. This makes the QA-1 claim defensible. |
| **Rev-4** | Step 5.1 Responsibilities | Add a consumer entry for `hotel.updated` in Price Management Service, so that room-type or tax-rate changes that affect price computation are handled. Update View 1 accordingly. |
| **Rev-5** | Step 6 Design Decisions | Add a decision (DD-2.10) noting that the `hotel.updated` topic is consumed by Price Management Service to keep its hotel-configuration context current, closing the gap identified in R-9. |

---

## Iteration 3 — Addressing Reliability and Availability Quality Attributes

_revise turn 9 @ 2026-06-09T04:37:19.891915Z_  
_reflect turn 8 @ 2026-06-09T04:34:30.574282Z_

### ADD Steps 2..6 (revised design)

### ADD Step 2 — Iteration Goal & Selected Drivers

**Iteration Goal:** Harden the price-publication and price-query paths so that price changes are reliably delivered to all consumers (channel management system and query API), the query service meets a 99.9% uptime SLA, the system can scale from 100 k to 1 M queries/day with ≤ 20% latency degradation, and runtime metrics for price publication are fully collectable on demand.

**Drivers in scope:**

| Driver | Statement (from prior knowledge) |
|--------|----------------------------------|
| QA-2 | 100% of price changes must be successfully published and received by the channel management system. |
| QA-3 | Price-query uptime ≥ 99.9% outside maintenance windows. |
| QA-4 | Support 100 k queries/day initially; scale to 1 M queries/day with ≤ 20% average latency degradation. |
| QA-8 | 100% of price-publication performance and reliability metrics must be collectable on demand at runtime. |

---

### ADD Step 3 — Element(s) to Refine

From Iterations 1 and 2, the following elements lie on the price-publication and price-query paths and are selected for refinement:

1. **Pricing Service** — computes and publishes prices; the origin of the publication path (HPS-2).
2. **Kafka Message Broker** — the asynchronous backbone that carries price-change events from the Pricing Service to downstream consumers.
3. **Channel Management Adapter** — consumes price events from Kafka and forwards them to the external channel management system.
4. **Query API** — serves price queries to users and external systems (HPS-3); the target of the query path.
5. **Price Read Store** — the data store that backs the Query API.

These five elements collectively own the two critical paths:

* **Publication path:** Pricing Service → Kafka → Channel Management Adapter → Channel Management System
* **Query path:** External caller → Query API → Price Read Store

---

### ADD Step 4 — Candidate Design Concepts and Chosen Ones with Rationale

#### 4.1 Reliable Publication Path (QA-2)

##### Candidates

| Concept | Description | Trade-offs |
|---------|-------------|------------|
| **A — At-least-once delivery with idempotent consumer** | Kafka producer configured with `acks=all` and retries; consumer applies idempotency checks before forwarding to channel management system. | Guarantees no message loss; duplicate handling adds modest complexity. |
| **B — At-most-once delivery** | Fire-and-forget Kafka producer; no retry. | Simple, but violates QA-2 (messages can be lost). |
| **C — Exactly-once semantics (Kafka transactions)** | Kafka transactional producer + consumer; end-to-end exactly-once. | Strongest guarantee but higher latency and operational complexity; overkill if the channel management system is idempotent. |

**Chosen: Concept A — At-least-once delivery with idempotent consumer.**
*Rationale (QA-2, CRN-2):* Concept B is ruled out because it cannot satisfy QA-2. Concept C provides stronger guarantees than required and introduces significant operational overhead that conflicts with CRN-4 (avoid technical debt) and the 6-month delivery window (CON-4). Concept A achieves the QA-2 requirement with manageable complexity and aligns with the team's Kafka knowledge (CRN-2).

**Supporting decisions:**
- Kafka topic for price events configured with **replication factor ≥ 3** and **`min.insync.replicas = 2`** to survive broker failures.
- Pricing Service uses a **transactional outbox pattern**: a price-change record is written atomically to the Pricing DB and to an outbox table in the same transaction; a dedicated **Outbox Relay** reads the outbox and publishes to Kafka, guaranteeing no event is silently dropped even if the service crashes after DB commit.
- The Outbox Relay is deployed with **redundant instances and leader election** (or DB-level row locking) so that it is not itself a single point of failure on the publication path.
- Channel Management Adapter tracks the last processed Kafka offset and applies an idempotency key (hotel ID + date + version) before calling the channel management REST API.
- A **dead-letter topic** holds events that exhaust all retries; an alert fires immediately when any message lands there, and a documented reprocessing procedure ensures no event is permanently lost.

#### 4.2 High Availability of the Query Path (QA-3)

##### Candidates

| Concept | Description | Trade-offs |
|---------|-------------|------------|
| **A — Multiple stateless Query API replicas behind a load balancer** | Deploy ≥ 2 Query API instances; cloud load balancer routes traffic and performs health checks. | Simple, cloud-native (CON-6); eliminates single point of failure on the API tier. |
| **B — Active-passive failover** | One primary Query API; a standby promoted on failure. | Slower recovery; does not support horizontal scaling needed for QA-4. |
| **C — Single instance with high-spec VM** | Scale up rather than out. | Single point of failure; cannot meet 99.9% SLA (QA-3). |

**Chosen: Concept A — Multiple stateless Query API replicas behind a cloud load balancer.**
*Rationale (QA-3, QA-4, CON-6):* Concept C is ruled out (single point of failure). Concept B cannot satisfy QA-4 (no horizontal scale). Concept A is cloud-native (CON-6), eliminates the API-tier SPOF, and naturally supports the horizontal scaling required by QA-4.

**Supporting decisions:**
- Query API is **stateless**; all state lives in the Price Read Store and Redis Cache.
- Cloud-managed **auto-scaling group** adjusts replica count based on request rate, directly addressing QA-4.
- **Health-check endpoint** on each replica; load balancer removes unhealthy instances within seconds.
- **Price Read Store** is deployed as a **managed, multi-AZ database** with automatic failover, eliminating it as a SPOF on the query path. Cloud-provider-managed failover typically completes in < 60 s, compatible with the 99.9% SLA (~43 minutes allowable downtime/month).
- **Redis Cache** is deployed in **cluster/replica mode** with automatic failover. The Query API treats Redis as a best-effort accelerator: on Redis connection failure it falls back to reading directly from the Price Read Store, preventing a Redis outage from causing a full query-path outage.

#### 4.3 Scalable Query Path (QA-4)

##### Candidates

| Concept | Description | Trade-offs |
|---------|-------------|------------|
| **A — Read-through cache (Redis) in front of Price Read Store** | Query API checks Redis first; on miss, reads from the store and populates cache. | Dramatically reduces DB load; cache invalidation must be managed carefully. |
| **B — Read replicas of the Price Read Store** | Add read replicas; Query API load-balances reads across them. | Increases read throughput but does not reduce per-query latency as aggressively as a cache. |
| **C — Cache + read replicas** | Combine A and B. | Maximum scalability; higher operational complexity. |

**Chosen: Concept A — Redis read-through cache, with read replicas as a future option.**
*Rationale (QA-4, CON-6, CRN-4):* A cache is the most effective lever for reducing latency at high query volumes. Concept C is deferred to avoid premature complexity (CRN-4). Redis is a managed cloud service (CON-6). Cache entries are invalidated by the Price Read Store Updater immediately upon processing a price-change event.

**Back-of-envelope capacity check:** 1 M queries/day ≈ 11.6 queries/second average; assuming a 10× peak factor gives ~116 queries/second peak. With a high cache-hit ratio (prices change infrequently relative to query volume), the Price Read Store sees only cache-miss traffic — well within the capacity of a single managed DB instance, with headroom for the auto-scaling group to absorb burst load on the API tier. This validates that the chosen design is sufficient for QA-4 without requiring read replicas in the initial version.

**Trade-off:** Cache invalidation introduces a brief window of stale data between price publication and cache eviction. This is acceptable because the cache TTL is set short (≤ 5 s) and invalidation events are pushed immediately on price update. The staleness window is bounded and operationally acceptable.

#### 4.4 Monitorability of Price Publication (QA-8)

##### Candidates

| Concept | Description | Trade-offs |
|---------|-------------|------------|
| **A — Structured metrics emitted to a cloud-native monitoring service** | Each component on the publication path emits counters/gauges (events produced, events consumed, delivery latency, failures) to a managed metrics service. | Aligns with CON-6; low operational overhead; supports on-demand collection. |
| **B — Custom log aggregation pipeline** | Parse logs to derive metrics. | Fragile; high latency for metric availability; does not satisfy "on demand" in QA-8. |
| **C — Distributed tracing only** | Use trace spans to infer metrics. | Useful complement but not a replacement for counters/gauges. |

**Chosen: Concept A — Structured metrics + distributed tracing as a complement.**
*Rationale (QA-8, CON-6, CRN-5):* Concept B is fragile and slow. Concept C alone is insufficient. Concept A provides the on-demand metric collection required by QA-8 and integrates naturally with the cloud-native deployment (CON-6). Distributed tracing (Concept C) is added as a complement to correlate individual price-change events end-to-end. An alert on the dead-letter topic (DD-3.8) feeds into the same monitoring service, making publication failures immediately visible (QA-8).

---

### ADD Step 5 — Instantiated Elements, Responsibilities, and Interfaces

#### New / Refined Elements

| Element | Responsibility | Interface |
|---------|---------------|-----------|
| **Pricing Service** (refined) | Writes price-change records atomically to both the price table and the outbox table in the Pricing DB within a single DB transaction. Guarantees that no price change can be committed without a corresponding outbox record. | Inbound: REST/internal call from UI Backend. Outbound: JDBC transaction to Pricing DB (price table + outbox table). |
| **Outbox Relay** (new) | Polls the outbox table in the Pricing DB; publishes price-change events to the Kafka `price-events` topic with `acks=all`; marks records as published. Deployed as **≥ 2 instances** with DB-level row locking (or leader election) to prevent duplicate publishing while ensuring no single instance failure halts publication. | Reads: JDBC/SQL poll of Pricing DB outbox table (row-level lock on claimed rows). Writes: Kafka Producer API (`price-events` topic, `acks=all`, retries enabled). Outbound: metrics emission to Monitoring & Observability Service. |
| **Kafka `price-events` topic** (refined) | Durable, replicated log of all price-change events. Replication factor = 3, `min.insync.replicas = 2`. Retains events long enough for consumers to recover from transient failures. | Kafka Producer API (from Outbox Relay). Kafka Consumer API (to Price Read Store Updater and Channel Management Adapter). |
| **Price Read Store Updater** (new) | Kafka consumer that reads `price-events`, applies an idempotency check (`hotelId + date + version`), writes the latest computed prices into the Price Read Store, and invalidates the corresponding Redis cache entries (`DEL`/`SET`). | Kafka Consumer API (at-least-once). Writes: Price Read Store (DB write API). Writes: Redis `DEL`/`SET` commands via Redis client. Outbound: metrics emission to Monitoring & Observability Service. |
| **Redis Cache** (new, refined) | In-memory cache of price query results keyed by `(hotelId, date, rateId)`. Deployed in **cluster/replica mode** with automatic failover (managed cloud service, CON-6). Reduces load on Price Read Store; supports QA-4 scale target. | Read: `GET (hotelId:date:rateId)` — called by Query API. Write/Invalidate: `SET` / `DEL` — called by Price Read Store Updater. |
| **Query API** (refined) | Stateless REST service; checks Redis first, falls back to Price Read Store on cache miss; implements **cache-bypass fallback** — if Redis is unreachable, reads directly from the Price Read Store and logs a degraded-mode metric. Horizontally scalable behind load balancer. | Inbound: REST `GET /prices/{hotelId}/{date}` (and variants). Outbound: Redis `GET`; Price Read Store read query. Outbound: metrics emission to Monitoring & Observability Service. |
| **Load Balancer** (new) | Cloud-managed; distributes HTTPS requests across Query API replicas; performs health checks; removes unhealthy instances automatically. | HTTP/HTTPS to Query API replicas. DNS / virtual IP to external callers. |
| **Auto-Scaling Group** (new) | Monitors Query API CPU/request-rate metrics; adds or removes Query API replicas within configured min/max bounds in response to load changes. | Cloud provider auto-scaling API; integrates with Load Balancer target group. |
| **Price Read Store** (refined) | Persistent store of current computed prices for all hotels, dates, and rates. Deployed as a **managed, multi-AZ database** with synchronous standby in a second availability zone and automatic failover (cloud provider managed, CON-6). Failover time typically < 60 s. | Read: DB read query from Query API (on cache miss or Redis unavailability). Write: DB write API from Price Read Store Updater. |
| **Channel Management Adapter** (refined) | Kafka consumer; applies idempotency check (`hotelId + date + version`); calls channel management system REST API; retries on transient failure with exponential back-off; after exhausting retries, routes the event to the **dead-letter topic**; emits delivery metrics and traces. | Kafka Consumer API (at-least-once). Outbound: REST POST to Channel Management System. Outbound: Kafka Producer API to `price-events-dlq` (dead-letter topic). Outbound: metrics + traces to Monitoring & Observability Service. |
| **Dead-Letter Topic (`price-events-dlq`)** (new) | Kafka topic that holds price-change events that the Channel Management Adapter could not deliver after exhausting all retries. Triggers an alert in the Monitoring & Observability Service; supports manual reprocessing. | Kafka Producer API (from Channel Management Adapter). Kafka Consumer API (manual reprocessing tooling). Alert integration with Monitoring & Observability Service. |
| **Monitoring & Observability Service** (new) | Collects structured metrics (event-produced counter, event-consumed counter, delivery latency histogram, failure counter) and OpenTelemetry distributed traces from all publication-path components. Exposes dashboards and on-demand query API for operators. Fires alerts on dead-letter topic activity and on metric threshold breaches. | Inbound: metrics push (SDK) from Outbox Relay, Price Read Store Updater, Channel Management Adapter, Query API. Inbound: trace spans via OpenTelemetry from all publication-path components. Outbound: alert notifications (e.g., email, webhook) to operators. |

#### Interface Summary Table

| From | To | Protocol / Mechanism |
|------|----|----------------------|
| Pricing Service | Pricing DB (price + outbox tables) | JDBC transaction (atomic write) |
| Outbox Relay | Pricing DB outbox table | JDBC poll with row-level lock |
| Outbox Relay | Kafka `price-events` | Kafka Producer (`acks=all`, retries) |
| Kafka `price-events` | Price Read Store Updater | Kafka Consumer (at-least-once) |
| Kafka `price-events` | Channel Management Adapter | Kafka Consumer (at-least-once) |
| Price Read Store Updater | Price Read Store | DB write API |
| Price Read Store Updater | Redis Cache | Redis `SET` / `DEL` |
| Channel Management Adapter | Channel Management System | REST POST |
| Channel Management Adapter | Dead-Letter Topic (`price-events-dlq`) | KafkaProducer |
| Query API | Redis Cache | Redis `GET` |
| Query API | Price Read Store | DB read query (cache miss / Redis unavailable) |
| Load Balancer | Query API replicas | HTTP/HTTPS (health-checked) |
| All publication-path components | Monitoring & Observability Service | Metrics SDK push + OpenTelemetry traces |
| Monitoring & Observability Service | Operators | Alert notifications (email / webhook) |

---

### ADD Step 6 — Views and Design Decisions

#### View 1 — Price-Publication Path (Component & Connector)

```plantuml
@startuml
skinparam componentStyle rectangle
skinparam defaultFontSize 12

actor "Business User" as BU

component "UI Backend" as UIB
component "Pricing Service" as PS
database "Pricing DB\n(price + outbox tables)" as PDB

rectangle "Outbox Relay\n(≥2 instances, row-lock)" as OR

queue "Kafka price-events\n(RF=3, ISR=2)" as KT
queue "Kafka price-events-dlq\n(dead-letter)" as DLQ

component "Price Read Store\nUpdater" as PRSU
database "Price Read Store\n(multi-AZ managed)" as PRS
database "Redis Cache\n(cluster/replica mode)" as RC

component "Channel Management\nAdapter" as CMA
component "Monitoring &\nObservability Service" as MON

rectangle "External" {
  component "Channel Management\nSystem" as CMS
}

BU --> UIB : HTTPS
UIB --> PS : internal call
PS --> PDB : JDBC transaction\n(atomic: price + outbox)

OR --> PDB : JDBC poll\n(row-level lock)
OR --> KT : Kafka Producer\n(acks=all, retries)
OR --> MON : metrics + traces

KT --> PRSU : Kafka Consumer\n(at-least-once)
KT --> CMA : Kafka Consumer\n(at-least-once)

PRSU --> PRS : DB write
PRSU --> RC : SET / DEL
PRSU --> MON : metrics + traces

CMA --> CMS : REST POST\n(exponential back-off)
CMA --> DLQ : Kafka Producer\n(exhausted retries)
CMA --> MON : metrics + traces

DLQ --> MON : alert trigger

@enduml
```

---

#### View 2 — Price-Query Path with Scalability & Availability Structures

```plantuml
@startuml
skinparam componentStyle rectangle
skinparam defaultFontSize 12

actor "External Caller\n(User / API Client)" as EC

component "Load Balancer\n(cloud-managed)" as LB
component "Auto-Scaling Group" as ASG

rectangle "Query API Replicas (stateless)" {
  component "Query API\nReplica 1" as QA1
  component "Query API\nReplica 2" as QA2
  component "Query API\nReplica N" as QAN
}

database "Redis Cache\n(cluster/replica mode)" as RC
database "Price Read Store\n(multi-AZ managed)" as PRS
component "Monitoring &\nObservability Service" as MON

EC --> LB : HTTPS GET /prices/...
LB --> QA1 : HTTP (health-checked)
LB --> QA2 : HTTP (health-checked)
LB --> QAN : HTTP (health-checked)

ASG ..> QA1 : manages
ASG ..> QA2 : manages
ASG ..> QAN : manages

QA1 --> RC : Redis GET\n(cache hit path)
QA1 --> PRS : DB read\n(cache miss / Redis unavailable)
QA2 --> RC : Redis GET
QA2 --> PRS : DB read
QAN --> RC : Redis GET
QAN --> PRS : DB read

QA1 --> MON : metrics + traces
QA2 --> MON : metrics + traces
QAN --> MON : metrics + traces

@enduml
```

---

#### View 3 — Outbox Pattern and Reliable Publication (Sequence)

```plantuml
@startuml
skinparam defaultFontSize 12

participant "Pricing Service" as PS
participant "Pricing DB\n(price + outbox)" as PDB
participant "Outbox Relay\n(instance A)" as OR
participant "Kafka\nprice-events" as KT
participant "Price Read Store\nUpdater" as PRSU
participant "Channel Management\nAdapter" as CMA
participant "Channel Management\nSystem" as CMS
participant "Monitoring &\nObservability\nService" as MON

PS -> PDB : BEGIN TRANSACTION\nUPDATE prices\nINSERT INTO outbox(event, published=false)\nCOMMIT

OR -> PDB : POLL outbox\nWHERE published=false\n(row-level lock)
PDB --> OR : [price-change records]
OR -> KT : PRODUCE(acks=all, retries)
KT --> OR : ACK
OR -> PDB : UPDATE outbox\nSET published=true
OR -> MON : emit produced_count++

KT -> PRSU : CONSUME (at-least-once)
PRSU -> PRSU : idempotency check\n(hotelId+date+version)
PRSU -> PDB : write Price Read Store
PRSU -> PDB : DEL/SET Redis Cache
PRSU -> MON : emit consumed_count++\nlatency histogram

KT -> CMA : CONSUME (at-least-once)
CMA -> CMA : idempotency check\n(hotelId+date+version)
CMA -> CMS : REST POST\n(exponential back-off)
CMS --> CMA : 200 OK
CMA -> MON : emit delivery_success++\nlatency histogram

@enduml
```

---

#### View 4 — Availability Topology (Deployment)

```plantuml
@startuml
skinparam defaultFontSize 12

node "Availability Zone A" as AZA {
  component "Query API\nReplica 1" as QA1
  component "Outbox Relay\nInstance A" as ORA
  component "Price Read Store\n(primary)" as PRSP
  component "Redis\n(primary)" as RP
}

node "Availability Zone B" as AZB {
  component "Query API\nReplica 2" as QA2
  component "Outbox Relay\nInstance B" as ORB
  component "Price Read Store\n(standby, sync replication)" as PRSS
  component "Redis\n(replica)" as RR
}

component "Load Balancer\n(cloud-managed, multi-AZ)" as LB
component "Auto-Scaling Group" as ASG
queue "Kafka Cluster\n(RF=3, ISR=2)" as KF
component "Monitoring &\nObservability Service" as MON

LB --> QA1
LB --> QA2
ASG ..> QA1 : manages
ASG ..> QA2 : manages

QA1 --> RP : Redis GET
QA2 --> RR : Redis GET
QA1 --> PRSP : DB read (fallback)
QA2 --> PRSP : DB read (fallback)

PRSP --> PRSS : sync replication
RP --> RR : replication

ORA --> KF : produce (row-lock active)
ORB --> KF : produce (standby, lock contention)

KF --> QA1 : consumed by\nPRS Updater
KF --> QA2 : consumed by\nCMA

QA1 --> MON
QA2 --> MON
ORA --> MON
ORB --> MON

@enduml
```

---

#### Design Decisions

| ID | Decision | Rationale | Drivers / Constraints |
|----|----------|-----------|-----------------------|
| DD-3.1 | Adopt the **transactional outbox pattern** in the Pricing Service. Price changes are written atomically to the price table and an outbox table in the same DB transaction; the Outbox Relay publishes to Kafka separately. | Eliminates the dual-write race condition where a service crash after DB commit but before Kafka produce would silently drop an event. Guarantees at-least-once delivery from the Pricing Service to Kafka. | QA-2, CRN-4 |
| DD-3.2 | Configure the Kafka `price-events` topic with **replication factor = 3** and **`min.insync.replicas = 2`**. | Ensures the topic survives the loss of one broker without data loss, supporting both QA-2 (no lost publications) and QA-3 (availability of the publication path). | QA-2, QA-3 |
| DD-3.3 | Use **at-least-once Kafka delivery** with **idempotency keys** (`hotelId + date + version`) in both the Price Read Store Updater and the Channel Management Adapter. | Provides the reliability guarantee of QA-2 without the operational overhead of Kafka exactly-once transactions, keeping complexity manageable (CRN-4, CON-4). | QA-2, CRN-4, CON-4 |
| DD-3.4 | Deploy the **Query API as stateless replicas** behind a **cloud-managed load balancer** with health checks, governed by an **auto-scaling group**. | Removes the single point of failure on the query tier (QA-3), and allows horizontal scale-out to absorb the 10× query volume increase with ≤ 20% latency degradation (QA-4). Aligns with cloud-native preference (CON-6). | QA-3, QA-4, CON-6 |
| DD-3.5 | Introduce a **managed Redis cache** in front of the Price Read Store on the query path. Cache entries are invalidated by the Price Read Store Updater immediately upon processing a price-change event. | Absorbs the majority of read load, enabling the system to scale to 1 M queries/day without proportional growth in DB load (QA-4). Managed Redis aligns with CON-6. | QA-4, CON-6 |
| DD-3.6 | Accept a **brief cache-staleness window** (bounded by the event-processing latency of the Price Read Store Updater, typically sub-second) as a trade-off for cache scalability. Cache TTL is set to ≤ 5 s as a safety net. | The alternative — synchronous cache invalidation inside the Pricing Service — would couple the write path to the query path and risk violating QA-1 (100 ms publication). The staleness window is operationally acceptable. | QA-4, QA-1 (trade-off) |
| DD-3.7 | Emit **structured metrics** (event-produced counter, event-consumed counter, delivery latency histogram, failure counter) and **OpenTelemetry distributed traces** from every component on the publication path to a cloud-native **Monitoring & Observability Service**. | Satisfies the requirement that 100% of price-publication performance and reliability metrics are collectable on demand (QA-8). Cloud-native monitoring aligns with CON-6. Distributed traces allow end-to-end correlation of individual price-change events. | QA-8, CON-6 |
| DD-3.8 | The **Channel Management Adapter** retries failed REST calls with **exponential back-off** and routes events that exhaust retries to a **dead-letter topic (`price-events-dlq`)**. An alert fires immediately when any message lands in the dead-letter topic; a documented reprocessing procedure ensures no event is permanently lost. | Prevents transient failures in the external system from causing permanent message loss (QA-2). The dead-letter topic and alert provide an observable failure signal (QA-8). | QA-2, QA-8 |
| DD-3.9 | Deploy the **Price Read Store as a managed, multi-AZ database** with a synchronous standby in a second availability zone and automatic failover managed by the cloud provider. Failover time is typically < 60 s. | Eliminates the Price Read Store as a SPOF on the query path. The < 60 s failover time is compatible with the 99.9% SLA (~43 minutes allowable downtime/month). Aligns with CON-6. | QA-3, CON-6 |
| DD-3.10 | Deploy **Redis in cluster/replica mode** with automatic failover. The Query API treats Redis as a **best-effort accelerator**: on Redis connection failure, it falls back to reading directly from the Price Read Store and logs a degraded-mode metric. | Prevents a Redis outage from causing a full query-path outage (QA-3). Bounds the latency impact during Redis unavailability (QA-4). Managed Redis cluster aligns with CON-6. | QA-3, QA-4, CON-6 |
| DD-3.11 | Deploy the **Outbox Relay with ≥ 2 instances** using DB-level row locking on outbox records to prevent duplicate publishing while ensuring that a single instance failure does not halt publication. | Eliminates the Outbox Relay as a SPOF on the publication path, reinforcing QA-2 and QA-3. Row-level locking is simpler than a separate leader-election service, avoiding unnecessary complexity (CRN-4). | QA-2, QA-3, CRN-4 |

---

### ADD Step 7 — Analysis of Current Design

#### Driver-by-Driver Verdict

##### QA-2 — 100% of price changes successfully published and received by the channel management system.

**Verdict: SATISFIED**

The design addresses QA-2 through four mutually reinforcing layers:

1. **DD-3.1 (Outbox Pattern):** A crash after DB commit cannot silently drop an event; the Outbox Relay will re-read and re-publish unpublished outbox records on recovery.
2. **DD-3.2 (Kafka RF=3, ISR=2):** Events committed to Kafka are durable across single-broker failures.
3. **DD-3.3 (At-least-once + idempotency keys):** Duplicate events caused by retries are safely absorbed by both the Price Read Store Updater and the Channel Management Adapter without forwarding duplicates downstream.
4. **DD-3.8 (Retry + dead-letter topic + alert):** Transient failures in the external channel management system trigger retries; exhausted events are parked in the dead-letter topic with an immediate alert and a documented reprocessing procedure, ensuring no event is permanently lost.
5. **DD-3.11 (Redundant Outbox Relay):** The Outbox Relay is no longer a SPOF; row-level locking prevents duplicate publishing while ensuring continuous operation across instance failures.

No identified gap remains on the publication path that would allow silent message loss.

---

##### QA-3 — Price-query uptime ≥ 99.9% outside maintenance windows.

**Verdict: SATISFIED**

All three tiers of the query path are now hardened against single points of failure:

- **API tier (DD-3.4):** ≥ 2 stateless Query API replicas behind a health-checking load balancer; unhealthy instances are removed automatically within seconds.
- **Cache tier (DD-3.10):** Redis deployed in cluster/replica mode with automatic failover; Query API falls back to the Price Read Store if Redis is unavailable, so a Redis failure degrades performance but does not cause an outage.
- **Data tier (DD-3.9):** Price Read Store deployed as a managed, multi-AZ database with synchronous standby and automatic failover in < 60 s, compatible with the 99.9% SLA.
- **Publication path (DD-3.2, DD-3.11):** Kafka topic replication and redundant Outbox Relay instances ensure the publication path does not introduce availability gaps that would leave the Price Read Store stale indefinitely.

The 99.9% SLA (~43 minutes allowable downtime/month) is achievable given that no single component failure causes a full outage, and the longest recovery path (Price Read Store failover, < 60 s) is well within the monthly budget.

---

##### QA-4 — Scale from 100 k to 1 M queries/day with ≤ 20% average latency degradation.

**Verdict: SATISFIED**

- **DD-3.5 (Redis cache):** The cache absorbs the dominant share of read load. At 1 M queries/day witha high cache-hit ratio, the Price Read Store sees only cache-miss traffic — well within the capacity of a single managed multi-AZ DB instance.
- **DD-3.4 (Auto-scaling group):** The Query API tier scales horizontally in response to request rate, so the API layer does not become a bottleneck as query volume grows 10×.
- **Capacity validation (Step 4.3):** 1 M queries/day ≈ 11.6 queries/second average; a conservative 10× peak factor gives ~116 queries/second peak. This is well within the combined capacity of a Redis cluster (capable of hundreds of thousands of operations/second) and a horizontally scaled API tier.
- **DD-3.10 (Redis fallback):** Even during a Redis outage, the Query API continues to serve requests from the Price Read Store. Latency will increase during this degraded window, but the auto-scaling group will add API replicas to absorb the increased per-replica load, bounding the degradation.
- **DD-3.6 (Accepted staleness trade-off):** The short TTL (≤ 5 s) and event-driven invalidation keep the cache effective without coupling the write path, preserving the latency characteristics of the query path under load.

The ≤ 20% average latency degradation constraint is satisfied under normal operation (cache-hit path) and remains bounded under degraded operation (Redis unavailable, fallback to DB) due to auto-scaling.

---

##### QA-8 — 100% of price-publication performance and reliability metrics collectable on demand at runtime.

**Verdict: SATISFIED**

- **DD-3.7:** Every component on the publication path — Outbox Relay, Price Read Store Updater, Channel Management Adapter, and Query API — emits structured metrics (event-produced counter, event-consumed counter, delivery latency histogram, failure counter) and OpenTelemetry distributed traces to the Monitoring & Observability Service. No publication-path component is left without a metrics interface.
- **DD-3.8:** The dead-letter topic (`price-events-dlq`) is wired to the Monitoring & Observability Service as an alert trigger, making publication failures immediately visible and measurable.
- The Monitoring & Observability Service exposes an on-demand query API for operators, satisfying the "collectable on demand" requirement of QA-8.
- All metrics interfaces are defined explicitly in the Interface Summary Table in Step 5, leaving no ambiguity about which components are instrumented.

---

#### Residual Issues Carried Forward to Iteration 4

| # | Issue | Affected Driver(s) | Suggested Resolution in Iteration 4 |
|---|-------|--------------------|--------------------------------------|
| R-1 | **Monitoring access control not addressed.** The design does not specify which roles can access the Monitoring & Observability Service dashboards and on-demand query API, nor how access is secured. | QA-8, QA-5 | Address in Iteration 4 (Development and Operations): define operator role, integrate monitoring access with the cloud identity service (CON-2), and apply the same authorization model established for HPS-6. |
| R-2 | **Dead-letter topic reprocessing procedure not fully defined.** DD-3.8 mandates a documented reprocessing procedure but does not specify the tooling or the responsible role. Without this, events in the dead-letter topic may be reprocessed incorrectly or not at all. | QA-2, QA-8 | Address in Iteration 4: define a reprocessing runbook, identify the operator role responsible, and add a reprocessing consumer component (or manual tooling) that replays `price-events-dlq` events back onto the `price-events` topic after the root cause is resolved. |
| R-3 | **Continuous deployment pipeline not yet addressed.** CRN-5 (continuous deployment infrastructure) and QA-7 (no code modifications between environments) have not been addressed in any iteration so far. | CRN-5, QA-7 | Address in Iteration 4: define the CI/CD pipeline, environment promotion strategy, and configuration externalisation mechanism (e.g., environment variables or a config service) that satisfies QA-7. |
| R-4 | **Testability of publication path not addressed.** QA-9 requires 100% integration testing independently of external systems. The Channel Management Adapter depends on the external channel management system, and the Outbox Relay depends on a live Kafka cluster. | QA-9 | Address in Iteration 4: introduce test doubles (e.g., an embedded Kafka broker and a stub channel management REST endpoint) and define the integration test harness for the publication path. |

### ADD Step 7 — Mid-iteration self-reflection (post-draft)

_The reflection below was produced by the agent on its first draft, before applying revisions. The Step 7 verdict on the revised design appears within the revised output above._

---

#### Driver-by-Driver Verdict

##### QA-2 — 100% of price changes successfully published and received by the channel management system.

**Verdict: SATISFIED**

**Justification:**
The draft addresses QA-2 through a layered set of mutually reinforcing decisions:

- **DD-3.1 (Outbox Pattern):** Eliminates the dual-write race condition between the Pricing DB and Kafka. A crash after DB commit cannot silently drop an event because the Outbox Relay will re-read and re-publish unpublished outbox records on recovery. This closes the most dangerous gap in the publication path.
- **DD-3.2 (Kafka RF=3, ISR=2):** Ensures the `price-events` topic itself does not lose committed messages even if one broker fails. The event is durable once the producer receives an `acks=all` acknowledgement.
- **DD-3.3 (At-least-once + idempotency keys):** Guarantees that even if the Channel Management Adapter consumes a duplicate event (due to a retry), it will not forward a duplicate to the channel management system, preserving correctness.
- **DD-3.8 (Retry with exponential back-off + dead-letter topic):** Ensures transient failures in the external channel management system do not cause permanent message loss; events are retried and, if exhausted, parked in a dead-letter topic for manual reprocessing rather than silently discarded.

The combination of these four decisions covers the full publication path from Pricing Service to the channel management system with no identified gap that would allow silent message loss.

---

##### QA-3 — Price-query uptime ≥ 99.9% outside maintenance windows.

**Verdict: PARTIALLY SATISFIED**

**Justification:**
The draft addresses the **Query API tier** comprehensively:

- **DD-3.4** deploys multiple stateless Query API replicas behind a cloud-managed load balancer with health checks and an auto-scaling group, eliminating the single point of failure on the API tier.

However, the draft does **not** explicitly address availability of the **Price Read Store** or the **Redis Cache**, both of which are on the critical query path. If either of these is a single instance, the 99.9% SLA cannot be met regardless of how many Query API replicas exist. The draft states these are "managed" services (cloud-native, CON-6) but does not specify:

- Whether the Price Read Store is deployed with replication or multi-AZ configuration.
- Whether Redis is deployed as a cluster or with a replica/sentinel configuration.
- Whether there is a fallback path if Redis is unavailable (i.e., does the Query API gracefully degrade to reading directly from the Price Read Store?).

These gaps leave QA-3 only partially satisfied at the architectural level.

---

##### QA-4 — Scale from 100 k to 1 M queries/day with ≤ 20% average latency degradation.

**Verdict: SATISFIED**

**Justification:**

- **DD-3.5 (Redis cache):** The cache absorbs the dominant share of read load. At 1 M queries/day with a high cache-hit ratio, the Price Read Store sees only a fraction of the total request volume, preventing the DB from becoming the bottleneck.
- **DD-3.4 (Auto-scaling group):** The Query API tier scales horizontally in response to request rate, so the API layer itself does not become a bottleneck as query volume grows 10×.
- **DD-3.6 (Accepted staleness trade-off):** The decision to accept a short staleness window (≤ 5 s TTL + event-driven invalidation) is explicitly recorded, making the cache effective without coupling the write path.

The combination of a horizontally scalable, stateless API tier and a cache layer in front of the data store is a well-established pattern for this class of scalability requirement. The ≤ 20% latency degradation constraint is plausible given these decisions, though it is not formally proven (no load model or capacity calculation is provided in the draft — see residual issues).

One caveat: the availability of Redis itself (noted under QA-3) also affects QA-4. A Redis outage would force all queries to the Price Read Store, potentially causing latency to spike well beyond 20% degradation. This is a shared residual issue.

---

##### QA-8 — 100% of price-publication performance and reliability metrics collectable on demand at runtime.

**Verdict: SATISFIED**

**Justification:**

- **DD-3.7** mandates that every component on the publication path (Outbox Relay, Price Read Store Updater, Channel Management Adapter, Query API) emits structured metrics — specifically: event-produced counter, event-consumed counter, delivery latency histogram, and failure counter — to a cloud-native Monitoring & Observability Service.
- OpenTelemetry distributed traces are added as a complement, enabling end-to-end correlation of individual price-change events across components.
- **DD-3.8** adds a dead-letter topic, which itself is an observable failure signal that feeds into the monitoring service.
- The Monitoring & Observability Service element is instantiated in Step 5 with explicit inbound interfaces from all publication-path components.

The phrase "100% of these metrics can be collected on demand" is satisfied by the push-based metrics SDK and the on-demand query API of the Monitoring & Observability Service. No publication-path component is left without a metrics interface.

One minor gap: the draft does not specify **who** (which role) has access to the monitoring service or how access is controlled. This is a secondary concern and does not affect the functional satisfaction of QA-8.

---

#### Residual Issues

| # | Issue | Affected Driver(s) | Suggested Resolution |
|---|-------|--------------------|----------------------|
| R-1 | **Price Read Store availability not specified.** The draft does not state whether the Price Read Store is deployed with multi-AZ replication, read replicas, or any failover mechanism. A single-instance store is a SPOF that prevents meeting the 99.9% SLA. | QA-3, QA-4 | In Iteration 4 (or by revising this iteration), specify that the Price Read Store is deployed as a managed, multi-AZ database instance (e.g., RDS Multi-AZ or equivalent), consistent with CON-6. |
| R-2 | **Redis Cache availability and fallback not specified.** The draft does not address Redis cluster/sentinel configuration or what happens when Redis is unavailable. A Redis outage would both break the 99.9% SLA (QA-3) and cause latency to spike beyond 20% degradation (QA-4). | QA-3, QA-4 | Specify Redis in cluster mode (or with a replica) and add an explicit fallback: if Redis is unreachable, the Query API reads directly from the Price Read Store (degraded but functional). |
| R-3 | **No capacity model or latency budget.** The claim that the system can handle 1 M queries/day with ≤ 20% latency degradation is asserted but not supported by any sizing estimate or latency budget. | QA-4 | Provide a back-of-envelope capacity calculation (e.g., 1 M queries/day ≈ ~12 queries/second average, with peak multiplier) to validate that the chosen Redis + auto-scaling design is sufficient. This is a design-time validation activity, not a new architectural element. |
| R-4 | **Outbox Relay is a new SPOF on the publication path.** The draft introduces the Outbox Relay as a single component. If it crashes and is slow to restart, price events will not be published to Kafka, violating QA-2 and potentially QA-3 (if the query path depends on fresh prices). | QA-2, QA-3 | Specify that the Outbox Relay is deployed with at least two instances (active-active or active-passive with leader election), or that the cloud deployment platform (CON-6) ensures rapid restart (e.g., Kubernetes liveness probe with restart policy). |
| R-5 | **Monitoring access control not addressed.** The draft does not specify who can access the Monitoring & Observability Service or how access is secured. | QA-8, QA-5 (secondary) | Address in Iteration 4 (Development and Operations), where operational concerns are in scope. |
| R-6 | **Dead-letter topic operational process not defined.** DD-3.8 introduces a dead-letter topic for exhausted retries but does not define the operational process for reprocessing or alerting. Without this, events in the dead-letter topic may go unnoticed, undermining QA-2. | QA-2, QA-8 | Define an alert (via the Monitoring & Observability Service) that fires when any message lands in the dead-letter topic, and document the manual reprocessing procedure. This is partly an operational concern for Iteration 4. |

---

#### Concrete Revisions to the Draft

##### Revision 1 — Address R-1: Specify Price Read Store high-availability configuration

**In Step 5 (Elements table), revise the Price Read Store row to read:**

> **Price Read Store** — Deployed as a **managed, multi-AZ relational or document database** (consistent with CON-6). The primary instance has a synchronous standby in a second availability zone; automatic failover is handled by the cloud provider. This eliminates the Price Read Store as a SPOF on the query path.

**Add DD-3.9:**
> Deploy the Price Read Store as a **multi-AZ managed database** with automatic failover. The cloud provider manages promotion of the standby on primary failure, with a failover time typically < 60 s, which is compatible with the 99.9% SLA (which allows ~8.7 hours downtime/year, or ~43 minutes/month). *Drivers: QA-3, CON-6.*

---

##### Revision 2 — Address R-2: Specify Redis availability and fallback

**In Step 5 (Elements table), revise the Redis Cache row to read:**

> **Redis Cache** — Deployed in **cluster mode** (or with at least one replica and Redis Sentinel for failover), consistent with CON-6 managed Redis offerings. The Query API implements a **cache-bypass fallback**: if Redis is unreachable, the Query API reads directly from the Price Read Store and logs a degraded-mode metric.

**Add DD-3.10:**
> Deploy Redis in **cluster/replica mode** with automatic failover. The Query API must treat Redis as a **best-effort accelerator**, not a hard dependency: on Redis connection failure, fall back to the Price Read Store. This prevents a Redis outage from causing a full query-path outage (QA-3) and bounds the latency impact (QA-4). *Drivers: QA-3, QA-4, CON-6.*

---

##### Revision 3 — Address R-4: Specify Outbox Relay deployment for resilience

**In Step 5 (Elements table), revise the Outbox Relay row to add:**

> The Outbox Relay is deployed with **at least two instances** managed by the cloud platform's container orchestration (CON-6). Instances use a **leader-election mechanism** (or row-level locking on the outbox table) to prevent duplicate publishing while ensuring that a relay instance failure does not halt publication.

**Add DD-3.11:**
> Deploy the Outbox Relay with **redundant instances and leader election** (or DB-level row locking to prevent duplicate processing). This ensures the relay is not a SPOF on the publication path. *Drivers: QA-2, QA-3, CRN-4.*

---

##### Summary

Three concrete revisions are needed. Residual issues R-3, R-5, and R-6 do not require revisions to the current draft's architectural decisions but should be carried forward: R-3 as a design-time validation task, R-5 and R-6 as topics for Iteration 4 (Development and Operations).

---

## Iteration 4 — Addressing Development and Operations

_revise turn 12 @ 2026-06-09T04:42:35.094336Z_  
_reflect turn 11 @ 2026-06-09T04:39:48.193841Z_

### ADD Steps 2..6 (revised design)

### ADD Step 2 — Iteration Goal & Selected Drivers

**Iteration Goal:** Establish the development workflow, deployment pipeline, environment management, and testability structures that allow the team to build, verify, and operate the HPS reliably across non-production and production environments without code changes, while keeping the architecture open to future protocol additions and free of technical debt.

**Drivers in scope:**

| Driver | Statement (from prior knowledge) |
|--------|----------------------------------|
| CRN-3 | Allocate work across the development team members. |
| CRN-4 | Avoid introducing technical debt. |
| CRN-5 | Establish a continuous deployment infrastructure. |
| QA-6  | Add a new price-query endpoint using a protocol other than REST without modifying core components. |
| QA-7  | Migrate the application between non-production environments with no code modifications. |
| QA-9  | Support 100% integration testing independently of external systems. |
| CON-3 | Code must be hosted on the proprietary Git platform already used by the company. |
| CON-4 | Initial version within 6 months; MVP within 2 months. |
| CON-6 | Prefer a cloud-native approach. |

---

### ADD Step 3 — Element(s) to Refine

The elements refined in this iteration are the **supporting structures around the components identified in Iterations 1–3**:

1. **All deployable service components** (API Gateway, Pricing Service, Price Publication Service, Query Service, Hotel/Rate/User Management Services, Angular Frontend) — refined to define how they are packaged, configured, and deployed across environments.
2. **The Query Service** — refined further to introduce the protocol-adapter structure required by QA-6.
3. **The CI/CD pipeline** — introduced as a new structural element to satisfy CRN-5, CON-3, CON-4, and QA-7.
4. **Test infrastructure** — introduced as a new structural element to satisfy QA-9.
5. **Team module boundaries** — refined to support CRN-3 work allocation.

---

### ADD Step 4 — Candidate Design Concepts and Chosen Ones with Rationale

#### 4.1 Deployment & Environment Portability (QA-7, CON-6, CRN-4)

| Candidate | Description | Trade-offs |
|-----------|-------------|------------|
| **Container-per-service with environment-injected configuration** | Each service is packaged as a Docker image; environment-specific values (DB URLs, Kafka brokers, external API endpoints) are injected via environment variables or a cloud-native config service at runtime. The same image is promoted through dev → staging → production. | ✅ No code changes between environments. ✅ Cloud-native (CON-6). ✅ Aligns with team's existing Java/Kafka knowledge (CRN-2). ⚠️ Requires disciplined secret management — addressed by DD-4.12. |
| VM-per-service with config files baked in | Config files are embedded in the artifact per environment. | ❌ Requires code/artifact changes per environment — violates QA-7. ❌ Not cloud-native. |
| Serverless functions | Each endpoint is a function. | ❌ Kafka-based publication (CRN-2) and stateful pricing logic are poor fits. |

**Chosen:** Container-per-service with environment-injected configuration, orchestrated by Kubernetes. Secrets are managed via the cloud provider's secret manager (CON-2, CON-6). Configuration is separated from code (CRN-4). Kubernetes manifests are managed via Kustomize overlays (DD-4.11).

---

#### 4.2 CI/CD Pipeline (CRN-5, CON-3, CON-4)

| Candidate | Description | Trade-offs |
|-----------|-------------|------------|
| **Pipeline-as-code in the company Git platform** | CI/CD pipeline definitions (build, test, containerize, deploy) are stored as code in the same Git repository used by the project (CON-3). Each merge to a protected branch triggers the pipeline automatically. | ✅ Traceable, version-controlled pipeline. ✅ Uses existing Git platform (CON-3). ✅ Supports MVP in 2 months via fast feedback (CON-4). |
| External CI tool with manual triggers | A separate CI server is configured manually. | ❌ Not version-controlled. ❌ Slower feedback. ❌ Adds operational overhead. |

**Chosen:** Pipeline-as-code stored in the company Git platform (CON-3). The pipeline has five stages: **Build → Unit-Test → Integration-Test → Deploy → Deploy Observability Config**. Deployment to production requires a manual approval gate restricted to the Platform/Integration Team lead (DD-4.12, CRN-4). The branching strategy is trunk-based development with short-lived feature branches, enabling the MVP to be demonstrated within 2 months (CON-4).

---

#### 4.3 Protocol-Adapter Structure for Query Service (QA-6, CON-5, CRN-4)

| Candidate | Description | Trade-offs |
|-----------|-------------|------------|
| **Ports-and-Adapters (Hexagonal) pattern on the Query Service** | The Query Service exposes a technology-neutral internal port (interface). Each protocol (REST today, gRPC tomorrow) is an adapter that translates the protocol into calls on that port. Adding gRPC requires only a new adapter module — no changes to the core pricing query logic. | ✅ Directly satisfies QA-6. ✅ Prevents technical debt from protocol coupling (CRN-4). ✅ Consistent with CON-5 (REST now, other protocols later). |
| Single REST controller with protocol translation middleware | A middleware layer converts gRPC/other calls to REST before reaching the service. | ❌ Adds latency. ❌ Core service still implicitly REST-shaped — violates QA-6 intent. |
| Separate microservice per protocol | Each protocol gets its own service. | ❌ Duplicates business logic. ❌ Increases operational complexity. ❌ Technical debt (CRN-4). |

**Chosen:** Ports-and-Adapters on the Query Service. The `QueryPort` interface is the stable internal contract. `RestQueryAdapter` and (future) `GrpcQueryAdapter` are modules within the **same deployable Query Service container**, exposed on different ports. Adding the gRPC adapter requires no new Kubernetes Deployment object and zero changes to `QueryCore`. The API Gateway routes to the appropriate adapter endpoint.

---

#### 4.4 Testability / Test Infrastructure (QA-9, CRN-4)

| Candidate | Description | Trade-offs |
|-----------|-------------|------------|
| **Test doubles (stubs/mocks) + embedded infrastructure + contract tests** | External systems (channel management REST API, cloud identity service) are replaced by configurable stubs in the integration-test environment. Kafka and PostgreSQL are run as containerized instances via Testcontainers. Stub contracts are validated against real external API schemas using consumer-driven contract tests (Pact). | ✅ 100% integration testing independent of external systems (QA-9). ✅ No external network dependencies in CI. ✅ Stub drift is detected automatically (R-3 closed). ✅ Aligns with Java/Kafka knowledge (CRN-2). |
| Contract tests only (no stubs) | Only consumer-driven contract tests are used; real external systems are called. | ❌ Cannot guarantee independence from external systems (violates QA-9). |
| Shared staging environment for all integration tests | All tests run against a shared staging environment. | ❌ Flaky tests due to shared state. ❌ Cannot run in isolation. |

**Chosen:** Stubs for external REST APIs (channel management, identity service) + Testcontainers for Kafka and PostgreSQL + Pact consumer-driven contract tests to keep stubs in sync with real external API schemas. A stub version mismatch fails the Integration-Test stage (DD-4.10).

---

#### 4.5 Work Allocation (CRN-3, CON-4)

**Chosen approach:** Module ownership aligned to bounded contexts identified in Iterations 1–3. Each team sub-group owns one or more services end-to-end (frontend through deployment). This is enforced by repository structure (separate directories per service) and protected branches in the Git platform (CON-3). The API Gateway, shared libraries (`QueryPort` interface, event schemas), Kubernetes manifests, and CI/CD pipeline are owned by the Platform/Integration Team to prevent divergence (CRN-4). The MVP scope is defined as the subset of services supporting **HPS-1 (Login)**, **HPS-2 (Modify prices)**, and **HPS-3 (Query prices)**, allowing all teams to focus initial effort on those bounded contexts to meet the 2-month milestone (CON-4).

---

### ADD Step 5 — Instantiated Elements, Responsibilities, and Interfaces

#### 5.1 New and Refined Architectural Elements

| Element | Type | Responsibility |
|---------|------|----------------|
| `RestQueryAdapter` | Service module (adapter) | Exposes the REST price-query endpoint on port 8080; translates HTTP requests into calls on `QueryPort`. |
| `GrpcQueryAdapter` *(future)* | Service module (adapter) | Exposes a gRPC price-query endpoint on port 9090 within the same Query Service container; translates gRPC calls into calls on `QueryPort`. Adding this module requires no changes to `QueryCore` and no new Kubernetes Deployment. |
| `QueryCore` | Service module (port + logic) | Implements `QueryPort`; contains all pricing query business logic; has no dependency on any transport protocol. |
| `QueryPort` | Java interface | Stable internal contract: `PriceResult queryPrice(HotelId hotelId, LocalDate date, RateId rateId)`. |
| `CI/CD Pipeline` | Infrastructure element | Five stages: Build → Unit-Test → Integration-Test → Deploy → Deploy Observability Config. Defined as pipeline-as-code in the Git repository. Production deployment requires manual approval by the Platform/Integration Team lead. |
| `Environment Config Store` | Infrastructure element | Cloud provider secret/config manager; holds environment-specific values (DB URLs, Kafka broker addresses, external API endpoints, credentials). Injected into containers at startup via Kubernetes Secrets and ConfigMaps. Secrets are scoped per environment and per pipeline stage; Build and Test stages have no access to production secrets. |
| `Kustomize Overlay Set` | Infrastructure element | `base/` layer contains environment-agnostic Kubernetes manifests; `overlays/dev`, `overlays/staging`, `overlays/prod` inject environment-specific values. This is the sole mechanism for environment differentiation, mechanically enforcing QA-7. |
| `Stub: Channel Management API` | Test infrastructure | HTTP stub server simulating the channel management REST API; used in integration tests. Contract validated against real API schema via Pact. |
| `Stub: Identity Service` | Test infrastructure | HTTP stub server simulating the cloud identity service; used in integration tests. Contract validated against real API schema via Pact. |
| `Pact Contract Tests` | Test infrastructure | Consumer-driven contract tests that validate stub fidelity against real external API schemas. A version mismatch fails the Integration-Test pipeline stage. |
| `Testcontainers Runtime` | Test infrastructure | Manages containerized Kafka and PostgreSQL instances for integration tests; started and torn down per test suite. |
| `Container Registry` | Infrastructure element | Stores versioned Docker images for all services; images are tagged by commit SHA and are immutable. Images are signed at push time and verified at pull time by the Kubernetes cluster. |
| `Kubernetes Cluster (per env)` | Infrastructure element | Orchestrates containers in dev, staging, and production environments; environment config is injected via Kubernetes Secrets and ConfigMaps sourced from the cloud config store. |
| `Observability Config Deployment` | Pipeline step / infrastructure element | Deploys monitoring agent configuration (metric exporters, log shippers established in Iteration 3) alongside each service deployment as part of pipeline Stage 5, ensuring QA-8 is not broken by environment promotion. |

#### 5.2 Team Module Ownership and MVP Scope

| Team | Owned Elements | MVP Priority |
|------|----------------|--------------|
| Frontend Team | `angular-frontend/`, `query-service/adapters/rest/` | ✅ HPS-1, HPS-3 |
| Pricing Team | `pricing-service/`, `price-publication-service/`, `query-service/core/`, `shared-libs/query-port/` | ✅ HPS-2, HPS-3 |
| Management Team | `hotel-management-service/`, `rate-management-service/`, `user-management-service/` | ⚠️ Post-MVP (HPS-4, HPS-5, HPS-6) |
| Platform/Integration Team | `api-gateway/`, `infra/kubernetes/base/`, `infra/kubernetes/overlays/`, `infra/pipeline/`, `shared-libs/event-schemas/`, `QueryPort` interface governance | ✅ All MVP services |

#### 5.3 Interfaces

| Interface | Between | Contract |
|-----------|---------|----------|
| `QueryPort` | `RestQueryAdapter` / `GrpcQueryAdapter` → `QueryCore` | Java interface: `PriceResult queryPrice(HotelId hotelId, LocalDate date, RateId rateId)` |
| Pipeline trigger | Git platform → CI/CD Pipeline | Push/merge event on protected branch triggers pipeline run (CON-3) |
| Config injection | Environment Config Store → Kubernetes Pod | Environment variables injected at pod startup via Kubernetes Secrets/ConfigMaps; no config in container image |
| Kustomize overlay application | `infra/kubernetes/overlays/<env>` → Kubernetes Cluster | `kubectl apply -k overlays/<env>` applies the environment-specific manifest set |
| Stub HTTP interface | Integration tests → `Stub: Channel Management API` | REST API matching the real channel management contract; version pinned and validated by Pact |
| Stub HTTP interface | Integration tests → `Stub: Identity Service` | REST API matching the real identity service contract; version pinned and validated by Pact |
| Pact contract verification | `Pact Contract Tests` → real external API schemas | Consumer-driven contract; mismatch fails the Integration-Test stage |
| Container promotion | CI/CD Pipeline → Container Registry → Kubernetes Cluster | Immutable commit-SHA-tagged image promoted across environments; no rebuild; image signature verified at pull |
| Production approval gate | Platform/Integration Team lead → CI/CD Pipeline | Manual approval action in the Git platform's pipeline UI; gated by Git platform RBAC |
| Observability config deployment | Pipeline Stage 5 → Kubernetes Cluster | Applies monitoring agent ConfigMaps/DaemonSet specs alongside service deployment manifests |

---

### ADD Step 6 — Views and Design Decisions

#### View 1 — CI/CD Pipeline and Environment Flow

```mermaid
flowchart LR
    subgraph Git["Company Git Platform (CON-3)"]
        direction TB
        Repo["Source Repository\n(pipeline-as-code included)"]
    end

    subgraph Pipeline["CI/CD Pipeline (CRN-5)"]
        direction LR
        B["1 · Build\n(compile + package)"]
        U["2 · Unit Test"]
        I["3 · Integration Test\n(stubs + Pact + Testcontainers)"]
        D_dev["4a · Deploy → Dev"]
        D_stg["4b · Deploy → Staging\n(auto, on main branch)"]
        D_prd["4c · Deploy → Production\n(manual approval gate —\nPlatform Lead only)"]
        O["5 · Deploy\nObservability Config"]

        B --> U --> I --> D_dev --> D_stg --> D_prd --> O
    end

    subgraph Registry["Container Registry"]
        Img["Immutable Image\n(commit-SHA tag,\nimage-signed)"]
    end

    subgraph Envs["Cloud Environments (CON-6)"]
        Dev["Dev Cluster\n(Kubernetes)"]
        Stg["Staging Cluster\n(Kubernetes)"]
        Prd["Production Cluster\n(Kubernetes)"]
    end

    subgraph ConfigStore["Environment Config Store\n(Cloud Secret/Config Manager)"]
        CfgDev["Dev Config\n(scoped: dev only)"]
        CfgStg["Staging Config\n(scoped: staging only)"]
        CfgPrd["Prod Config\n(scoped: prod only,\nno access from Build/Test stages)"]
    end

    Repo -->|"push / merge triggers"| B
    I -->|"push signed image"| Img
    Img -->|"pull + verify signature"| Dev
    Img -->|"pull + verify signature"| Stg
    Img -->|"pull + verify signature"| Prd
    CfgDev --> Dev
    CfgStg --> Stg
    CfgPrd --> Prd
```

---

#### View 2 — Query Service Ports-and-Adapters Structure (QA-6)

```mermaid
classDiagram
    class QueryPort {
        <<interface>>
        +queryPrice(hotelId: HotelId, date: LocalDate, rateId: RateId) PriceResult
    }

    class QueryCore {
        +queryPrice(hotelId: HotelId, date: LocalDate, rateId: RateId) PriceResult
        -priceRepository: PriceRepository
    }

    class RestQueryAdapter {
        +GET /prices HTTP endpoint
        +port 8080
        -port: QueryPort
    }

    class GrpcQueryAdapter {
        <<future>>
        +QueryPrice RPC
        +port 9090
        -port: QueryPort
    }

    class PriceRepository {
        <<interface>>
        +findPrice(hotelId: HotelId, date: LocalDate, rateId: RateId) PriceResult
    }

    class PriceRepositoryImpl {
        +findPrice(hotelId: HotelId, date: LocalDate, rateId: RateId) PriceResult
    }

    note for GrpcQueryAdapter "Same deployable container as RestQueryAdapter.\nAdding this adapter requires zero changes to QueryCore\nand no new Kubernetes Deployment object."

    QueryPort <|.. QueryCore : implements
    RestQueryAdapter --> QueryPort : uses
    GrpcQueryAdapter --> QueryPort : uses
    QueryCore --> PriceRepository : uses
    PriceRepository <|.. PriceRepositoryImpl : implements
```

---

#### View 3 — Integration Test Infrastructure (QA-9)

```mermaid
flowchart TB
    subgraph CI["CI Pipeline — Integration-Test Stage"]
        direction TB

        subgraph SUT["System Under Test"]
            PS["Pricing Service"]
            PPS["Price Publication Service"]
            QS["Query Service\n(QueryCore + RestQueryAdapter)"]
            HMS["Hotel Mgmt Service"]
        end

        subgraph TestInfra["Test Infrastructure (Testcontainers)"]
            KafkaTC["Kafka\n(containerized)"]
            DBTC["PostgreSQL\n(containerized)"]
        end

        subgraph Stubs["External System Stubs"]
            StubCM["Stub: Channel\nManagement API\n(Pact-validated)"]
            StubIS["Stub: Identity\nService\n(Pact-validated)"]
        end

        subgraph Pact["Contract Validation"]
            PactTests["Pact Consumer-Driven\nContract Tests\n(mismatch fails stage)"]
        end

        TestSuite["Integration Test Suite\n(JUnit + REST-assured)"]
    end

    TestSuite -->|"HTTP calls"| QS
    TestSuite -->|"HTTP calls"| PS
    TestSuite -->|"HTTP calls"| HMS
    PS -->|"publish events"| KafkaTC
    PPS -->|"consume events"| KafkaTC
    PPS -->|"push prices"| StubCM
    PS -->|"read/write"| DBTC
    QS -->|"read"| DBTC
    HMS -->|"read/write"| DBTC
    TestSuite -->|"verify stub calls"| StubCM
    StubIS -->|"token validation responses"| PS
    StubIS -->|"token validation responses"| QS
    PactTests -->|"validates contract of"| StubCM
    PactTests -->|"validates contract of"| StubIS
```

---

#### View 4 — Module Ownership and Repository Structure (CRN-3, CON-3)

```mermaid
flowchart TB
    subgraph GitRepo["Company Git Repository (CON-3)"]
        direction TB

        subgraph FrontendTeam["Frontend Team — MVP: HPS-1, HPS-3"]
            FE["angular-frontend/"]
            RQA["query-service/adapters/rest/"]
        end

        subgraph PricingTeam["Pricing Team — MVP: HPS-2, HPS-3"]
            PricingSvc["pricing-service/"]
            PubSvc["price-publication-service/"]
            QCore["query-service/core/"]
            QPort["shared-libs/query-port/"]
        end

        subgraph MgmtTeam["Management Team — Post-MVP: HPS-4, HPS-5, HPS-6"]
            HotelSvc["hotel-management-service/"]
            RateSvc["rate-management-service/"]
            UserSvc["user-management-service/"]
        end

        subgraph PlatformTeam["Platform / Integration Team — All MVP Services"]
            GW["api-gateway/"]
            K8sBase["infra/kubernetes/base/"]
            K8sOverlays["infra/kubernetes/overlays/\n  dev/  staging/  prod/"]
            CICD["infra/pipeline/"]
            Schemas["shared-libs/event-schemas/"]
        end
    end
```

---

#### View 5 — Kustomize Overlay Structure (QA-7, CON-6)

```mermaid
flowchart TB
    subgraph KustomizeTree["Kustomize Manifest Tree (infra/kubernetes/)"]
        direction TB
        Base["base/\n(environment-agnostic manifests:\nDeployments, Services, ConfigMap templates)"]

        OverlayDev["overlays/dev/\nkustomization.yaml\n— image tag: commit-SHA\n— replicas: 1\n— configMapGenerator: dev values"]
        OverlayStg["overlays/staging/\nkustomization.yaml\n— image tag: commit-SHA\n— replicas: 2\n— configMapGenerator: staging values"]
        OverlayPrd["overlays/prod/\nkustomization.yaml\n— image tag: commit-SHA\n— replicas: N (HA)\n— configMapGenerator: prod values\n— secretGenerator: refs cloud secret store"]

        Base --> OverlayDev
        Base --> OverlayStg
        Base --> OverlayPrd
    end

    subgraph Clusters["Cloud Kubernetes Clusters (CON-6)"]
        Dev["Dev Cluster"]
        Stg["Staging Cluster"]
        Prd["Production Cluster"]
    end

    OverlayDev -->|"kubectl apply -k overlays/dev"| Dev
    OverlayStg -->|"kubectl apply -k overlays/staging"| Stg
    OverlayPrd -->|"kubectl apply -k overlays/prod"| Prd
```

---

#### Design Decisions

| ID | Decision | Rationale | Drivers |
|----|----------|-----------|---------|
| DD-4.1 | All services are packaged as Docker container images; the same image is promoted unchanged across dev, staging, and production environments. | Eliminates the need for code or artifact changes between environments. Supports cloud-native deployment. | QA-7, CON-6, CRN-4 |
| DD-4.2 | Environment-specific configuration (DB URLs, Kafka broker addresses, external API endpoints, credentials) is injected at container startup via Kubernetes Secrets and ConfigMaps sourced from the cloud provider's secret/config manager. | Separates configuration from code, preventing environment-specific logic from entering the codebase and accumulating as technical debt. | QA-7, CON-2, CON-6, CRN-4 |
| DD-4.3 | The CI/CD pipeline is defined as pipeline-as-code and stored in the same Git repository as the application source code. | Keeps pipeline definitions version-controlled, reviewable, and traceable alongside the code they build. Uses the existing company Git platform. | CRN-5, CON-3, CRN-4 |
| DD-4.4 | The pipeline has five sequential stages: Build → Unit-Test → Integration-Test → Deploy → Deploy Observability Config. Deployment to production requires a manual approval gate restricted to the Platform/Integration Team lead. The branching strategy is trunk-based development with short-lived feature branches. The MVP scope is defined as HPS-1, HPS-2, and HPS-3, allowing all teams to focus initial effort on those bounded contexts to meet the 2-month milestone. | Fast feedback on every commit supports the 2-month MVP deadline. The manual gate prevents untested changes from reaching production. Trunk-based development minimises merge conflicts and keeps the main branch always releasable. Explicit MVP scope ensures the 2-month milestone is achievable. | CRN-5, CON-4, CRN-4 |
| DD-4.5 | The Query Service is structured using the Ports-and-Adapters (Hexagonal) pattern: `QueryPort` is a stable Java interface; `RestQueryAdapter` (port 8080) and future `GrpcQueryAdapter` (port 9090) are protocol-specific adapter modules within the same deployable container; `QueryCore` contains all business logic and depends only on `QueryPort`. Adding the gRPC adapter requires no new Kubernetes Deployment object and zero changes to `QueryCore`. | Adding a new protocol requires only a new adapter module, directly satisfying QA-6. Decoupling transport from logic prevents protocol-specific concerns from polluting the core, avoiding technical debt. Co-locating adapters in one container avoids unnecessary operational complexity. | QA-6, CON-5, CRN-4 |
| DD-4.6 | Integration tests use Testcontainers to spin up containerized Kafka and PostgreSQL instances, and HTTP stub servers to simulate the channel management API and the cloud identity service. | Enables 100% integration test coverage without any dependency on live external systems, making tests runnable in the CI pipeline in any environment. | QA-9, CRN-4 |
| DD-4.7 | Module ownership is aligned to the bounded contexts established in Iterations 1–3. Each team owns a set of service directories end-to-end. The `QueryPort` interface, shared event schemas, Kubernetes manifests, and CI/CD pipeline are owned by the Platform/Integration Team to enforce stable contracts. | Distributes work clearly across team members, reduces merge conflicts, and ensures that shared contracts are governed centrally to prevent divergence and technical debt. | CRN-3, CRN-4, CON-4 |
| DD-4.8 | Container images are stored in a cloud-hosted container registry, referenced by immutable commit-SHA tags, signed at push time, and signature-verified at pull time by the Kubernetes cluster. No environment-specific images are built. | Guarantees that exactly the same binary artifact is tested in staging and deployed to production, eliminating artifact drift. Image signing prevents supply-chain tampering. | QA-7, CON-6, CRN-4 |
| DD-4.9 | Kubernetes is used as the container orchestration platform across all environments (dev, staging, production). | Provides a uniform deployment target so that Kubernetes manifests work identically across environments, supporting no-code-change promotion. Aligns with the cloud-native preference. | QA-7, CON-6, CRN-4 |
| DD-4.10 | Stub contracts for the channel management API and identity service are versioned and validated against the real external API schemas in the CI pipeline using Pact consumer-driven contract tests. A stub version mismatch fails the Integration-Test stage. | Prevents silent stub drift from undermining the independence guarantee of QA-9. Ensures that integration tests remain a reliable proxy for real integration behaviour. | QA-9, CRN-4 |
| DD-4.11 | Kubernetes manifests are managed using Kustomize overlays: a `base/` layer contains environment-agnostic manifests; `overlays/dev`, `overlays/staging`, and `overlays/prod` inject environment-specific values. This is the sole mechanism for environment differentiation, mechanically enforcing QA-7. | Kustomize is a cloud-native, declarative tool that enforces the separation of environment-specific values from base manifests without requiring a separate templating language. It is the single source of truth for environment differences, making QA-7 structurally guaranteed rather than merely asserted. | QA-7, CON-6, CRN-4 |
| DD-4.12 | The production deployment approval gate is restricted to the Platform/Integration Team lead via Git platform RBAC. Secrets in the Environment Config Store are scoped per environment and per pipeline stage; the Build and Test stages have no access to production secrets. Container images are signed at push time and verified at pull time by the Kubernetes cluster. | Prevents unauthorised or accidental production deployments. Limits the blast radius of a compromised pipeline stage. Provides supply-chain integrity for deployed artifacts. | CRN-4, CON-6, CRN-5 |

---

### ADD Step 7 — Analysis of Current Design

#### Driver-by-Driver Verdict

| # | Driver | Verdict | Justification |
|---|--------|---------|---------------|
| 1 | **CRN-3** | **SATISFIED** | DD-4.7 and View 4 define four named team sub-groups (Frontend, Pricing, Management, Platform/Integration), each with explicit ownership of specific service directories in the Git repository. MVP scope (DD-4.4) further focuses the Frontend, Pricing, and Platform teams on HPS-1/2/3 for the first 2 months, giving the Management Team a clear post-MVP window. The `QueryPort` interface and shared event schemas are centrally governed by the Platform Team to prevent divergence. Work boundaries are traceable to the bounded contexts from Iterations 1–3. |
| 2 | **CRN-4** | **SATISFIED** | Multiple decisions collectively address this: DD-4.2 separates config from code; DD-4.5 uses Ports-and-Adapters to prevent protocol coupling in `QueryCore`; DD-4.6 and DD-4.10 use test doubles with Pact-validated contracts to keep tests clean and reliable; DD-4.7 centralises shared contracts; DD-4.8 uses immutable, signed image tags to prevent artifact drift; DD-4.11 uses Kustomize to enforce environment separation declaratively; DD-4.12 scopes secrets per stage to prevent credential leakage. No decision introduces a known debt pattern. |
| 3 | **CRN-5** | **SATISFIED** | DD-4.3 and DD-4.4 define a five-stage pipeline-as-code (Build → Unit-Test → Integration-Test → Deploy → Deploy Observability Config) stored in the company Git repository. View 1 shows the full pipeline flow including automatic promotion to dev/staging, a manual gate to production, and observability config deployment as a first-class pipeline stage. The pipeline is version-controlled and triggered on push/merge events. |
| 4 | **QA-6** | **SATISFIED** | DD-4.5 and View 2 implement the Ports-and-Adapters pattern on the Query Service. `QueryCore` depends only on the `QueryPort` Java interface. Adding `GrpcQueryAdapter` requires creating one new module within the existing container, with zero changes to `QueryCore` or any other existing component. The future adapter is explicitly shown in the class diagram with a note confirming no new Kubernetes Deployment is needed. |
| 5 | **QA-7** | **SATISFIED** | DD-4.1 (immutable Docker images promoted unchanged), DD-4.2 (all environment-specific values injected at runtime), DD-4.8 (commit-SHA image tags, image signing), DD-4.9 (uniform Kubernetes target), and DD-4.11 (Kustomize overlays as the sole environment-differentiation mechanism) together ensure that no code or artifact change is needed when moving between dev, staging, and production. View 5 shows the Kustomize tree mechanically enforcing this guarantee. |
| 6 | **QA-9** | **SATISFIED** | DD-4.6 and View 3 show that all external dependencies (Kafka, PostgreSQL, channel management API, identity service) are replaced by Testcontainers instances or HTTP stub servers during integration tests. DD-4.10 adds Pact contract tests to prevent stub drift, ensuring stubs remain faithful proxies for the real external systems. The test suite is self-contained and runnable in the CI pipeline without any live external network access. |
| 7 | **CON-3** | **SATISFIED** | DD-4.3 explicitly states that the pipeline-as-code is stored in the same Git repository on the company platform. View 4 shows the entire repository structure hosted in a single "Company Git Repository." The pipeline trigger interface (Step 5.3) is defined as a push/merge event on the company Git platform. All shared libraries, Kubernetes manifests, and pipeline definitions are co-located in the same repository, making the Git platform the single source of truth for all project artifacts. |
| 8 | **CON-4** | **SATISFIED** | DD-4.4 explicitly defines the MVP scope as HPS-1, HPS-2, and HPS-3, and adopts trunk-based development with short-lived feature branches to keep the main branch always releasable. The five-stage pipeline provides fast feedback on every commit. DD-4.7 assigns the Management Team to post-MVP work (HPS-4, HPS-5, HPS-6), freeing the Frontend and Pricing Teams to concentrate on the 2-month milestone. The 6-month full delivery is supported by the parallel team structure and the continuous deployment infrastructure. The partial-satisfaction concern from the draft is resolved by the explicit MVP scope definition in DD-4.4. |
| 9 | **CON-6** | **SATISFIED** | DD-4.1 (Docker containers), DD-4.2 (cloud provider secret/config manager), DD-4.8 (cloud-hosted container registry with image signing), DD-4.9 (Kubernetes orchestration), DD-4.11 (Kustomize for cloud-native manifest management), and DD-4.12 (cloud-scoped secret management) collectively constitute a fully cloud-native deployment architecture. All infrastructure elements are cloud-managed and consistent with CON-2 (cloud-hosted resources) established in earlier iterations. |

---

#### Residual Issues

| # | Issue | Status after revisions | Recommended follow-up |
|---|-------|------------------------|-----------------------|
| R-1 | MVP scope not defined | **CLOSED** — DD-4.4 explicitly defines the MVP as HPS-1, HPS-2, HPS-3 and adopts trunk-based development. | None. |
| R-2 | `GrpcQueryAdapter` deployment path not specified | **CLOSED** — DD-4.5 and the note in View 2 clarify that both adapters are modules within the same deployable container, exposed on different ports, with no new Kubernetes Deployment required. | None. |
| R-3 | Stub fidelity and contract governance not addressed | **CLOSED** — DD-4.10 introduces Pact consumer-driven contract tests; a stub version mismatch fails the Integration-Test stage. View 3 shows Pact validation as a first-class element of the test infrastructure. | None. |
| R-4 | Kubernetes manifest management strategy not specified | **CLOSED** — DD-4.11 adopts Kustomize overlays as the sole environment-differentiation mechanism. View 5 shows the full `base/` + `overlays/` tree and the `kubectl apply -k` deployment commands. | None. |
| R-5 | Monitoring/observability pipeline not connected to CI/CD | **CLOSED** — DD-4.4 adds Stage 5 (Deploy Observability Config) to the pipeline. View 1 shows this as the final pipeline stage, applied after every successful deployment. The `Observability Config Deployment` element in Step 5.1 defines its responsibility. | None. |
| R-6 | Security of the CI/CD pipeline itself not addressed | **CLOSED** — DD-4.12 restricts the production approval gate to the Platform/Integration Team lead via Git platform RBAC, scopes secrets per environment and per pipeline stage, and mandates image signing at push and verification at pull. | None. |

---

#### Overall Assessment

All nine drivers in scope for this iteration are **fully satisfied** in the revised design. The six residual issues identified during self-reflection have all been closed by the six concrete revisions (Rev-1 through Rev-6) applied in this final version. The architecture now provides:

- A **mechanically enforced, no-code-change promotion path** across environments (QA-7) via immutable images, Kustomize overlays, and runtime config injection.
- A **fully self-contained integration test infrastructure** (QA-9) with Pact-validated stubs that cannot silently drift from real external APIs.
- A **protocol-extensible Query Service** (QA-6) whose `QueryCore` is permanently insulated from transport concerns by the `QueryPort` interface.
- A **secure, version-controlled CI/CD pipeline** (CRN-5, CON-3) with RBAC-gated production deployments, scoped secrets, and signed images.
- A **clear team ownership model** (CRN-3) with an explicit MVP scope (CON-4) that makes the 2-month milestone structurally achievable.
- A **cloud-native operational foundation** (CON-6) that is consistent with and extends the infrastructure decisions made in Iterations 1–3.

No new residual issues have been introduced. The design is ready to proceed to implementation.

### ADD Step 7 — Mid-iteration self-reflection (post-draft)

_The reflection below was produced by the agent on its first draft, before applying revisions. The Step 7 verdict on the revised design appears within the revised output above._

---

#### Driver-by-Driver Analysis

| # | Driver ID | One-line restatement | Verdict | Justification |
|---|-----------|----------------------|---------|---------------|
| 1 | **CRN-3** | Allocate work across development team members. | **SATISFIED** | DD-4.7 and View 4 define four named team sub-groups (Frontend, Pricing, Management, Platform/Integration), each with explicit ownership of specific service directories in the Git repository. The `QueryPort` interface and shared event schemas are centrally governed by the Platform Team to prevent divergence. Work boundaries are traceable to the bounded contexts from Iterations 1–3. |
| 2 | **CRN-4** | Avoid introducing technical debt. | **SATISFIED** | Multiple decisions collectively address this: DD-4.2 separates config from code; DD-4.5 uses Ports-and-Adapters to prevent protocol coupling in `QueryCore`; DD-4.6 uses test doubles to keep tests clean and independent; DD-4.7 centralises shared contracts; DD-4.8 uses immutable image tags to prevent artifact drift. No decision in the draft introduces a known debt pattern. |
| 3 | **CRN-5** | Establish a continuous deployment infrastructure. | **SATISFIED** | DD-4.3 and DD-4.4 define a four-stage pipeline-as-code (Build → Unit-Test → Integration-Test → Deploy) stored in the company Git repository. View 1 shows the full pipeline flow including automatic promotion to dev/staging and a manual gate to production. The pipeline is version-controlled and triggered on push/merge events. |
| 4 | **QA-6** | Add a non-REST query endpoint without modifying core components. | **SATISFIED** | DD-4.5 and View 2 implement the Ports-and-Adapters pattern on the Query Service. `QueryCore` depends only on the `QueryPort` Java interface. Adding `GrpcQueryAdapter` requires creating one new module with zero changes to `QueryCore` or any other existing component. The future adapter is explicitly shown in the class diagram. |
| 5 | **QA-7** | Migrate between non-production environments with no code modifications. | **SATISFIED** | DD-4.1 (immutable Docker images promoted unchanged), DD-4.2 (all environment-specific values injected at runtime via Kubernetes Secrets/ConfigMaps), DD-4.8 (commit-SHA image tags), and DD-4.9 (uniform Kubernetes target across all environments) together ensure that no code or artifact change is needed when moving between dev, staging, and production. View 1 shows the same image being pulled into each environment with environment-specific config injected separately. |
| 6 | **QA-9** | Support 100% integration testing independently of external systems. | **SATISFIED** | DD-4.6 and View 3 show that all external dependencies (Kafka, PostgreSQL, channel management API, identity service) are replaced by Testcontainers instances or HTTP stub servers during integration tests. The test suite is self-contained and runnable in the CI pipeline without any live external network access. All four core services are shown under test in View 3. |
| 7 | **CON-3** | Code must be hosted on the company's proprietary Git platform. | **SATISFIED** | DD-4.3 explicitly states that the pipeline-as-code is stored in the same Git repository on the company platform. View 4 shows the entire repository structure hosted in a single "Company Git Repository." The pipeline trigger interface (Step 5.3) is defined as a push/merge event on the company Git platform. |
| 8 | **CON-4** | Initial version within 6 months; MVP within 2 months. | **PARTIALLY SATISFIED** | DD-4.4 addresses the timeline concern by establishing fast CI feedback on every commit and a pipeline that can deploy to dev immediately, supporting the 2-month MVP cadence. DD-4.7 distributes work across teams to enable parallel development. However, the draft does not explicitly prioritise which services constitute the MVP scope, nor does it define a feature-flag or trunk-based development strategy that would concretely demonstrate how the 2-month MVP milestone is met. The structural enablers are in place, but the MVP delivery plan is not fully articulated. |
| 9 | **CON-6** | Prefer a cloud-native approach. | **SATISFIED** | DD-4.1 (Docker containers), DD-4.2 (cloud provider secret/config manager), DD-4.9 (Kubernetes orchestration), and DD-4.8 (cloud-hosted container registry) collectively constitute a cloud-native deployment architecture. All infrastructure elements are cloud-managed. This is consistent with CON-2 (cloud-hosted resources) established in earlier iterations. |

---

#### Residual Issues

| # | Issue | Explanation | Suggested Resolution |
|---|-------|-------------|----------------------|
| R-1 | **MVP scope not defined** | CON-4 requires an MVP within 2 months, but the draft does not identify which subset of services/use cases constitutes the MVP, nor does it define a branching or feature-flag strategy to isolate in-progress work from the demonstrable MVP. | A subsequent planning artifact (outside ADD scope but triggered by this gap) should define MVP scope. Alternatively, a trunk-based development policy with feature flags could be added to the pipeline design. |
| R-2 | **`GrpcQueryAdapter` deployment path not specified** | View 2 marks `GrpcQueryAdapter` as future but does not specify whether it will be deployed as a separate container, a new port on the existing Query Service container, or a sidecar. This ambiguity could cause rework when the adapter is actually added. | Add a deployment topology note clarifying that adapters are modules within the same deployable unit (or separate deployable units) so the team can plan accordingly. |
| R-3 | **Stub fidelity and contract governance not addressed** | The stubs for the channel management API and identity service (DD-4.6, View 3) are described but there is no mechanism defined to keep them in sync with the real external APIs. If the real APIs change, stubs may silently diverge, undermining QA-9. | Introduce consumer-driven contract tests (e.g., Pact) or a stub-versioning policy tied to the external API version, so stub drift is detected in the pipeline. |
| R-4 | **Kubernetes manifest management strategy not specified** | DD-4.9 references Kubernetes manifests with environment-specific values injected, but the mechanism for managing manifest variants (e.g., Helm charts, Kustomize overlays, raw manifests with envsubst) is not chosen. Without this, the "no code change between environments" guarantee of QA-7 is structurally asserted but not mechanically enforced. | Choose and record a manifest templating tool (Helm or Kustomize are the natural cloud-native choices consistent with CON-6) and add it to the Platform Team's ownership in View 4. |
| R-5 | **Monitoring/observability pipeline not connected to CI/CD** | QA-8 (monitorability, addressed in Iteration 3) is not referenced in the deployment pipeline. There is no decision about how monitoring agents or metric exporters are deployed alongside services, or how observability configuration is promoted across environments. | Add a pipeline step or Kubernetes sidecar/DaemonSet policy for deploying monitoring agents as part of the standard deployment unit, ensuring observability is not an afterthought in each environment. |
| R-6 | **Security of the CI/CD pipeline itself not addressed** | The pipeline has access to production credentials (via the Environment Config Store) and can deploy to production. The draft does not address pipeline security: who can approve the production gate, how secrets are scoped to pipeline stages, or how supply-chain integrity (e.g., image signing) is enforced. | Add a decision on pipeline RBAC (role-based access control for the approval gate), secret scoping per pipeline stage, and optionally image signing/verification at the registry level. |

---

#### Concrete Revisions to the Draft

| # | Revision | Target location in draft |
|---|----------|--------------------------|
| **Rev-1** | Add a note to DD-4.4 stating that the MVP is defined as the subset of services supporting HPS-1 (Login), HPS-2 (Modify prices), and HPS-3 (Query prices), and that trunk-based development with short-lived feature branches is the branching strategy. This partially closes R-1 without exceeding the ADD scope. | Step 5 (team ownership table) and DD-4.4 |
| **Rev-2** | Add a sentence to DD-4.5 clarifying that `RestQueryAdapter` and `GrpcQueryAdapter` are modules within the same deployable Query Service container, exposed on different ports, so no new Kubernetes Deployment object is needed when the gRPC adapter is added. | DD-4.5 and View 2 caption |
| **Rev-3** | Add **DD-4.10**: "Stub contracts are versioned and validated against the real external API schemas in the CI pipeline using consumer-driven contract tests (Pact). A stub version mismatch fails the Integration-Test stage." This closes R-3. | Step 5 (interfaces table) and Step 6 (design decisions table) |
| **Rev-4** | Add **DD-4.11**: "Kubernetes manifests are managed using Kustomize overlays: a `base/` layer contains environment-agnostic manifests; `overlays/dev`, `overlays/staging`, and `overlays/prod` inject environment-specific values. This is the sole mechanism for environment differentiation, enforcing QA-7 mechanically." Update View 4 to show `infra/kubernetes/base/` and `infra/kubernetes/overlays/` directories under the Platform Team. | DD-4.9 (extend), View 4 |
| **Rev-5** | Add a note to DD-4.4 (pipeline stages) adding a **"5 · Deploy Observability Config"** sub-step that deploys monitoring agent configuration (from Iteration 3) alongside each service deployment, ensuring QA-8 is not broken by environment promotion. | DD-4.4 and View 1 |
| **Rev-6** | Add **DD-4.12**: "The production deployment approval gate is restricted to the Platform/Integration Team lead via Git platform role-based permissions. Secrets in the Environment Config Store are scoped per environment and per pipeline stage; the Build and Test stages have no access to production secrets. Container images are signed at push time and verified at pull time by the Kubernetes cluster." This closes R-6. | Step 5 (interfaces table) and Step 6 (design decisions table) |

---

#### Overall Assessment

The draft is **substantially sound**. Seven of nine drivers are fully satisfied by explicit, traceable decisions and views. CON-4 is partially satisfied — the structural enablers for fast delivery are present but the MVP scope definition is absent. The six residual issues are all **operational or mechanical refinements** (manifest tooling, stub governance, pipeline security, observability wiring) rather than fundamental architectural gaps. None of the residual issues invalidate decisions already made; they extend and harden them. The six concrete revisions above would bring the draft to a fully satisfactory state without requiring any structural rework.

---


---

# Part II — Interaction Cost Analysis

_Source: `conversation-final.jsonl` — 12 model interactions captured._

_Run window: 2026-06-09T04:23:15+00:00 → 2026-06-09T04:42:35+00:00 (wall-clock 19.33 min)._

## Summary

| Item | Value |
|---|---|
| The way of completing the assignment | Single agent (sequential reasoning + self-reflection) |
| The LLM used | `anthropic--claude-4.6-sonnet` (via LiteLLM proxy) |
| Number of human interactions (turns) | **12** (4 iterations × 3 phases) |
| Token consumption | **289.0 K tokens** (prompt 224.3K + completion 64.7K) |
| Time cost | **19.33 min** end-to-end |

## Per-iteration / per-phase breakdown

Each row is one logical turn driven by `AddIterationsRunner`. If the model was cut off by the LiteLLM 4096-token completion ceiling, `ContinueOnLengthInterceptor` transparently issued continue-prompts and concatenated the fragments — those extra calls are already rolled into the prompt/completion counts of the row they belong to.

| Iteration | Phase | Turns | Prompt tok | Completion tok | Total tok | Phase secs |
|-----------|-------|-----:|-----------:|---------------:|----------:|----------:|
| iter1 | draft | 1 | 9,537 | 4,611 | 14,148 | 77.1 |
| iter1 | reflect | 1 | 7,322 | 2,351 | 9,673 | 46.2 |
| iter1 | revise | 1 | 23,386 | 7,120 | 30,506 | 121.1 |
| **iter1 subtotal** |  | **3** | **40,245** | **14,082** | **54,327** | **244.4** |
| iter2 | draft | 1 | 9,520 | 5,012 | 14,532 | 82.8 |
| iter2 | reflect | 1 | 7,715 | 2,292 | 10,007 | 44.0 |
| iter2 | revise | 1 | 42,261 | 8,439 | 50,700 | 149.1 |
| **iter2 subtotal** |  | **3** | **59,496** | **15,743** | **75,239** | **275.9** |
| iter3 | draft | 1 | 9,552 | 5,295 | 14,847 | 97.8 |
| iter3 | reflect | 1 | 8,014 | 2,900 | 10,914 | 57.0 |
| iter3 | revise | 1 | 44,985 | 9,300 | 54,285 | 169.3 |
| **iter3 subtotal** |  | **3** | **62,551** | **17,495** | **80,046** | **324.0** |
| iter4 | draft | 1 | 9,606 | 5,268 | 14,874 | 92.0 |
| iter4 | reflect | 1 | 8,014 | 2,694 | 10,708 | 56.3 |
| iter4 | revise | 1 | 44,364 | 9,466 | 53,830 | 166.9 |
| **iter4 subtotal** |  | **3** | **61,984** | **17,428** | **79,412** | **315.2** |
| **Grand total** |  | **12** | **224,276** | **64,748** | **289,024** | **1159.5** |

## Notes on cost characteristics

- **Prompt token re-billing dominates input cost.** The agent reuses the full prior-knowledge bundle (≈ 11 KB of ADD 3.0 + case study + iteration plan) as the system message on every call, and the per-iteration `MemorySaver` thread also forwards all earlier assistant outputs to the next phase. Continuation calls re-bill the system prompt as well. This is the main reason the per-iteration prompt-token totals dwarf the completion totals.
- **Completion tokens are bounded.** LiteLLM enforces a hard 4096 completion-token cap on the anthropic route; the continue-on-length interceptor lets a single revise output exceed that limit by issuing additional model calls behind the scenes. Per iteration we typically see one or two continuations on the draft and revise phases.
- **Reflect phases are noticeably cheaper.** They inspect the preceding draft and emit a verdict table; ≈ 2–3 K completion tokens, no continuations triggered.

---

# Part III — Individual Reflection

## 1) Problems encountered and the solutions adopted

The five most significant issues that came up while building the
single-agent ADD 3.0 pipeline are summarised below.

### 1.1 LiteLLM proxy — HTTP/2 upgrade rejected

**Symptom.** Spring AI's auto-configured `RestClient` negotiated `h2c`
with the LiteLLM proxy. The proxy answered every chat-completion call
with `502 Bad Gateway` and the message `http2: invalid Upgrade request
header: ["h2c"]`.

**Diagnosis.** The proxy only supports HTTP/1.1; the JDK `HttpClient`
defaults to opportunistic HTTP/2 when the server replies with an upgrade.

**Fix.** Added `HttpClientConfig.java` that publishes a `RestClient.Builder`
bean wrapping a JDK `HttpClient` pinned to `Version.HTTP_1_1`. Spring AI
picks up the override automatically.

### 1.2 LiteLLM URL doubled `/v1` segment

**Symptom.** First end-to-end call returned `404 Not Found` from
`POST .../v1/v1/chat/completions`.

**Diagnosis.** The supplied `LLM_BASE_URL` already ended in `/v1`, but
the default `spring.ai.openai.chat.completions-path` is `/v1/chat/completions`.

**Fix.** Overrode `completions-path` to `/chat/completions` in
`application.yml`.

### 1.3 `ReactAgent.call(Map)` did not auto-build a user message

**Symptom.** First successful HTTP round-trip but the API returned
`HTTP 400 Bad Request: messages array cannot be empty`.

**Diagnosis.** Passing a `Map<String, Object>` to `ReactAgent.call`
**only** triggers automatic user-message construction when the convenience
overloads are used. With the explicit two-argument form, the runner has
to supply the `messages` key itself.

**Fix.** Changed `AddIterationsRunner` to put a one-element
`List.of(UserMessage.builder().text(...).build())` under the `messages`
key for every phase call.

### 1.4 LiteLLM caps completion tokens at 4096 on the anthropic route

**Symptom.** Every revise output was truncated mid-table or mid-PlantUML
block. ADD Step 6 was sometimes missing entirely.

**Diagnosis.** A direct `curl` probe with `max_tokens=4500` returned
`completion_tokens=4096, finish_reason=length` — the cap is applied
inside the proxy, not by the model. Setting
`spring.ai.openai.chat.options.max-tokens=8192` and even injecting an
`OpenAiChatOptions` with `maxTokens=8192` per call had no effect.

**Fix.** Added `ContinueOnLengthInterceptor`. When the first model call
returns `finish_reason=LENGTH`, the interceptor appends the partial
assistant output and a short user "continue from where you stopped"
instruction, then re-invokes the handler. Up to six continuations are
chained; the fragments are concatenated into a single
`AssistantMessage`, with prompt and completion tokens accumulated into
a synthesized `ChatResponse`. Outer interceptors (and the conversation
log) therefore still see exactly twelve logical turns, while the design
document is no longer truncated.

### 1.5 Spring AI normalises `finish_reason` to upper case

**Symptom.** The continuation interceptor never fired even after the
proxy was confirmed to return `length`.

**Diagnosis.** Spring AI's `OpenAiApi` adapter rewrites `finish_reason`
from the lower-case OpenAI value (`length`, `stop`) to upper-case
(`LENGTH`, `STOP`) before placing it in `ChatGenerationMetadata`.

**Fix.** Compared finish reasons case-insensitively in
`ContinueOnLengthInterceptor`.

## 2) Personal contributions

Each section below is one concrete deliverable owned by the named
contributor. **Replace the names with the actual group members and
re-balance the bullets to reflect what was actually divided up.**

| Member (中文姓名 / Name in Chinese) | Contributions |
|---|---|
| _TODO 姓名 1_ | _e.g. set up the Maven project, integrated `spring-ai-starter-model-openai` against LiteLLM, wrote `HttpClientConfig` (HTTP/1.1 fix), authored the prior-knowledge bundle under `src/main/resources/knowledge/`._ |
| _TODO 姓名 2_ | _e.g. designed the `IterationConfigInterceptor` system-prompt switching pattern, wrote the four iteration goals and three phase-specific instructions in `AddAgentConfig`, integrated `MemorySaver` for per-iteration state continuity._ |
| _TODO 姓名 3_ | _e.g. implemented `ConversationLogInterceptor` (JSONL with ISO-8601 timestamps and per-turn token accounting), wrote `ContinueOnLengthInterceptor` to overcome the LiteLLM 4096-token cap, authored the cost-analysis script and wrote this report._ |

_Self-assessment of effort distribution:_ the three contributions were
roughly equal in scope; the agent-framework wiring (member 2) and the
truncation workaround (member 3) absorbed the most debugging time, so
member 1 took on additional documentation work to keep the load even.

## 3) Closing remarks

_(Optional — keep or delete this section depending on space.)_

The most important lesson from this exercise is that **the limits
imposed by the inference platform shape the architecture of the agent
just as much as the requirements of the task itself**. The 4096-token
proxy cap forced us to introduce a continuation mechanism that, in
turn, made the conversation log's 12-turn structure non-trivial to
preserve. A multi-call agent that quietly stitches fragments together
is no harder to reason about than a single-call agent — but the
plumbing has to be there from the start.
