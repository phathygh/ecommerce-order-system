# E-Commerce Order System — Assignment Plan

## Context
Student assignment requiring RabbitMQ, Docker, Kubernetes, and CRUD. Building a 3-service e-commerce backend where buying a product triggers async order creation and inventory updates. Stack: Java 17 + Spring Boot 3, PostgreSQL, RabbitMQ, Docker, Kubernetes, plain HTML/JS frontend.

---

## Project Structure

```
ecommerce-order-system/
├── product-service/        # CRUD + publishes to RabbitMQ
│   ├── src/main/java/com/example/product/
│   │   ├── controller/ProductController.java
│   │   ├── model/Product.java
│   │   ├── repository/ProductRepository.java
│   │   ├── service/ProductService.java
│   │   └── messaging/OrderPublisher.java
│   ├── src/main/resources/application.yml
│   ├── Dockerfile
│   └── pom.xml
├── order-service/          # Consumes purchase events, exposes order CRUD
│   ├── src/main/java/com/example/order/
│   │   ├── controller/OrderController.java
│   │   ├── model/Order.java
│   │   ├── repository/OrderRepository.java
│   │   ├── service/OrderService.java
│   │   └── messaging/
│   │       ├── PurchaseRequestedListener.java
│   │       └── OrderCreatedPublisher.java
│   ├── src/main/resources/application.yml
│   ├── Dockerfile
│   └── pom.xml
├── inventory-service/      # Consumes order events, decrements stock
│   ├── src/main/java/com/example/inventory/
│   │   ├── model/InventoryLog.java
│   │   ├── repository/InventoryLogRepository.java
│   │   ├── service/InventoryService.java
│   │   └── messaging/OrderCreatedListener.java
│   ├── src/main/resources/application.yml
│   ├── Dockerfile
│   └── pom.xml
├── frontend/               # Plain HTML/JS served by nginx
│   ├── index.html
│   ├── app.js
│   └── style.css
├── docker-compose.yml
├── init-db.sql             # Creates product_db, order_db, inventory_db
└── k8s/
    ├── namespace.yaml
    ├── configmap.yaml
    ├── secrets.yaml
    ├── postgres/           # pvc + deployment + service
    ├── rabbitmq/           # deployment + service
    ├── product-service/    # deployment + service
    ├── order-service/      # deployment + service
    ├── inventory-service/  # deployment (no service needed)
    └── frontend/           # deployment + NodePort service
```

---

## Key Dependencies (pom.xml — all services)

```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>3.2.5</version>
</parent>

<!-- spring-boot-starter-web        (skip for inventory-service) -->
<!-- spring-boot-starter-data-jpa   -->
<!-- postgresql                     runtime -->
<!-- spring-boot-starter-amqp       -->
<!-- spring-boot-starter-validation -->
<!-- lombok                         optional -->
```

---

## RabbitMQ Config

- Exchange: `ecommerce.exchange` (topic type)
- Queue `purchase.requested` — Product Service publishes, Order Service consumes
- Queue `order.created` — Order Service publishes, Inventory Service consumes
- Message converter: `Jackson2JsonMessageConverter` — set on both `@Bean` and `RabbitTemplate`

Message DTOs (use Java records):
```java
record PurchaseRequestedMessage(Long productId, int quantity) {}
record OrderCreatedMessage(Long orderId, Long productId, int quantity) {}
```

---

## Database Schema

One PostgreSQL instance, three databases (`init-db.sql` creates them on first start).

**product_db**
```sql
CREATE TABLE product (id BIGSERIAL PRIMARY KEY, name VARCHAR(255) NOT NULL,
  description TEXT, price NUMERIC(10,2) NOT NULL, stock INT NOT NULL DEFAULT 0);
```

**order_db**
```sql
CREATE TABLE orders (id BIGSERIAL PRIMARY KEY, product_id BIGINT NOT NULL,
  quantity INT NOT NULL, status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT NOW());
-- Note: table name is "orders" not "order" — "order" is reserved SQL keyword
-- Add @Table(name = "orders") on the entity class
```

**inventory_db**
```sql
CREATE TABLE inventory_log (id BIGSERIAL PRIMARY KEY, order_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL, quantity INT NOT NULL,
  processed_at TIMESTAMP NOT NULL DEFAULT NOW());
```

Stock decrement: Inventory Service calls `PUT /products/{id}` on Product Service via `RestTemplate`. Uses `inventory_db` only for audit log.

---

## Docker

