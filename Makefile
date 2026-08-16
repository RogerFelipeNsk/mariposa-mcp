# ---------------------------------------------------------------------------
# Mariposa -- monorepo (backend Java/Spring + frontend React/Vite)
#
#   make setup     instala dependencias dos dois projetos
#   make dev       sobe backend e frontend juntos
#   make test      roda a suite do backend
#   make deploy    publica o backend no Fly.io
#
# As variaveis sensiveis vivem no .env da raiz (fora do git). Cada alvo carrega
# o .env no shell antes de executar -- nada e escrito em arquivo de config.
# ---------------------------------------------------------------------------

SHELL := /bin/bash
.DEFAULT_GOAL := help

BACKEND_PORT  ?= 8080
QUARKUS_PORT  ?= 8081
FRONTEND_PORT ?= 5173
MONGODB_DATABASE ?= mariposa

# Carrega o .env (se existir) e exporta tudo para o processo filho.
CARREGA_ENV = set -a; [ -f .env ] && . ./.env; set +a;

# -------------------------------------------------------------------- ajuda

.PHONY: help
help: ## Mostra esta ajuda
	@echo "Mariposa -- alvos disponiveis:"
	@echo
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) \
		| awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-16s\033[0m %s\n", $$1, $$2}'
	@echo
	@echo "Portas: backend=$(BACKEND_PORT) frontend=$(FRONTEND_PORT)"
	@echo "Para trocar:  make dev BACKEND_PORT=8099 FRONTEND_PORT=5174"

# ------------------------------------------------------------------ setup

.PHONY: setup
setup: setup-backend setup-frontend ## Instala as dependencias dos dois projetos

.PHONY: setup-backend
setup-backend: ## Baixa as dependencias Maven
	cd backend && mvn -q dependency:go-offline

.PHONY: setup-frontend
setup-frontend: ## Instala os pacotes npm
	cd frontend && npm install

.PHONY: env
env: ## Cria o .env a partir do .env.example
	@if [ -f .env ]; then \
		echo ".env ja existe -- nada a fazer."; \
	else \
		cp .env.example .env; \
		echo ".env criado. Preencha MONGODB_CON_STRING e TOKEN_API_LISTA_CNAE."; \
	fi

# ---------------------------------------------------------------- execucao

.PHONY: dev
dev: ## Sobe backend + frontend + recompilacao automatica (Ctrl+C encerra tudo)
	@$(CARREGA_ENV) \
	trap 'echo; echo "Encerrando..."; kill 0' EXIT INT TERM; \
	( PORT=$(BACKEND_PORT) MONGODB_DATABASE=$(MONGODB_DATABASE) \
	  cd backend && mvn -q spring-boot:run 2>&1 | sed 's/^/[back] /' ) & \
	( VITE_API_URL=http://localhost:$(BACKEND_PORT) \
	  cd frontend && npm run dev -- --port $(FRONTEND_PORT) --strictPort 2>&1 | sed 's/^/[front] /' ) & \
	( $(MAKE) --no-print-directory watch ) & \
	wait

.PHONY: back-quarkus
back-quarkus: ## Sobe a versao Quarkus do backend (porta QUARKUS_PORT)
	@$(CARREGA_ENV) \
	MONGODB_DATABASE=$${MONGODB_DATABASE_QUARKUS:-mariposa_quarkus} \
	cd backend-quarkus && mvn quarkus:dev -Dquarkus.http.port=$(QUARKUS_PORT)

.PHONY: comparar
comparar: ## Mede boot e memoria dos dois backends lado a lado
	@bash scripts/comparar-backends.sh

.PHONY: watch
watch: ## Recompila o backend a cada alteracao (alimenta o restart do DevTools)
	@echo "Observando backend/src -- Ctrl+C para parar."
	@cd backend && touch target/.watch-sentinela 2>/dev/null || { mkdir -p target && touch target/.watch-sentinela; }; \
	while true; do \
		if [ -n "$$(find src/main -type f -newer target/.watch-sentinela -print -quit 2>/dev/null)" ]; then \
			touch target/.watch-sentinela; \
			printf "\033[36m[watch]\033[0m recompilando... "; \
			if mvn -q -o compile 2>/tmp/mariposa-watch-erro.txt; then \
				echo "ok"; \
			else \
				echo "FALHOU"; \
				grep -E "^\[ERROR\].*\.java" /tmp/mariposa-watch-erro.txt | head -10; \
			fi; \
		fi; \
		sleep 1; \
	done

.PHONY: back
back: ## Sobe apenas o backend (REST em /api e MCP em /mcp)
	@$(CARREGA_ENV) \
	PORT=$(BACKEND_PORT) MONGODB_DATABASE=$(MONGODB_DATABASE) \
	cd backend && mvn spring-boot:run

.PHONY: front
front: ## Sobe apenas o frontend
	@VITE_API_URL=http://localhost:$(BACKEND_PORT) \
	cd frontend && npm run dev -- --port $(FRONTEND_PORT) --strictPort

# ------------------------------------------------------------------ testes

.PHONY: test
test: ## Roda os testes dos dois backends (dominio, casos de uso e ArchUnit)
	cd backend && mvn test
	cd backend-quarkus && mvn test

.PHONY: check
check: test typecheck ## Roda testes do backend + typecheck do frontend

.PHONY: typecheck
typecheck: ## Verifica os tipos do frontend
	cd frontend && npx tsc -b --force

.PHONY: build
build: ## Empacota os dois backends e o frontend
	cd backend && mvn -q clean package
	cd backend-quarkus && mvn -q clean package -DskipTests
	cd frontend && npm run build

# --------------------------------------------------------------- utilidades

.PHONY: cnaes
cnaes: ## Forca a sincronizacao do catalogo de CNAEs (origem=arquivo|api)
	curl -s -X POST "http://localhost:$(BACKEND_PORT)/api/v1/cnaes/sincronizar?origem=$${origem:-arquivo}" | tee /dev/null; echo

.PHONY: mcp-tools
mcp-tools: ## Lista as ferramentas publicadas pelo servidor MCP
	@curl -s -D /tmp/mariposa-mcp-headers.txt -X POST "http://localhost:$(BACKEND_PORT)/mcp" \
		-H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' \
		-d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"make","version":"1.0"}}}' > /dev/null
	@SID=$$(grep -i 'mcp-session-id' /tmp/mariposa-mcp-headers.txt | tr -d '\r' | cut -d' ' -f2); \
	curl -s -X POST "http://localhost:$(BACKEND_PORT)/mcp" \
		-H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' \
		-H "Mcp-Session-Id: $$SID" \
		-d '{"jsonrpc":"2.0","id":2,"method":"tools/list"}' \
	| sed -n 's/^data://p' \
	| python3 -c "import json,sys; [print(' -', t['name'], '--', t['description'][:70]) for t in json.load(sys.stdin)['result']['tools']]"

.PHONY: docs
docs: ## Abre o Swagger UI da API
	@echo "http://localhost:$(BACKEND_PORT)/swagger-ui.html"
	@command -v open >/dev/null && open "http://localhost:$(BACKEND_PORT)/swagger-ui.html" || true

# ------------------------------------------------------------------ deploy

.PHONY: deploy
deploy: ## Publica o backend no Fly.io
	@$(CARREGA_ENV) \
	cd backend && flyctl deploy --access-token "$$FLYIO_TOKEN"

.PHONY: secrets
secrets: ## Envia os segredos do .env para o Fly.io
	@$(CARREGA_ENV) \
	cd backend && flyctl secrets set \
		MONGODB_CON_STRING="$$MONGODB_CON_STRING" \
		TOKEN_API_LISTA_CNAE="$$TOKEN_API_LISTA_CNAE" \
		--access-token "$$FLYIO_TOKEN"

.PHONY: logs
logs: ## Acompanha os logs da aplicacao no Fly.io
	@$(CARREGA_ENV) cd backend && flyctl logs --access-token "$$FLYIO_TOKEN"

# ------------------------------------------------------------------ limpeza

.PHONY: clean
clean: ## Remove artefatos de build
	cd backend && mvn -q clean
	cd backend-quarkus && mvn -q clean
	rm -rf frontend/dist frontend/node_modules/.vite
