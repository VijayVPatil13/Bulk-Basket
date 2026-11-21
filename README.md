# Bulk Basket 🛒
### Residential Community Group-Buying & Automated Price-Negotiation Platform
Built strictly with **Java 21, Spring Boot 3.5.0, Spring Cloud 2025.0.0 (Northfields BOM), PostgreSQL, Redis, Docker Compose**, and a responsive **React (Vite + Tailwind CSS)** Frontend.

---

## 1. System Architecture & Microservices

```mermaid
flowchart TD
    subgraph Client["Frontend Presentation Layer (:5173)"]
        UI["React 18 + Vite + Tailwind CSS<br/>(Role-Adaptive Dashboards & 1-Click Demo Login)"]
    end

    subgraph Gateway["Edge & Routing Layer (:8080)"]
        APIGW["API Gateway (Spring Cloud Gateway)<br/>• Global CORS Configuration<br/>• JJWT GatewayFilter<br/>• Role Route Guard (ADMIN, RESIDENT, VENDOR)<br/>• Downstream Header Enrichment (X-User-*)"]
    end

    subgraph Discovery["Service Registry (:8761)"]
        EUREKA["Eureka Discovery Service<br/>(Netflix Eureka Registry)"]
    end

    subgraph Services["Core Business Microservices"]
        ID["identity-service (:8081)<br/>• Auth & JWT Issuance<br/>• BCrypt & User Directory"]
        ORD["order-service (:8082)<br/>• Grocery Catalog & Unit Pricing<br/>• Resident Basket Management<br/>• Demand Aggregation & SKU Manifest<br/>• Proportional Proration Engine"]
        NEG["negotiation-service (:8083)<br/>• Automated 3-Attempt Negotiation<br/>• Progressive Counter-Offers (25%, 50%, 75%)<br/>• Redis Distributed Lock Engine<br/>• Admin Escalation Fallback Handler"]
        FUL["fulfillment-payment-service (:8084)<br/>• Prorated Resident Invoicing<br/>• Community Delivery Dispatch<br/>• Payment Settlement & Auto-Completion"]
    end

    subgraph Data["Persistence & Caching Layer"]
        PG[("PostgreSQL 16 Multi-DB<br/>identity_db | order_db<br/>negotiation_db | payment_db")]
        REDIS[("Redis 7<br/>Distributed Locks: lock:window:{id}")]
    end

    UI -->|HTTP / REST| APIGW
    APIGW -->|lb://IDENTITY-SERVICE| ID
    APIGW -->|lb://ORDER-SERVICE| ORD
    APIGW -->|lb://NEGOTIATION-SERVICE| NEG
    APIGW -->|lb://FULFILLMENT-PAYMENT-SERVICE| FUL

    ID & ORD & NEG & FUL -.->|Register & Heartbeat| EUREKA
    APIGW -.->|Dynamic Service Lookup| EUREKA

    ORD -->|Feign: /api/negotiations/initialize| NEG
    NEG -->|Feign: /api/windows/{id}/status| ORD
    NEG -->|Feign: /api/fulfillment/{id}/generate-invoices| FUL
    FUL -->|Feign: /api/windows/{id}/prorated-shares| ORD
    FUL -->|Feign: /api/windows/{id}/status| ORD

    ID -->|JDBC| PG
    ORD -->|JDBC| PG
    NEG -->|JDBC| PG
    FUL -->|JDBC| PG
    NEG -->|Distributed Lock Key| REDIS
```

---

## 2. Core Business Workflow & State Machine

