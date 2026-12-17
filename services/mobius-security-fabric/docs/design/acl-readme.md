# Mobius Access Control Layer (ACL) - Design Document

## 1. Introduction
The Mobius Access Control Layer (ACL) is a security framework designed to manage and regulate access to various resources (also called "Constructs" or "Nodes") within a system. In simple terms, it acts as a security guard, making sure that only authorized users or processes can access specific data and perform certain actions.

## 2. Access Control Model & Managed Access Lists
The system operates on a hybrid access control model leveraging advanced relationships:

- **The Hybrid RBAC + ReBAC Model:** 
  The system elegantly combines **Role-Based Access Control (RBAC)** for coarse-grained permissions with **Relationship-Based Access Control (ReBAC)** via **Authzed/SpiceDB** for fine-grained, dynamic permissions.
  
  - **RBAC (The Global View):** Users are assigned broad roles within a namespace (like a Tenant or Organization). For example, a user might have a `VIEWER` role across an entire tenant, automatically giving them `READ` access to baseline resources without needing individual approvals.
  - **ReBAC (The Graph View - SpiceDB):** The system uses a strict SpiceDB schema (`spicedb-schema.zed`) where every system construct (e.g., `dataverse`, `workflow`, `cohorts`) defines specific relations (`gread`, `gwrite`, `gexecute`, etc.) that directly map to permissions (`read`, `write`, `execute`). 
  - **Cross-Tenant Collaboration (B2B):** A powerful feature of this schema is that the subjects in these relations are explicitly bound to either a `tenant_user` (a specific individual) OR an entire `tenant` (an organization). This elegantly handles cross-tenant permissions. For instance, Tenant A can share a `dataverse` by simply granting a `gread` relation to `tenant:TenantB` instead of a user. Instantly, the graph resolves this so that authorized users within Tenant B can read Tenant A's asset!
  - **ABAC Caveats:** The schema also implements `generic_abac` caveats. This means an authorization check can dynamically evaluate context-based attributes (e.g., matching a provided map of attributes against an expected map) before granting the relation.

  **How they work together (An Example based on the current Schema):**
  Imagine a `tenant_user` named **Alice** who wants to edit a data asset inside a `dataverse`. 
  1. **RBAC Evaluation:** The system first checks if Alice has a broad global role (like an Admin) that allows her to `WRITE` across the entire tenant space. If she only holds a `VIEWER` role, the traditional RBAC check fails.
  2. **ReBAC Evaluation (SpiceDB):** The system then queries the SpiceDB graph. It checks the specific `dataverse` resource to see if Alice possesses the `gwrite` relation. 
  3. **Graph Resolution:** If Alice was specifically granted write access to this exact dataverse, a direct relationship exists: `tenant_user:Alice` -> *has gwrite relation on* -> `dataverse:Asset123`. SpiceDB evaluates `permission write = gwrite` defined in the schema and validates the link.
  4. **Caveat (ABAC) Execution:** Because the schema defines `relation gwrite: tenant_user with generic_abac`, SpiceDB will additionally verify if the runtime context matches the required attributes (e.g., validating contextual metadata).
  5. **Access is Granted!** The hybrid model ensures global policies apply efficiently (RBAC), fine-grained node-level access is strictly enforced via graph relations (ReBAC), and dynamic contexts are evaluated instantly (ABAC).
  
- **Types of Access Managed:** 
  The framework primarily governs the following types of access requests across all nodes:
  - **READ:** Viewing the data or structure of a resource.
  - **WRITE:** Modifying, updating, or deleting a resource.
  - **EXECUTE:** Running processes, workflows, or pipelines associated with a resource.
  - **APPROVAL:** Granting administrative or workflow approval capabilities over a resource.
  - **DECRYPT:** Permitting decryption of sensitive data/resources.
  - **VAULT_READ:** Authorizing read operations for secure vault secrets.
  - **VAULT_WRITE:** Authorizing write/update operations for secure vault secrets.

## 3. System Architecture
The ACL system is divided into three main components, each serving a specific purpose. Think of it like a restaurant where `acl-lib` is the recipe book, `acl-layer` is the kitchen, and `acl-web` is the waiter taking orders from customers.

### 3.1. `mobius-acl-lib` (The Shared Library)
This is the foundational library containing shared definitions, models, Data Transfer Objects (DTOs), exceptions, and utility classes. 
- **Role:** It acts as the "vocabulary" shared across the entire ACL system so that all components speak the same language. It contains no core business logic but ensures data consistency.

### 3.2. `mobius-acl-layer` (The Core Service Layer)
This is the "engine" of the application. It handles the heavy lifting, business logic, and communication with databases (TiDB, MySQL, PostgreSQL) and third-party systems like Kafka and SpiceDB.
- **Role:** Processes requests, enforces security rules, validates permissions, and interacts with the databases to fetch or store data.

### 3.3. `mobius-acl-web` (The Web/API Layer)
This is the entry point for the outside world. It exposes RESTful APIs (endpoints) that other applications or user interfaces can call to interact with the ACL system. 
- **Role:** Receives incoming HTTP requests, routes them to the appropriate services in the `acl-layer`, and returns responses to the user.

## 4. Functionality of APIs (v1)
The system exposes several `/v1` APIs to manage permissions, accessibility, relationships between nodes, and schemas. Below is a novice-friendly explanation of what each API does.

### 4.1. Accessibility APIs (`/v1/accessibility`)
These APIs handle the process of a user requesting access to a specific resource, and the resource owner approving or rejecting that request.

