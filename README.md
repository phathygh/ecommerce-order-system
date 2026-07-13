# E-Commerce Order System

3-service e-commerce backend. Buying a product publishes a purchase event to RabbitMQ,
Order Service creates an order, Inventory Service consumes the order event and decrements stock.

Stack: Java 17 + Spring Boot 3, PostgreSQL, RabbitMQ, Docker, Kubernetes, plain HTML/JS frontend.

## Architecture

```
Frontend ─HTTP─> Product Service ─(purchase.requested)─> Order Service
                                                              │
                                                    (order.created)
                                                              ▼
                                                      Inventory Service ─PUT /products/{id}─> Product Service
```

- Exchange `ecommerce.exchange` (topic)
- Queue `purchase.requested`: Product publishes, Order consumes
- Queue `order.created`: Order publishes, Inventory consumes

## Services / ports (docker-compose)

| Service | Port |
|---------|------|
| product-service | 8081 |
| order-service | 8082 |
| inventory-service | (no external port) |
| frontend | 3000 |
| postgres | 5432 |
| rabbitmq | 5672 / 15672 (UI) |

## Run locally (docker-compose)

```bash
docker compose up --build
```

Then:
- Frontend: http://localhost:3000
- RabbitMQ UI: http://localhost:15672 (guest/guest)

### Test with curl

```bash
# Create product
curl -X POST http://localhost:8081/products \
  -H "Content-Type: application/json" \
  -d '{"name":"Keyboard","description":"Mechanical","price":99.90,"stock":10}'

# List products
curl http://localhost:8081/products

# Buy (async: publishes purchase.requested)
curl -X POST "http://localhost:8081/products/1/buy?quantity=1"

# Check order created
curl http://localhost:8082/orders

# Check stock decremented
curl http://localhost:8081/products/1
```

## Run on Kubernetes (Minikube)

```bash
# Point docker to Minikube, build images inside cluster
eval $(minikube docker-env)
docker build -t product-service:1.0.0 ./product-service
docker build -t order-service:1.0.0 ./order-service
docker build -t inventory-service:1.0.0 ./inventory-service
docker build -t frontend:1.0.0 ./frontend

kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/secrets.yaml -f k8s/configmap.yaml
kubectl apply -f k8s/postgres/ -f k8s/rabbitmq/
kubectl get pods -n ecommerce -w   # wait for Ready
kubectl apply -f k8s/product-service/ -f k8s/order-service/ -f k8s/inventory-service/ -f k8s/frontend/

minikube service frontend-service -n ecommerce --url
```

Note: for Kubernetes, update `PRODUCT_API` / `ORDER_API` in `frontend/app.js` to the
NodePort URLs before building the frontend image (browser calls the services directly).
```