```mermaid
stateDiagram-v2
    [*] --> WINDOW_OPEN: Admin opens ordering window
    WINDOW_OPEN --> AGGREGATED_PENDING_VENDOR: Admin closes window & aggregates SKUs
    
    AGGREGATED_PENDING_VENDOR --> PRICE_LOCKED: Vendor quote <= Base Total (Immediate Match)
    AGGREGATED_PENDING_VENDOR --> NEGOTIATING: Vendor quote > Base Total (Spread Delta > 0)
    
    state NEGOTIATING {
        [*] --> Attempt_1: Base + 0.25 * Delta (Cap @ Max Margin)
        Attempt_1 --> Attempt_2: Vendor Rejects Attempt 1 (Base + 0.50 * Delta)
        Attempt_2 --> Attempt_3: Vendor Rejects Attempt 2 (Base + 0.75 * Delta)
    }
    
    Attempt_1 --> PRICE_LOCKED: Vendor Accepts Attempt 1
    Attempt_2 --> PRICE_LOCKED: Vendor Accepts Attempt 2
    Attempt_3 --> PRICE_LOCKED: Vendor Accepts Attempt 3
    Attempt_3 --> ADMIN_INTERVENTION_REQUIRED: Vendor Rejects Attempt 3
    
    ADMIN_INTERVENTION_REQUIRED --> PRICE_LOCKED: Admin enters binding final price
    
    PRICE_LOCKED --> OUT_FOR_DELIVERY: Vendor dispatches bulk shipment
    OUT_FOR_DELIVERY --> DELIVERED_PENDING_PAYMENT: Vendor confirms delivery
    DELIVERED_PENDING_PAYMENT --> COMPLETED: All resident prorated invoices paid
    COMPLETED --> [*]
```

### Proportional Share Proration Formula
$$\text{Resident Final Share} = \text{Resident Base Total} \times \left(\frac{P_{final}}{P_{base}}\right)$$

---

## 3. Microservices & Port Allocation

| Component | Port | Technology | Database / Cache | Responsibility |
| :--- | :---: | :--- | :--- | :--- |
| **`discovery-service`** | `8761` | Spring Cloud Netflix Eureka | In-Memory Registry | Service registration, heartbeat discovery, actuator health checks |
| **`api-gateway`** | `8080` | Spring Cloud Gateway, JJWT | — | Unified ingress, CORS, JJWT verification filter, RBAC, header forwarding (`X-User-*`) |
| **`identity-service`** | `8081` | Spring Boot, Spring Security | PostgreSQL (`identity_db`) | User authentication, registration, BCrypt password hashing, JWT claims issuance |
| **`order-service`** | `8082` | Spring Boot, Spring Data JPA, OpenFeign | PostgreSQL (`order_db`) | Catalog items, window lifecycle, resident basket CRUD, SKU aggregation, proration math |
| **`negotiation-service`**| `8083` | Spring Boot, Spring Data Redis, OpenFeign | PostgreSQL (`negotiation_db`) + Redis | 3-attempt automated counter-offer engine, Redis distributed locking, audit log, admin fallback |
| **`fulfillment-payment-service`** | `8084` | Spring Boot, Spring Data JPA, OpenFeign | PostgreSQL (`payment_db`) | Prorated invoice generation, delivery status dispatch, resident bill payment, auto-completion |
| **`frontend`** | `5173` / `5174` | React 18, Vite, Tailwind CSS, Lucide | Local Storage (JWT) | Tabbed Sign-In / Create Account UI, compact quick-fill demo buttons, role-adaptive dashboards |

---

## 4. Pre-Seeded Demo Credentials

All test accounts are automatically verified and seeded into the database upon boot via `CommandLineRunner`:

| Role | Name | Email | Password | Flat / Building | Quick-Fill Button |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`ADMIN`** | Building Admin | `admin@bulkbasket.com` | `Admin@123` | Flat ADMIN-01 • Palm Heights | **"Building Admin"** |
| **`RESIDENT`** | Alice Sharma | `resident1@bulkbasket.com` | `Resident@123` | Flat A-101 • Palm Heights | **"Resident 1 (A-101)"** |
| **`RESIDENT`** | Bob Patel | `resident2@bulkbasket.com` | `Resident@123` | Flat A-102 • Palm Heights | **"Resident 2 (A-102)"** |
| **`RESIDENT`** | Charlie Rao | `resident3@bulkbasket.com` | `Resident@123` | Flat B-201 • Palm Heights | **"Resident 3 (B-201)"** |
| **`VENDOR`** | FreshFarms Wholesale | `vendor@bulkbasket.com` | `Vendor@123` | City Central Market Hub | **"Vendor Partner"** |

---

## 5. Quick Start (Docker Compose)

### Prerequisites
- Docker Engine & Docker Compose (`docker-compose` v2+ or v5+)

### Single-Command Boot (Full Stack)
```bash
docker-compose up --build
```

