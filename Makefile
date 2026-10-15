.DEFAULT_GOAL := help
.PHONY: help dev run-live apk test test-backend test-app analyze keep-warm debug-sha1

export TARGET WITH_MEDIA DEVICE MODE DEFINES_FILE

help:
	@echo "Mate — make targets:"
	@echo "  make dev           Local full stack: Docker + backend + Flutter app  [env: TARGET, WITH_MEDIA, DEVICE]"
	@echo "  make run-live      Run the app against the deployed backend           [env: DEVICE, DEFINES_FILE]"
	@echo "  make apk           Build a release APK for distribution"
	@echo "  make test          Backend unit suite + Flutter tests"
	@echo "  make test-backend  Backend unit suite"
	@echo "  make test-app      Flutter tests"
	@echo "  make analyze       Flutter analyze"
	@echo "  make keep-warm     Ping the deployed /health every 40s (cold-start keep-warm)"
	@echo "  make debug-sha1    Print the Android debug keystore SHA1/SHA256"

dev:
	./scripts/start-dev.sh

run-live:
	./scripts/run-live.sh

apk:
	MODE=build-apk ./scripts/run-live.sh

test: test-backend test-app

test-backend:
	cd backend && ./gradlew test

test-app:
	cd frontend && flutter test

analyze:
	cd frontend && flutter analyze

keep-warm:
	./keepMateUp.sh

debug-sha1:
	./get-debug-sha1.sh
