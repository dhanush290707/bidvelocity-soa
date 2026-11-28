locals {
  eureka_hostname  = "${var.service_prefix}-eureka.onrender.com"
  eureka_url       = "https://${local.eureka_hostname}/eureka/"
  gateway_hostname = "${var.service_prefix}-gateway.onrender.com"
  gateway_url      = "https://${local.gateway_hostname}"

  common_eureka_env = {
    JAVA_TOOL_OPTIONS             = { value = "-Xmx280m -Xms128m" }
    EUREKA_URL                    = { value = local.eureka_url }
    EUREKA_PREFER_IP              = { value = "false" }
    EUREKA_NON_SECURE_PORT_ENABLED = { value = "false" }
    EUREKA_SECURE_PORT_ENABLED    = { value = "true" }
    INTERNAL_SERVICE_SECRET       = { value = var.internal_service_secret }
  }

  db_services = {
    auth = {
      module     = "auth-service"
      db_env_key = "AUTH_DB_NAME"
      extra_env  = { JWT_SECRET = { value = var.jwt_secret } }
    }
    auction = {
      module     = "auction-service"
      db_env_key = "AUCTION_DB_NAME"
      extra_env  = {}
    }
    bidding = {
      module     = "bidding-service"
      db_env_key = "BIDDING_DB_NAME"
      extra_env  = {}
    }
    payment = {
      module     = "payment-service"
      db_env_key = "PAYMENT_DB_NAME"
      extra_env = {
        WEBHOOK_SECRET    = { value = var.webhook_secret }
        CHECKOUT_BASE_URL = { value = local.gateway_url }
      }
    }
    wallet = {
      module     = "wallet-service"
      db_env_key = "WALLET_DB_NAME"
      extra_env  = {}
    }
  }
}

# 1. Shared PostgreSQL Database
resource "render_postgres" "db" {
  name          = "${var.service_prefix}-db"
  database_name = "bidvelocity"
  database_user = "bidvelocity"
  plan          = var.plan
  region        = var.region
  version       = "16"
}

# 2. Eureka Service Registry
resource "render_web_service" "eureka" {
  name              = "${var.service_prefix}-eureka"
  plan              = var.plan
  region            = var.region
  root_directory    = "backend"
  health_check_path = "/actuator/health"

  runtime_source = {
    docker = {
      repo_url        = var.repo_url
      branch          = var.branch
      dockerfile_path = "./Dockerfile"
      build_args      = { SERVICE = "eureka-server" }
    }
  }

  env_vars = {
    JAVA_TOOL_OPTIONS        = { value = "-Xmx280m -Xms128m" }
    EUREKA_INSTANCE_HOSTNAME = { value = local.eureka_hostname }
    EUREKA_PREFER_IP         = { value = "false" }
  }
}

# 3. Domain Microservices (Auth, Auction, Bidding, Payment, Wallet)
resource "render_web_service" "domain_services" {
  for_each = local.db_services

  name              = "${var.service_prefix}-${each.key}"
  plan              = var.plan
  region            = var.region
  root_directory    = "backend"
  health_check_path = "/actuator/health"

  runtime_source = {
    docker = {
      repo_url        = var.repo_url
      branch          = var.branch
      dockerfile_path = "./Dockerfile"
      build_args      = { SERVICE = each.value.module }
    }
  }

  env_vars = merge(
    local.common_eureka_env,
    {
      EUREKA_INSTANCE_HOSTNAME = { value = "${var.service_prefix}-${each.key}.onrender.com" }
      POSTGRES_HOST            = { value = render_postgres.db.connection_info.internal_connection_string }
      POSTGRES_PORT            = { value = "5432" }
      POSTGRES_USER            = { value = render_postgres.db.database_user }
      POSTGRES_PASSWORD        = { value = render_postgres.db.connection_info.password }
      (each.value.db_env_key)  = { value = render_postgres.db.database_name }
    },
    each.value.extra_env
  )

  depends_on = [render_web_service.eureka, render_postgres.db]
}

# 4. Reactive API Gateway
resource "render_web_service" "gateway" {
  name              = "${var.service_prefix}-gateway"
  plan              = var.plan
  region            = var.region
  root_directory    = "backend"
  health_check_path = "/actuator/health"

  runtime_source = {
    docker = {
      repo_url        = var.repo_url
      branch          = var.branch
      dockerfile_path = "./Dockerfile"
      build_args      = { SERVICE = "api-gateway" }
    }
  }

  env_vars = merge(
    local.common_eureka_env,
    {
      EUREKA_INSTANCE_HOSTNAME = { value = local.gateway_hostname }
      JWT_SECRET               = { value = var.jwt_secret }
    }
  )

  depends_on = [render_web_service.eureka]
}

# 5. React + Vite Frontend (Static Site)
resource "render_static_site" "frontend" {
  name          = "${var.service_prefix}-frontend"
  build_command = "npm install && npm run build"
  publish_path  = "dist"

  runtime_source = {
    native_runtime = {
      repo_url = var.repo_url
      branch   = var.branch
    }
  }

  env_vars = {
    VITE_API_BASE_URL = { value = local.gateway_url }
  }

  routes = [
    {
      type        = "rewrite"
      source      = "/*"
      destination = "/index.html"
    }
  ]

  depends_on = [render_web_service.gateway]
}