### Selective Rebuild (Auth, Gateway & Frontend only)
```bash
docker-compose up -d --build frontend api-gateway identity-service
```

The system automatically initializes:
1. PostgreSQL creates `identity_db`, `order_db`, `negotiation_db`, and `payment_db` from `init-databases.sql`.
2. Redis starts on port `6379`.
3. `discovery-service` boots on port `8761` and waits for `/actuator/health` to report `UP`.
4. Domain microservices (`api-gateway`, `identity-service`, `order-service`, `negotiation-service`, `fulfillment-payment-service`) start deterministically after discovery and databases pass health checks.
5. The React frontend compiles via multi-stage Vite builder and serves via Nginx on `http://localhost:5173`.

### Access Points:
- **Web Application:** `http://localhost:5173`
- **API Gateway:** `http://localhost:8080`
- **Eureka Service Registry:** `http://localhost:8761`

---

## 6. End-to-End Walkthrough Scenario

### Step 1: Resident Participation (`WINDOW_OPEN`)
1. Click **"Resident 1 (A-101)"** on the top demo login bar.
2. Browse the grocery catalog and view existing items in **"My Basket"**.
3. Add additional items or adjust quantities (e.g. add extra Milk or Eggs). Notice the live baseline subtotal updates.
4. Switch to **"Resident 2 (A-102)"** and **"Resident 3 (B-201)"** to inspect their independent flats' baskets.

### Step 2: Admin Demand Aggregation (`AGGREGATED_PENDING_VENDOR`)
1. Click **"Building Admin"** on the top demo login bar.
2. Notice the **3 active resident participants** and the consolidated baseline total ($P_{base} = \$1,890.00$).
3. Click the purple button: **"Close & Aggregate Window"**.
4. The window status advances to `AGGREGATED_PENDING_VENDOR`, resident baskets lock from further editing, and the consolidated wholesale SKU manifest is generated.

### Step 3: Vendor Quote & 3-Attempt Negotiation (`NEGOTIATING`)
1. Click **"Vendor Partner"** on the top demo login bar.
2. The Vendor Dashboard displays the consolidated SKU manifest (total units required across all flats and baseline grand total).
3. Under **"Submit Wholesale Asking Price Quote"**, enter **`$2,100.00`** and click **"Submit Asking Quote"**.
4. Because $\$2,100.00 > \$1,890.00$, the automated negotiation engine activates:
   - **Spread:** $\Delta = \$2,100.00 - \$1,890.00 = \$210.00$
   - **Attempt 1 Counter-Offer:** $\$1,890.00 + (0.25 \times \$210.00) = \$1,942.50$
5. The Vendor can click **"Reject Offer"** to advance to Attempt 2:
   - **Attempt 2 Counter-Offer:** $\$1,890.00 + (0.50 \times \$210.00) = \$1,995.00$
6. The Vendor clicks **"Accept Offer"**:
   - The price locks immediately at **`$1,995.00`** (`PRICE_LOCKED`).
   - Alternatively, if the Vendor rejects Attempt 3, the window transitions to `ADMIN_INTERVENTION_REQUIRED` where the Admin enters a binding price in the Admin Dashboard with full audit visibility.

### Step 4: Proration & Delivery Dispatch (`OUT_FOR_DELIVERY`)
1. On the Vendor Dashboard, click **"Dispatch Bulk Order (Mark OUT_FOR_DELIVERY)"**.
2. When the shipment reaches the apartment complex, click **"Confirm Delivery (Mark DELIVERED)"**.
3. Status advances to `DELIVERED_PENDING_PAYMENT`.

### Step 5: Resident Settlement & Completion (`COMPLETED`)
1. Click **"Resident 1 (A-101)"** on the top demo login bar.
2. In the green **"Wholesale Price Locked"** card, notice the prorated share has been computed proportionally:
   $$\text{Final Share} = \text{Base Subtotal} \times \left(\frac{\$1,995.00}{\$1,890.00}\right)$$
3. Click **"Pay Prorated Bill Now"**. Payment completes instantly, generates reference `PAY-BB-...`, and displays the confirmed receipt.
4. Switch to Resident 2 and Resident 3 and click **"Pay Prorated Bill Now"** on both.
5. Once all resident invoices are settled, the system automatically transitions the window status to **`COMPLETED`**!
