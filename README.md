# 🛒 AI-Enhanced E-Commerce Platform

> **Spring Boot Microservices** + **Spring AI** + **Groq Cloud (Llama3-70B)** — A production-grade, cloud-native e-commerce platform with an intelligent AI shopping assistant powered entirely by a Groq Cloud LLM.

---

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────┐
│                         CLIENT (Web / Mobile)                        │
└───────────────────────────────┬─────────────────────────────────────┘
                                │ HTTP / SSE (streaming)
                ┌───────────────▼───────────────┐
                │         API GATEWAY :8080       │
                │   (Spring Cloud Gateway + JWT)  │
                │   Rate Limiting · Circuit Breaker│
                └──┬──┬──┬──┬──┬──┬──┬──┬──┬───┘
                   │  │  │  │  │  │  │  │  │
        ┌──────────┘  │  │  │  │  │  │  │  └──────────┐
        │             │  │  │  │  │  │  │              │
   ┌────▼────┐  ┌────▼▼┐ │  │  │ ┌▼──▼──┐  ┌─────────▼───┐
   │  User   │  │Product│ │  │  │ │ Cart │  │  Notification│
   │:8081    │  │:8082  │ │  │  │ │:8083 │  │  :8088       │
   └─────────┘  └───────┘ │  │  │ └──────┘  └─────────────┘
                     ┌────▼┐ │  │ ┌─────────┐ ┌───────────┐
                     │Order│ │  │ │Payment  │ │Inventory  │
                     │:8084│ │  │ │:8085    │ │:8087      │
                     └─────┘ │  │ └─────────┘ └───────────┘
                             │  │
                    ┌────────▼──▼──────────────────────────────┐
                    │          AI ASSISTANT SERVICE :8086        │
                    │                                            │
                    │  ┌──────────┐  ┌───────────┐  ┌────────┐ │
                    │  │Spring AI │  │ PgVector  │  │ Redis  │ │
                    │  │ChatClient│  │ RAG Store │  │ Cache  │ │
                    │  └────┬─────┘  └───────────┘  └────────┘ │
                    │       │                                    │
                    │  ┌────▼──────────────────────────────┐   │
                    │  │       OLLAMA :11434                │   │
                    │  │  llama3 · nomic-embed-text         │   │
                    │  └───────────────────────────────────┘   │
                    └────────────────────────────────────────────┘

                ┌─────────────────────────────────────────┐
                │          INFRASTRUCTURE                   │
                │  Eureka :8761  ·  Config :8888           │
                │  Kafka :9092   ·  PostgreSQL :5432        │
                │  Redis :6379   ·  Zipkin :9411            │
                │  Prometheus :9090  ·  Grafana :3000       │
                └─────────────────────────────────────────┘
```

---

## 🤖 AI Features (Spring AI + Ollama/Llama3)

| Feature | Endpoint | Description |
|---|---|---|
| **Chat Assistant** | `POST /api/v1/ai/chat` | Blocking chat with memory & RAG |
| **Streaming Chat** | `POST /api/v1/ai/chat/stream` | Real-time SSE token streaming |
| **Semantic Search** | `POST /api/v1/ai/search/semantic` | Vector similarity product search |
| **Recommendations** | `POST /api/v1/ai/recommendations` | LLM-personalized product recs |
| **Cart Analysis** | `POST /api/v1/ai/cart/analyze` | Upsell/cross-sell suggestions |
| **Sentiment Analysis** | `POST /api/v1/ai/sentiment/analyze` | Review sentiment with key aspects |
| **Batch Sentiment** | `POST /api/v1/ai/sentiment/batch` | Analyze multiple reviews |
| **Review Summary** | `POST /api/v1/ai/reviews/summarize` | Summarize product reviews |
| **Product Description** | `POST /api/v1/ai/content/description` | SEO-optimized AI descriptions |
| **Price Intelligence** | `POST /api/v1/ai/pricing/analyze` | Competitive pricing analysis |
| **Product Comparison** | `POST /api/v1/ai/products/compare` | AI-powered product comparison |
| **Product Indexing** | `POST /api/v1/ai/index/product` | Index product into vector store |

### How It Works

```
User Message
     │
     ▼