**Dockerfile pattern (same for all 3 services):**
```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**docker-compose.yml services:** postgres, rabbitmq, product-service (port 8081), order-service (port 8082), inventory-service, frontend/nginx (port 3000).

Pass config via environment variables: `SPRING_DATASOURCE_URL`, `SPRING_RABBITMQ_HOST`, `PRODUCT_SERVICE_URL`.

---

## Kubernetes Manifests

| File | Purpose |
|------|---------|
| namespace.yaml | `ecommerce` namespace |
| secrets.yaml | DB + RabbitMQ credentials (base64) |
| configmap.yaml | Hosts, URLs, DB names |
| postgres/postgres-pvc.yaml | 1Gi PVC for data persistence |
| postgres/postgres-deployment.yaml | 1 replica, mounts PVC |
| postgres/postgres-service.yaml | ClusterIP port 5432 |
| rabbitmq/rabbitmq-deployment.yaml | 1 replica, ports 5672+15672 |
| rabbitmq/rabbitmq-service.yaml | ClusterIP port 5672 |
| product-service/product-deployment.yaml | envFrom ConfigMap + Secret, readiness probe GET /products |
| product-service/product-service.yaml | ClusterIP port 8080 |
| order-service/ | Same pattern as product-service |
| inventory-service/inventory-deployment.yaml | No service needed (background consumer) |
| frontend/frontend-deployment.yaml | nginx:alpine serving static files |
| frontend/frontend-service.yaml | NodePort (Minikube) or LoadBalancer (cloud) |

---

## Frontend

Plain HTML + vanilla JS. No build tools. Served by nginx.

- `GET /products` from product-service — render product cards with Buy button
- `POST /products/{id}/buy` — triggers buy flow
- `GET /orders` from order-service — render orders table

Add `@CrossOrigin(origins = "*")` on all `@RestController` classes to allow browser requests.

For Kubernetes: update API base URLs in `app.js` from `localhost:808x` to NodePort/LoadBalancer IP.

---

## Build Order

**Phase 1 — Local (docker-compose):**
1. `docker-compose up -d postgres rabbitmq`
2. Verify 3 databases exist: `docker exec <postgres> psql -U postgres -c "\l"`
3. `docker-compose up --build`
4. Test Product CRUD with curl
5. `POST /products/{id}/buy` — check `GET /orders` shows new order
6. Check product stock decremented
7. Open `http://localhost:3000` — frontend works

**Phase 2 — Kubernetes (after docker-compose works):**
1. Build + push images to registry (or `eval $(minikube docker-env)` for local)
2. `kubectl apply -f k8s/namespace.yaml`
3. `kubectl apply -f k8s/secrets.yaml -f k8s/configmap.yaml`
4. `kubectl apply -f k8s/postgres/ -f k8s/rabbitmq/`
5. Wait for pods Ready: `kubectl get pods -n ecommerce -w`
6. `kubectl apply -f k8s/product-service/ -f k8s/order-service/ -f k8s/inventory-service/ -f k8s/frontend/`
7. `minikube service frontend-service -n ecommerce --url`

---

## Common Pitfalls

1. **`depends_on` doesn't wait for DB/RabbitMQ to be ready** — add Hikari `connection-timeout: 30000` and AMQP retry config in `application.yml`
2. **`order` is reserved SQL keyword** — entity needs `@Table(name = "orders")`
3. **Jackson2JsonMessageConverter must be set on both the `@Bean` and `RabbitTemplate`** — otherwise messages arrive as raw bytes
4. **CORS blocks frontend** — add `@CrossOrigin` or global `WebMvcConfigurer` CORS bean

---

## Verification

| Check | Command / Action | Expected |
|-------|-----------------|---------|
| Product CRUD | `curl -X POST /products` then `GET /products` | Product appears |
| Buy flow | `POST /products/{id}/buy` then `GET /orders` | Order with status PENDING |
| Stock decrement | `GET /products/{id}` after buy | stock - 1 |
| RabbitMQ queues | RabbitMQ UI http://localhost:15672 | Queues spike then drain |
| Inventory log | `docker-compose logs inventory-service` | Log line showing consumed message |
| Kubernetes pods | `kubectl get pods -n ecommerce` | All Running, no CrashLoopBackOff |

---

## Day-by-Day Plan

- **Day 1** — Product Service: entity, repo, controller, service. Test with curl. No messaging.
- **Day 2** — RabbitMQ + Order Service: add publisher to Product Service, implement listener + order CRUD. Test queue flow.
- **Day 3** — Inventory Service + docker-compose: wire everything, stock decrement via REST call.
- **Day 4** — Frontend: index.html + app.js. Test against localhost services.
- **Day 5** — Kubernetes: write all manifests, deploy to Minikube, verify.
