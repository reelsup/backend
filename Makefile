.PHONY: be fe db stop

# DB + BE 실행
be: db
	@./gradlew :api:bootRun

# FE 실행
fe:
	@cd frontend && pnpm install --frozen-lockfile && pnpm start

# DB만 실행
db:
	@cd docker && docker compose up -d

# 전체 종료
stop:
	@echo "Stopping Frontend..."
	@-pkill -f "expo start" 2>/dev/null || true
	@echo "Stopping Backend..."
	@-pkill -f "bootRun" 2>/dev/null || true
	@echo "Stopping Database..."
	@cd docker && docker compose down
	@echo "All services stopped."
