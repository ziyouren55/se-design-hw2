# Case Study — Hotel Pricing System (HPS)

## Design Purpose

This project can be regarded as greenfield development because it involves the
complete replacement of an existing system. The purpose of the design activity
is to make initial decisions to support building the system from scratch.

## Primary Functional Requirements (Use Cases)

| ID    | Use case        | Description |
|-------|-----------------|-------------|
| HPS-1 | Login           | A user (business user or administrator) provides credentials in the login window. The system validates them via the user identity service; if validation succeeds, access is granted. After login, the user can only query and modify hotels they are authorized to manage. |
| HPS-2 | Modify prices   | The user selects a specific hotel they are authorized to modify, and selects the dates whose base price or fixed price they want to change. All rate prices computed from the base price are recomputed at this time. The system allows simulating a price change before applying it. After the change is applied, prices are pushed to the channel management system and made available to external systems for query. |
| HPS-3 | Query prices    | A user or external system queries the price of a specified hotel, via the UI or a query API. |
| HPS-4 | Manage hotels   | An administrator adds, alters, or modifies hotel information. This includes editing hotel tax rates, available rates, and room types. |
| HPS-5 | Manage rates    | An administrator adds, alters, or modifies rates. This includes defining the business rules used to compute the different rates. |
| HPS-6 | Manage users    | An administrator modifies the permissions of a given user. |

## Quality Attribute Scenarios

| ID    | Quality attribute | Scenario | Use case | Importance | Difficulty |
|-------|-------------------|----------|----------|------------|------------|
| QA-1  | Performance       | During normal operation, the base price of a given hotel and date changes; the prices for all rates and room types of that hotel are published (available for query) within 100 ms. | HPS-2 | High | High |
| QA-2  | Reliability       | A user performs multiple price modifications on a hotel; 100% of the price changes are successfully published (available for query) and also received by the channel management system. | HPS-2 | High | High |
| QA-3  | Availability      | Outside maintenance windows, the price-query uptime SLA must be at least 99.9%. | All   | High | High |
| QA-4  | Scalability       | The system supports at least 100,000 price queries per day via API initially, and must be able to handle up to 1,000,000 queries with no more than 20% average latency degradation. | HPS-3 | High | High |
| QA-5  | Security          | Users log in via the front-end. Credentials are validated by the user identity service; after login, users only see the functions they are authorized to use. | All   | High | Medium |
| QA-6  | Modifiability     | Add a new price-query endpoint using a protocol other than REST (for example gRPC). Adding the new endpoint must not require modifications to the system's core components. | All   | Medium | Medium |
| QA-7  | Deployability     | As part of the development process, the application is migrated between different non-production environments. No code modifications are required. | All   | Medium | Medium |
| QA-8  | Monitorability    | A system operator wants to measure the performance and reliability of price publication during runtime. The system provides a mechanism so that 100% of these metrics can be collected on demand. | HPS-2 | Medium | Medium |
| QA-9  | Testability       | The system and its elements support 100% integration testing independently of external systems. | All   | Medium | Medium |

## Architectural Concerns

| ID    | Concern |
|-------|---------|
| CRN-1 | Establish the overall initial system structure. |
| CRN-2 | Leverage the team's knowledge of Java technologies, the Angular framework and Kafka. |
| CRN-3 | Allocate work across the development team members. |
| CRN-4 | Avoid introducing technical debt. |
| CRN-5 | Establish a continuous deployment infrastructure. |

## Constraints

| ID    | Constraint |
|-------|------------|
| CON-1 | Users must interact with the system through a web browser, supporting different platforms (Windows, OSX, Linux) and different devices. |
| CON-2 | Users are managed via the cloud provider's identity service, and resources are hosted in the cloud. |
| CON-3 | Code must be hosted on the proprietary Git platform already used by other projects in the company. |
| CON-4 | The initial version of the system must be delivered within 6 months, but the initial MVP must be demonstrated to internal stakeholders within at most 2 months. |
| CON-5 | The initial system must interact with existing systems via REST APIs, but later may need to support other protocols. |
| CON-6 | The system design should prefer a cloud-native approach. |
