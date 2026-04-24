.PHONY: dev test clean test-backend build-backend wipe-db

# Run the backend in watch mode for now — frontend added in Plan 6.
dev: test-backend
	@echo "Backend dev server starting on :8080 (Ctrl-C to stop)"
	./gradlew :backend:bootRun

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
	rm -rf backend/data/ data/
