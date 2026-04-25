.PHONY: dev test clean test-backend build-backend wipe-db backend-dev frontend-install frontend-dev frontend-build

# Run backend on :8080 + frontend on :5173 (Vite proxies /api + /ws to :8080).
dev: test-backend
	@echo "Backend on :8080 (background), frontend on :5173 (Ctrl-C stops frontend; kill %1 for backend)"
	./gradlew :backend:bootRun & cd frontend && npm run dev

backend-dev:
	./gradlew :backend:bootRun

frontend-install:
	cd frontend && npm install

frontend-dev:
	cd frontend && npm run dev

frontend-build:
	cd frontend && npm run build

# Run all tests
test: test-backend

test-backend:
	./gradlew :backend:test

# Build the backend JAR
build-backend:
	./gradlew :backend:bootJar

# Wipe the local H2 database file (when migrations change during dev).
# Gradle runs :backend tasks with the backend/ module as the working directory,
# so the H2 file actually lives at backend/data/. Cover both just in case.
wipe-db:
	rm -rf backend/data/ data/

clean:
	./gradlew clean
	rm -rf backend/data/ data/ frontend/dist frontend/node_modules
