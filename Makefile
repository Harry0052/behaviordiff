.PHONY: install lint test build fetch-data demo-build demo e2e screenshot
export DEMO_PORT ?= 4173

install:
	./gradlew installDist --no-daemon

lint:
	./gradlew spotlessCheck --no-daemon

test:
	./gradlew test jacocoTestReport --no-daemon

build:
	./gradlew check installDist distZip --no-daemon

fetch-data:
	./scripts/fetch_data.sh && python3 -I scripts/build_seed.py

demo-build:
	./scripts/build_site.sh

demo: demo-build
	cd demo && npm run preview

e2e: demo-build
	cd demo && npm run e2e -- --trace off

screenshot: demo-build
	cd demo && npm run screenshot