Spring AI ChatClient
     │
     ├── MessageChatMemoryAdvisor  ── remembers conversation per session
     │
     ├── QuestionAnswerAdvisor ──────── RAG: retrieves relevant product docs
     │                                  from PgVector store
     ▼
Ollama API (http://ollama:11434)
     │
     ▼
llama3 (Groq Cloud LLM — NO API keys, NO cloud, NO data leaving your infra)
     │
     ▼
AI Response → saved to DB → returned to user
```

---

## 📦 Microservices

| Service | Port | Database | Description |
|---|---|---|---|
| `service-registry` | 8761 | — | Eureka service discovery |
| `config-server` | 8888 | — | Centralized configuration |
| `api-gateway` | 8080 | — | Single entry point, JWT auth, rate limiting |
| `user-service` | 8081 | PostgreSQL | Registration, auth, profiles |
| `product-service` | 8082 | PostgreSQL + Redis | Catalog, search, caching |
| `cart-service` | 8083 | Redis | Session-based shopping cart |
| `order-service` | 8084 | PostgreSQL | Order lifecycle management |
| `payment-service` | 8085 | PostgreSQL | Payment processing & refunds |
| `ai-assistant-service` | 8086 | PostgreSQL + PgVector + Redis | All AI features |
| `inventory-service` | 8087 | PostgreSQL | Stock management & reservations |
| `notification-service` | 8088 | PostgreSQL | Event-driven email/push notifications |

---

## 🚀 Quick Start

### Prerequisites
- Docker 24+ & Docker Compose v2
- 16 GB RAM recommended (Llama3 needs ~8 GB)
- NVIDIA GPU optional (CPU inference works, slower)

### 1. Clone & Start

```bash
git clone <repo-url>
cd ai-ecommerce-platform

# Start everything (pulls Llama3 on first run — ~4 GB)
docker compose up -d

# Watch logs
docker compose logs -f ai-assistant-service ollama
```

### 2. Wait for Ollama models to download

```bash
# Check model pull progress
docker logs ollama-init -f
# Expected output: "Models ready!"
```

### 3. Verify all services are up

```bash
# Eureka dashboard
open http://localhost:8761

# API Gateway health
curl http://localhost:8080/actuator/health

# AI service health (shows model info)
curl http://localhost:8080/api/v1/ai/health
```

---

## 💬 API Examples

### Chat with AI Shopping Assistant
```bash
curl -X POST http://localhost:8080/api/v1/ai/chat \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-123",
    "message": "I am looking for a gaming laptop under $1500 with good battery life",
    "context": "product-listing-page"
  }'
```

### Streaming Chat (SSE)
```bash
curl -X POST http://localhost:8080/api/v1/ai/chat/stream \
  -H "Content-Type: application/json" \
  -H "Accept: text/event-stream" \
  -d '{
    "userId": "user-123",
    "message": "Compare the top 3 gaming laptops you know about"
  }'
```

### Semantic Product Search
```bash
curl -X POST http://localhost:8080/api/v1/ai/search/semantic \
  -H "Content-Type: application/json" \
  -d '{
    "query": "wireless earbuds with noise cancellation for gym workouts",
    "topK": 5,
    "maxPrice": 200.00
  }'
```

### AI Product Recommendations
```bash
curl -X POST http://localhost:8080/api/v1/ai/recommendations \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-123",
    "category": "electronics",
    "maxBudget": 500.00,
    "recentlyViewedProductIds": ["prod-1", "prod-2"],
    "limit": 5
  }'
```

### Sentiment Analysis
```bash
curl -X POST http://localhost:8080/api/v1/ai/sentiment/analyze \
  -H "Content-Type: application/json" \
  -d '{
    "reviewId": "rev-001",
    "productId": "prod-abc",
    "reviewText": "Amazing product! Battery life is incredible. Delivery was fast too."
  }'
