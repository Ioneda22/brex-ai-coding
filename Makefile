# Developer entry points. `make setup` once after cloning, `make dev` to work,
# `make check` before calling anything done.

.DEFAULT_GOAL := help
.PHONY: help setup db-up db-down db-reset run-back run-front dev test-back test-front test build check clean

help: ## List the available targets
	@echo "make setup      install backend and frontend dependencies"
	@echo "make dev        start the database, the API and the web app together"
	@echo "make db-up      start Postgres and wait until it is ready"
	@echo "make db-down    stop Postgres, keeping the data"
	@echo "make db-reset   destroy the database and start a fresh one"
	@echo "make run-back   run the API on http://localhost:8080"
	@echo "make run-front  run the web app on http://localhost:5173"
	@echo "make test-back  run the backend test suite"
	@echo "make test-front run the frontend test suite"
	@echo "make test       run both test suites"
	@echo "make build      build the backend jar and the frontend bundle"
	@echo "make check      run every test and both builds"
	@echo "make clean      remove build output"

setup: ## Resolve Maven dependencies and install npm packages
	cd backend && mvn -q dependency:go-offline
	cd frontend && npm install

db-up: ## Start Postgres and wait for the healthcheck
	docker compose up -d --wait

db-down: ## Stop Postgres but keep the volume
	docker compose down

db-reset: ## Drop the volume and start a clean database
	docker compose down -v
	docker compose up -d --wait

run-back: db-up ## Run the API with DevTools restart enabled
	cd backend && mvn spring-boot:run

run-front: ## Run the Vite dev server, proxying /api to the backend
	cd frontend && npm run dev

# The API and the web app run in parallel; Ctrl-C stops both. The database is
# started first and synchronously, so the API never races it.
dev: db-up ## Start the database, then the API and the web app together
	$(MAKE) -j2 run-back run-front

test-back: ## Run the backend tests (Testcontainers needs a running Docker engine)
	cd backend && mvn test

test-front: ## Run the frontend tests
	cd frontend && npm run test

test: test-back test-front ## Run both test suites

build: ## Build the backend jar and the frontend bundle
	cd backend && mvn -DskipTests package
	cd frontend && npm run build

check: test build ## Everything that must pass before a slice is done

clean: ## Remove build output
	cd backend && mvn -q clean
	rm -rf frontend/dist frontend/node_modules/.vite
