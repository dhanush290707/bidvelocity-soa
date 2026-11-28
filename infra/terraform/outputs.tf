output "frontend_url" {
  description = "Live URL of the BidVelocity React frontend"
  value       = render_static_site.frontend.url
}

output "api_gateway_url" {
  description = "Live URL of the Spring Cloud API Gateway"
  value       = render_web_service.gateway.url
}

output "eureka_dashboard_url" {
  description = "Live URL of the Eureka Service Registry dashboard"
  value       = render_web_service.eureka.url
}

output "postgres_id" {
  description = "Provisioned Render PostgreSQL database ID"
  value       = render_postgres.db.id
}