```

### Create a Product
```bash
curl -X POST http://localhost:8080/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "MacBook Pro 14\" M3",
    "sku": "MBP-14-M3-2024",
    "category": "laptops",
    "brand": "Apple",
    "price": 1999.00,
    "description": "Apple MacBook Pro with M3 chip, 18-hour battery, Liquid Retina XDR display",
    "tags": ["laptop", "apple", "m3", "professional"],
    "isFeatured": true
  }'
# This automatically triggers Kafka → AI service indexes into vector store
```

### Cart + AI Analysis
```bash
# Add to cart
curl -X POST http://localhost:8080/api/v1/cart/user-123/items \
  -H "Content-Type: application/json" \
  -d '{"productId":"prod-1","productName":"Gaming Laptop","quantity":1,"price":1299.00}'

# Get AI cart analysis
curl -X POST http://localhost:8080/api/v1/ai/cart/analyze \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-123",
    "cartItems": [{"productId":"prod-1","productName":"Gaming Laptop","quantity":1,"price":1299.00,"category":"laptops"}],
    "cartTotal": 1299.00
  }'
```

---

## 🔄 Event Flow (Kafka Topics)

```
product.created      → AI service indexes in vector store
product.updated      → AI service re-indexes
order.created        → notification-service sends confirmation
order.status.changed → notification-service sends update
order.cancelled      → inventory-service releases reserved stock
payment.completed    → order-service confirms, notification sends receipt
payment.failed       → notification-service alerts user
inventory.low_stock  → notification-service alerts admin
```

---

## 📊 Observability

| Tool | URL | Credentials |
|---|---|---|
| Eureka (Service Registry) | http://localhost:8761 | eureka / eureka-secret |
| Kafka UI | http://localhost:8090 | — |
| Zipkin (Distributed Tracing) | http://localhost:9411 | — |
| Prometheus | http://localhost:9090 | — |
| Grafana | http://localhost:3000 | admin / admin |

---

## 🔧 Switching LLM Models

Edit `ai-assistant-service/src/main/resources/application.yml`:

```yaml
spring:
  ai:
    ollama:
      chat:
        model: mistral      # or: llama3, phi3, codellama, gemma2
      embedding:
        model: nomic-embed-text
```

Then pull the model:
```bash
docker exec -it ollama ollama pull mistral
```

---

## 🛡️ Security

- JWT authentication via Spring Security OAuth2 Resource Server
- All `/api/v1/ai/**`, `/api/v1/orders/**`, `/api/v1/cart/**`, `/api/v1/payments/**` require auth
- Public: `/api/v1/auth/**`, `/api/v1/products/**`
- Rate limiting per IP at API Gateway level
- Circuit breakers on all inter-service calls (Resilience4j)
- Non-root Docker containers

---

## 📁 Project Structure

```
ai-ecommerce-platform/
├── pom.xml                          # Parent POM (all dependency management)
├── docker-compose.yml               # Full platform stack
├── Dockerfile                       # Shared multi-stage build
├── docker/
│   ├── init-db.sql                  # DB init + pgvector extension
│   └── prometheus.yml               # Metrics scrape config
├── service-registry/                # Eureka Server
├── config-server/                   # Spring Cloud Config
├── api-gateway/                     # Spring Cloud Gateway + Security
├── user-service/                    # Users, auth, profiles
├── product-service/                 # Product catalog + Kafka events
├── cart-service/                    # Redis-backed cart
├── order-service/                   # Order management
├── payment-service/                 # Payment processing
├── ai-assistant-service/            # ★ Spring AI + Ollama integration
│   └── src/main/java/com/ecommerce/ai/
│       ├── config/SpringAiConfig.java      # ChatClient, VectorStore beans
│       ├── controller/AiAssistantController.java
│       ├── service/
│       │   ├── AiShoppingAssistantService.java  # Chat + streaming
│       │   ├── AiRecommendationService.java     # RAG + recommendations
│       │   ├── AiSentimentService.java          # Review analysis
│       │   └── AiContentGenerationService.java  # Descriptions + pricing
│       └── events/ProductEventConsumer.java     # Auto-index via Kafka
├── inventory-service/               # Stock management
└── notification-service/            # Event-driven notifications
```
