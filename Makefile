.PHONY: dev test clean test-backend build build-backend wipe-db backend-dev frontend-install frontend-dev frontend-build run-jar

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

# Build a single self-contained JAR (frontend bundled into static/).
# Drop into backend/build/libs/wcsim-0.1.0-SNAPSHOT.jar.
build:
	./gradlew :backend:bootJar
	@echo ""
	@echo "Built: backend/build/libs/$(shell ls backend/build/libs/ 2>/dev/null | grep -v plain | head -1)"
	@echo "Run with: make run-jar"

build-backend: build  # legacy alias

# Run the production JAR (after `make build`).
# Bootstraps JAVA_HOME to JDK 21 since the bytecode is compiled to class-version 65 (Java 21);
# Gradle's toolchain uses JDK 21 for compilation, but the shell's default `java` may still be JDK 17.
JAVA21_HOME ?= /Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home
run-jar:
	JAVA_HOME=$(JAVA21_HOME) $(JAVA21_HOME)/bin/java -jar backend/build/libs/$(shell ls backend/build/libs/ | grep -v plain | head -1)

# Wipe the local H2 database file (when migrations change during dev).
# Gradle runs :backend tasks with the backend/ module as the working directory,
# so the H2 file actually lives at backend/data/. Cover both just in case.
wipe-db:
	rm -rf backend/data/ data/

clean:
	./gradlew clean
	rm -rf backend/data/ data/ frontend/dist frontend/node_modules
