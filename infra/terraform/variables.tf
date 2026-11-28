variable "render_api_key" {
  description = "Render API key (Account Settings -> API Keys)"
  type        = string
  sensitive   = true
}

variable "render_owner_id" {
  description = "Render Owner/Workspace ID (e.g. tea-xxxxxxxxxxxx)"
  type        = string
}

variable "repo_url" {
  description = "GitHub repository URL for BidVelocity"
  type        = string
  default     = "https://github.com/dhanush290707/bidvelocity-soa"
}

variable "branch" {
  description = "Git branch to deploy"
  type        = string
  default     = "shill-prevention"
}

variable "region" {
  description = "Render deployment region"
  type        = string
  default     = "oregon"
}

variable "plan" {
  description = "Render service plan (free, starter, standard)"
  type        = string
  default     = "free"
}

variable "service_prefix" {
  description = "Prefix for Render resource names"
  type        = string
  default     = "bidvelocity"
}

variable "jwt_secret" {
  description = "Shared HMAC-SHA512 secret for JWT issuance and gateway validation"
  type        = string
  sensitive   = true
  default     = "BidVelocitySecretKey2026ForAcademicDistributedSystemsEvaluationMustBeVeryLong32CharsMin"
}

variable "internal_service_secret" {
  description = "Shared secret for internal microservice-to-microservice calls"
  type        = string
  sensitive   = true
  default     = "bidvelocity-internal-secure-secret-2026"
}

variable "webhook_secret" {
  description = "Shared HMAC-SHA256 secret for payment webhook verification"
  type        = string
  sensitive   = true
  default     = "bidvelocity-mock-payment-gateway-hmac-sha256-secret-key-2026"
}
