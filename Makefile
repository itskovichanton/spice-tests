# make build-demo does everything; make help lists the other targets.
SHELL := /bin/bash
STAND := docker/spice-stand/stand.sh
.DEFAULT_GOAL := help
.NOTPARALLEL:
.PHONY: help build-demo build-app apk-path test build-stand stand-down link install connect

help: ## list the targets
	@sed -nE 's/^([a-z-]+):.*## (.*)/\1|\2/p' $(MAKEFILE_LIST) | awk -F'|' '{printf "  make %-12s %s\n", $$1, $$2}'

build-demo: ## download everything, build the app, build and start the stand
	@$(STAND) check
	@$(MAKE) --no-print-directory build-app
	@$(MAKE) --no-print-directory build-stand
	@scripts/apk-path.sh

build-app: ## build the debug app and print the APK paths
	@scripts/gradle.sh :freeaSPICE-app:assembleDebug
	@scripts/apk-path.sh

apk-path: ## print the paths of the built APKs
	@scripts/apk-path.sh

test: ## run the unit tests
	@scripts/gradle.sh :bVNC:testDebugUnitTest

build-stand: ## build and start the SPICE server in Docker, print how to connect
	@$(STAND) up

stand-down: ## stop the SPICE server
	@$(STAND) down

link: ## print the rbi:// link to the stand
	@$(STAND) link

install: ## install the built app in the running emulator
	@$(STAND) install

connect: ## open the stand in the running emulator
	@$(STAND) connect
