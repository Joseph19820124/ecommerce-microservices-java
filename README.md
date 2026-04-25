# E-commerce microservices (Java 25 · Spring Boot 4 · ECS Fargate)

Repository: [github.com/Joseph19820124/ecommerce-microservices-java](https://github.com/Joseph19820124/ecommerce-microservices-java)

Ten Spring Boot services in a Maven multi-module repo, plus AWS CDK (`infra/cdk`) that deploys them to **ECS Fargate** behind one **Application Load Balancer** (path-based routing).

| Service | Context path | Role |
|--------|----------------|------|
| `auth-service` | `/auth` | Login stub / JWT-style demo token |
| `user-service` | `/user` | User profile API |
| `product-service` | `/product` | Product catalog |
| `cart-service` | `/cart` | Shopping cart (buy flow) |
| `order-service` | `/order` | Order management |
| `inventory-service` | `/inventory` | Inventory |
| `payment-service` | `/payment` | Payments |
| `notification-service` | `/notification` | Notifications |
| `shipping-service` | `/shipping` | Shipping / tracking |
| `search-service` | `/search` | Search |

## Build

```bash
./mvnw clean package
```

Requires **JDK 25** (Temurin). `docker/Dockerfile` is optional for local container builds.

## Deploy (CDK)

```bash
./mvnw clean package -DskipTests
unset AWS_REGION   # avoid wrong-region SSM if your shell sets AWS_REGION
export AWS_PROFILE=aws-4 AWS_DEFAULT_REGION=us-east-1
cd infra/cdk && npm ci && npm run build
npx cdk bootstrap aws://$(aws sts get-caller-identity --query Account --output text)/us-east-1   # once per account/region
npx cdk deploy --require-approval never
```

Stack uploads each runnable JAR via CDK S3 assets; tasks use `eclipse-temurin:25-jre-alpine`, install `aws-cli`, copy the JAR from S3, then start the app.

## Smoke test (after deploy)

```bash
ALB=$(aws cloudformation describe-stacks --stack-name ECommerceEcsStack --query 'Stacks[0].Outputs[?OutputKey==`LoadBalancerDns`].OutputValue' --output text)
curl -s "http://$ALB/product/api/v1/info"
curl -s "http://$ALB/auth/actuator/health"
```

## AWS CLI examples

```bash
aws cloudformation describe-stacks --stack-name ECommerceEcsStack --query "Stacks[0].Outputs"
aws ecs list-services --cluster YOUR_CLUSTER_NAME_FROM_OUTPUTS
aws ecs describe-services --cluster YOUR_CLUSTER_NAME --services SERVICE_NAME
```
