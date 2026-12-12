# Developer entry points. Phase 1 covers the database and the backend;
# frontend targets are added in phase 2.

.DEFAULT_GOAL := help
.PHONY: help db-up db-down db-reset run-back test-back

help: ## List the available targets
	@echo "make db-up      start Postgres and wait until it is ready"
	@echo "make db-down    stop Postgres, keeping the data"
	@echo "make db-reset   destroy the database and start a fresh one"
	@echo "make run-back   run the API on http://localhost:8080"
	@echo "make test-back  run the backend test suite"

db-up: ## Start Postgres and wait for the healthcheck
	docker compose up -d --wait

db-down: ## Stop Postgres but keep the volume
	docker compose down

db-reset: ## Drop the volume and start a clean database
	docker compose down -v
	docker compose up -d --wait

run-back: db-up ## Run the API with DevTools restart enabled
	cd backend && mvn spring-boot:run

test-back: ## Run the backend tests (Testcontainers needs a running Docker engine)
	cd backend && mvn test