- **Request Access** (`POST /v1/accessibility/requests`): Imagine you want to read a private document. You use this API to send a request to the document's owner asking for "read" access.
- **Check Request Status** (`GET /v1/accessibility/requests/{accessRequestId}`): You can use this API to check if your request is still pending, approved, or rejected.
- **Respond to Request** (`GET /v1/accessibility/respond/{accessRequestId}/{operation}`): The owner of the document uses this API to approve or reject the access request you sent.

### 4.2. Node Permission APIs (`/v1/node-permission` & `/v1/constructs`)
These APIs allow administrators or owners to directly grant, revoke, or check permissions for users on specific resources (nodes).

- **Grant Permission** (`POST /v1/node-permission/grant`): Used to explicitly give someone access (e.g., read, write) to a resource.
- **Revoke Permission** (`POST /v1/node-permission/revoke`): Used to take away someone's access to a resource.
- **Bulk Grant/Revoke** (`POST /v1/node-permission/grant/bulk`, `POST /v1/node-permission/revoke/bulk`, `POST /v1/node-permission/grant-revoke/bulk`): Same as above, but allows you to grant or revoke permissions for many resources or users all at once to save time.
- **Check Permissions in Bulk** (`POST /v1/bulk-validation`): Verifies if a user has the necessary permissions across multiple resources in a single check.
- **Get Permissions** (`GET /v1/node-permission` & `POST /v1/node-permission/latest`): Retrieves the list of permissions currently assigned to a specific resource, so you can see exactly who has access to it.
- **Get All Constructs** (`POST /v1/constructs`): Fetches a paginated list of all resources (constructs) based on a specific universe or domain.

### 4.3. Node Relation APIs (`/v1/node-relation`)
In complex systems, resources are often related to each other (e.g., a "File" belongs to a "Folder", and a "Folder" belongs to a "Tenant"). These APIs manage those relationships.

- **Create Relation** (`POST /v1/node-relation` & `POST /v1/node-relation/bulk`): Establishes a link between two resources. For example, linking a new user to a specific organization.
- **Get Relations** (`GET /v1/node-relation`): Fetches all the relationships a specific resource has with other resources.
- **Delete Relation** (`DELETE /v1/node-relation/detach/all-version` & `DELETE /v1/node-relation/detach-bulk`): Severs the link between resources. If a user leaves an organization, this API removes their connection to it.

### 4.4. Schema APIs (`/v1/schemas`)
Schemas define the structural rules or templates for permissions and relationships in the system.

- **Create Schema** (`POST /v1/schemas/create`): Defines a new template or structure for how permissions should be handled.
- **Read Schema** (`POST /v1/schemas/read`): Retrieves the existing structural rules.

## 5. Security Design Flow
The ACL system relies on a robust security flow to ensure that only authenticated and authorized users can modify or view resources.

```mermaid
sequenceDiagram
    participant Client
    participant WebLayer as mobius-acl-web (API)
    participant CoreLayer as mobius-acl-layer (Service)
    participant Auth as Auth System / SpiceDB
    participant Database as Database (TiDB / MySQL)

    Client->>WebLayer: 1. Send API Request (Bearer Token)
    WebLayer->>CoreLayer: 2. Route Request & Extract Token
    CoreLayer->>Auth: 3. Validate Token & Check Permissions
    alt Unauthorized / Invalid
        Auth-->>CoreLayer: 4a. Access Denied
        CoreLayer-->>WebLayer: 5a. Throw 401/403 Exception
        WebLayer-->>Client: 6a. Error Response
    else Authorized
        Auth-->>CoreLayer: 4b. Access Granted
        CoreLayer->>Database: 5b. Read / Write Resource Data
        Database-->>CoreLayer: 6b. Return Data
        CoreLayer-->>WebLayer: 7b. Business Logic Complete
        WebLayer-->>Client: 8b. Success Response (200/201)
    end
```

### Security Steps Breakdown
1. **Authentication:** The client sends an HTTP request with a bearer token.
2. **Delegation:** `mobius-acl-web` receives the request and passes the payload and identity details to `mobius-acl-layer`.
3. **Authorization (SpiceDB/Authzed):** The core layer validates if the requester has the required relationship (e.g., owner, editor) over the requested node via ReBAC checks.
4. **Data Operations:** Once authorized, the system executes the requested operation in the primary database (TiDB/MySQL).

## 6. System Architecture Diagram

```mermaid
graph TD
    Client[Client Applications] -->|HTTP REST| Web[mobius-acl-web]
    
    subgraph Mobius ACL System
        Web -->|Method Calls| Layer[mobius-acl-layer]
        Layer -->|Uses| Lib[mobius-acl-lib]
        Web -.->|Uses| Lib
    end
    
    subgraph Data & Infra
        Layer -->|JPA/JDBC| DB[(TiDB / MySQL / PostgreSQL)]
        Layer -->|gRPC| SpiceDB[Authzed / SpiceDB]
        Layer -->|Publish/Subscribe| Kafka[Apache Kafka]
        Layer -->|Cache| Redis[(Redis)]
    end
```
- **Client**: External services or frontends interacting with the ACL.
- **mobius-acl-web**: Controllers defining the API endpoints and routing requests.
- **mobius-acl-layer**: The core engine handling data fetching, validation, and talking to external services.
- **mobius-acl-lib**: Shared language (DTOs, exceptions) used by both Web and Layer.
- **Infrastructure**: The persistence layer, message brokers (Kafka), and authorization backends (Authzed/SpiceDB).

## Summary
In short, **mobius-acl-lib** holds the common definitions, **mobius-acl-layer** contains the complex business logic and database interactions, and **mobius-acl-web** provides the user-facing `/v1` APIs. These APIs allow users to request access, owners to grant or revoke access, and administrators to define how different resources relate to one another securely using a modern ReBAC approach backed by SpiceDB.
