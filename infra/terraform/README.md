# BidVelocity Terraform IaC (Render)

Declaratively provisions the full BidVelocity cloud stack on Render:
- 1 PostgreSQL database (`bidvelocity-db`)
- 7 Dockerized Spring Boot microservices (`eureka-server`, `auth-service`, `auction-service`, `bidding-service`, `payment-service`, `wallet-service`, `api-gateway`)
- 1 React + Vite Static Site (`bidvelocity-frontend`)

## Usage

1. Copy the example variables file and fill in your Render API key & Owner ID:
   ```bash
   cd infra/terraform
   cp terraform.tfvars.example terraform.tfvars
   ```
2. Initialize, validate, plan, and apply:
   ```bash
   terraform init
   terraform validate
   terraform plan
   terraform apply
   ```
3. Inspect live endpoints:
   ```bash
   terraform output
   ```

> Alternatively, you can deploy directly from the root [`render.yaml`](../../render.yaml) Blueprint in the Render Dashboard (**New + → Blueprint**).
