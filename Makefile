# =============================================================================
#  JetStream Radio (Android TV) - build per Xiaomi MiTV-AFKR0 "jaws"
#
#  Il MiTV-AFKR0 (Xiaomi TV Box S 2nd Gen) ha SoC/kernel 64-bit ma userspace
#  Android a 32 bit:  ro.product.cpu.abi = armeabi-v7a  (Android 11 / API 30).
#
#  Un APK che contiene solo lib/arm64-v8a/*.so viene rifiutato dal package
#  manager con INSTALL_FAILED_NO_MATCHING_ABIS; sulla TV appare il generico
#  "App not installed". Un APK senza librerie native (come questo progetto)
#  invece e' indipendente dall'ABI e si installa senza problemi.
#
#  Uso rapido in GitHub Codespaces:
#      make codespace    # setup ambiente + build debug + verifica ABI
#      make setup        # solo setup (JDK 17 + Android SDK)
#      make build        # build debug
#      make release      # build release (firmata con la debug key del progetto)
#      make release-github TAG=v1.0.0
#                         # build release + upload su GitHub Releases
#      make verify       # controlla le ABI native dell'APK
#      make clean        # rimuove output e cache di progetto
#      make help         # elenco comandi
# =============================================================================

SHELL := /bin/bash
# Su GNU Make 4.x (Codespaces) rende ogni recipe piu' sicura.
# Su macOS (GNU Make 3.81) viene ignorato: le recipe complesse usano "set -eu".
.SHELLFLAGS := -eu -c
.DEFAULT_GOAL := help

# -----------------------------------------------------------------------------
# Configurazione
# -----------------------------------------------------------------------------
APP_MODULE   := jetstream
APP_NAME     := JetStreamRadio
DIST_DIR     := dist
RELEASE_TAG  ?= v1.0.0
DEVICE_MODEL := MiTV-AFKR0 (jaws)
DEVICE_ABI   := armeabi-v7a
DEVICE_API   := 30

GRADLE       := ./gradlew
GRADLE_FLAGS ?= --console=plain --stacktrace

COMPILE_SDK  ?= 35
BUILD_TOOLS  ?= 35.0.0
CMDLINE_TOOLS_VERSION ?= 17093898

UNAME_S := $(shell uname -s)
UNAME_M := $(shell uname -m)

# -----------------------------------------------------------------------------
# Android SDK
#   - usa ANDROID_SDK_ROOT / ANDROID_HOME se gia' impostati
#   - altrimenti ~/android-sdk (creato da "make setup")
# -----------------------------------------------------------------------------
ifeq ($(strip $(ANDROID_SDK_ROOT)),)
  ifneq ($(strip $(ANDROID_HOME)),)
    ANDROID_SDK_ROOT := $(ANDROID_HOME)
  else ifneq ($(wildcard /usr/local/lib/android/sdk),)
    ANDROID_SDK_ROOT := /usr/local/lib/android/sdk
  else ifneq ($(wildcard $(HOME)/Library/Android/sdk),)
    ANDROID_SDK_ROOT := $(HOME)/Library/Android/sdk
  else
    ANDROID_SDK_ROOT := $(HOME)/android-sdk
  endif
endif

export ANDROID_SDK_ROOT
export ANDROID_HOME := $(ANDROID_SDK_ROOT)

SDKMANAGER := $(ANDROID_SDK_ROOT)/cmdline-tools/latest/bin/sdkmanager
ADB        := $(ANDROID_SDK_ROOT)/platform-tools/adb
AAPT2      := $(ANDROID_SDK_ROOT)/build-tools/$(BUILD_TOOLS)/aapt2

# -----------------------------------------------------------------------------
# JDK 17 (richiesto da jvmToolchain(17) e da AGP 8.8 / Gradle 8.10)
# Se non c'e' un JDK 17, la variabile resta vuota e "make setup" lo installa.
# -----------------------------------------------------------------------------
JAVA17_HOME := $(shell bash scripts/java-home.sh 2>/dev/null)
ifneq ($(strip $(JAVA17_HOME)),)
  export JAVA_HOME := $(JAVA17_HOME)
  export PATH := $(JAVA17_HOME)/bin:$(PATH)
endif

# -----------------------------------------------------------------------------
# URL command-line tools in base a OS/arch
# -----------------------------------------------------------------------------
ifeq ($(UNAME_S),Darwin)
  ifeq ($(UNAME_M),arm64)
    CMDLINE_TOOLS_ZIP := commandlinetools-mac_arm64-$(CMDLINE_TOOLS_VERSION)_latest.zip
  else
    CMDLINE_TOOLS_ZIP := commandlinetools-mac_x86_64-$(CMDLINE_TOOLS_VERSION)_latest.zip
  endif
else
  CMDLINE_TOOLS_ZIP := commandlinetools-linux-$(CMDLINE_TOOLS_VERSION)_latest.zip
endif
CMDLINE_TOOLS_URL := https://dl.google.com/android/repository/$(CMDLINE_TOOLS_ZIP)

# -----------------------------------------------------------------------------
# APK
# -----------------------------------------------------------------------------
APK_DEBUG   := $(APP_MODULE)/build/outputs/apk/debug/$(APP_MODULE)-debug.apk
APK_RELEASE := $(APP_MODULE)/build/outputs/apk/release/$(APP_MODULE)-release.apk
APK         ?= $(shell ls -t "$(DIST_DIR)"/*.apk 2>/dev/null | head -1)

# -----------------------------------------------------------------------------
# Help
# -----------------------------------------------------------------------------
.PHONY: help
help:
	@echo ""
	@echo "  $(APP_NAME) - build per $(DEVICE_MODEL)"
	@echo "  Target: $(DEVICE_ABI), API $(DEVICE_API)"
	@echo ""
	@echo "  Comandi:"
	@echo "    make setup      Installa JDK 17 (se serve) + Android SDK 35 e accetta le licenze"
	@echo "    make build      Build APK debug + verifica ABI + copia in dist/"
	@echo "    make release    Build APK release (firmata con debug key) + verifica ABI"
	@echo "    make release-github TAG=v1.0.0"
	@echo "                    Build release + upload su GitHub Releases"
	@echo "    make codespace  setup + build (un solo comando, pensato per GitHub Codespaces)"
	@echo "    make verify     Controlla le ABI native dell'ultimo APK in dist/"
	@echo "    make apk-info   Mostra package, minSdk, targetSdk e native-code dell'APK"
	@echo "    make install    Installa via adb (opzionale: ADB_TARGET=ip:porta)"
	@echo "    make doctor     Mostra stato di Java, SDK, adb e APK"
	@echo "    make clean      Rimuove build/, dist/, .gradle/ e .kotlin/ del progetto"
	@echo "    make distclean  clean + rimuove local.properties"
	@echo ""
	@echo "  Variabili utili:"
	@echo "    ANDROID_SDK_ROOT=/percorso    SDK alternativo"
	@echo "    GRADLE_FLAGS=\"--no-daemon\"    flag extra per Gradle"
	@echo "    ADB_TARGET=192.168.1.50:5555  device per 'make install'"
	@echo ""
	@echo "  Note ABI:"
	@echo "    La TV accetta solo APK con lib/armeabi-v7a oppure APK senza lib/."
	@echo "    Se aggiungi librerie native, metti le .so a 32 bit in:"
	@echo "      $(APP_MODULE)/src/main/jniLibs/armeabi-v7a/"
	@echo "    'make verify' blocca un APK che contiene solo arm64-v8a/x86_64."
	@echo ""

# -----------------------------------------------------------------------------
# Controlli ambiente
# -----------------------------------------------------------------------------
.PHONY: check-java
check-java:
	@if [ -z "$(JAVA17_HOME)" ]; then \
		echo "ERRORE: JDK 17 non trovato."; \
		echo "  In Codespaces:  make setup"; \
		echo "  Su macOS:       brew install openjdk@17"; \
		exit 1; \
	fi
	@echo "==> Java: $$("$(JAVA17_HOME)/bin/java" -version 2>&1 | head -1)"

.PHONY: sdk-check
sdk-check:
	@if [ ! -x "$(SDKMANAGER)" ]; then \
		echo "ERRORE: Android SDK non configurato in $(ANDROID_SDK_ROOT)."; \
		echo "  Esegui: make setup"; \
		exit 1; \
	fi
	@if [ ! -f "$(ANDROID_SDK_ROOT)/platforms/android-$(COMPILE_SDK)/android.jar" ]; then \
		echo "ERRORE: manca platforms;android-$(COMPILE_SDK). Esegui: make setup"; \
		exit 1; \
	fi
	@if [ ! -x "$(AAPT2)" ]; then \
		echo "ERRORE: manca build-tools;$(BUILD_TOOLS). Esegui: make setup"; \
		exit 1; \
	fi

.PHONY: local-properties
local-properties:
	@printf 'sdk.dir=%s\n' "$(ANDROID_SDK_ROOT)" > local.properties

# -----------------------------------------------------------------------------
# Setup (GitHub Codespaces / Linux / macOS)
# -----------------------------------------------------------------------------
.PHONY: setup
setup:
	@set -eu; \
	if ! bash scripts/java-home.sh >/dev/null 2>&1; then \
		if [ "$(UNAME_S)" = "Linux" ] && command -v apt-get >/dev/null 2>&1; then \
			echo "==> JDK 17 non trovato: installo OpenJDK 17..."; \
			if [ "$$(id -u)" = "0" ]; then SUDO=""; else SUDO="sudo"; fi; \
			$$SUDO apt-get update -qq; \
			$$SUDO DEBIAN_FRONTEND=noninteractive apt-get install -y -qq openjdk-17-jdk-headless; \
		else \
			echo "ERRORE: JDK 17 non trovato."; \
			echo "  Su macOS: brew install openjdk@17"; \
			exit 1; \
		fi; \
	fi
	@set -eu; \
	if ! bash scripts/java-home.sh >/dev/null 2>&1; then \
		echo "ERRORE: JDK 17 non disponibile dopo l'installazione."; \
		exit 1; \
	fi
	@$(MAKE) --no-print-directory sdk
	@printf 'sdk.dir=%s\n' "$(ANDROID_SDK_ROOT)" > local.properties
	@echo ""
	@echo "==> Setup completato."
	@echo "    Java 17: $$(bash scripts/java-home.sh)"
	@echo "    SDK:     $(ANDROID_SDK_ROOT)"
	@echo "    Ora puoi eseguire: make build"

.PHONY: sdk
sdk: $(SDKMANAGER)
	@set -eu; \
	echo "==> Accetto le licenze Android SDK..."; \
	yes 2>/dev/null | "$(SDKMANAGER)" --licenses >/dev/null 2>&1 || true; \
	echo "==> Installo platform-tools, platforms;android-$(COMPILE_SDK), build-tools;$(BUILD_TOOLS)..."; \
	"$(SDKMANAGER)" --install "platform-tools" "platforms;android-$(COMPILE_SDK)" "build-tools;$(BUILD_TOOLS)" >/dev/null; \
	echo "==> Android SDK pronto."

$(SDKMANAGER):
	@set -eu; \
	echo "==> Scarico Android command-line tools $(CMDLINE_TOOLS_VERSION)..."; \
	tmp=$$(mktemp -d); \
	trap 'rm -rf "$$tmp"' EXIT INT TERM; \
	curl -fL --retry 3 --progress-bar -o "$$tmp/tools.zip" "$(CMDLINE_TOOLS_URL)"; \
	unzip -q "$$tmp/tools.zip" -d "$$tmp"; \
	mkdir -p "$(ANDROID_SDK_ROOT)/cmdline-tools"; \
	rm -rf "$(ANDROID_SDK_ROOT)/cmdline-tools/latest"; \
	mv "$$tmp/cmdline-tools" "$(ANDROID_SDK_ROOT)/cmdline-tools/latest"; \
	echo "==> cmdline-tools installati in $(ANDROID_SDK_ROOT)/cmdline-tools/latest"

# -----------------------------------------------------------------------------
# Build
# -----------------------------------------------------------------------------
.PHONY: build debug release release-github codespace
build: debug

debug: check-java sdk-check local-properties
	@echo "==> Build debug di $(APP_NAME)..."
	$(GRADLE) :$(APP_MODULE):assembleDebug $(GRADLE_FLAGS)
	@bash scripts/verify-apk.sh "$(APK_DEBUG)" "$(DEVICE_ABI)"
	@mkdir -p "$(DIST_DIR)"
	@cp "$(APK_DEBUG)" "$(DIST_DIR)/$(APP_NAME)-$(DEVICE_ABI)-debug.apk"
	@echo ""
	@echo "==> APK pronta: $(DIST_DIR)/$(APP_NAME)-$(DEVICE_ABI)-debug.apk"
	@echo "    Download dal Codespace: tasto destro sul file > Download..."
	@echo "    Oppure dal terminale locale:"
	@echo "      gh codespace cp -e 'remote:$(CURDIR)/$(DIST_DIR)/$(APP_NAME)-$(DEVICE_ABI)-debug.apk' ."

release: check-java sdk-check local-properties
	@echo "==> Build release di $(APP_NAME)..."
	$(GRADLE) :$(APP_MODULE):assembleRelease $(GRADLE_FLAGS)
	@bash scripts/verify-apk.sh "$(APK_RELEASE)" "$(DEVICE_ABI)"
	@mkdir -p "$(DIST_DIR)"
	@cp "$(APK_RELEASE)" "$(DIST_DIR)/$(APP_NAME)-$(DEVICE_ABI)-release.apk"
	@echo ""
	@echo "==> APK pronta: $(DIST_DIR)/$(APP_NAME)-$(DEVICE_ABI)-release.apk"
	@echo "    (release firmata con la debug keystore del progetto: installabile via sideload)"
	@echo "    Download dal Codespace: tasto destro sul file > Download..."

.PHONY: release-github
release-github: release
	@echo "==> Pubblicazione su GitHub Releases (tag: $(RELEASE_TAG))..."
	@bash scripts/publish-github-release.sh "$(RELEASE_TAG)" "$(DIST_DIR)/$(APP_NAME)-$(DEVICE_ABI)-release.apk"

codespace:
	@$(MAKE) --no-print-directory setup
	@$(MAKE) --no-print-directory build

# -----------------------------------------------------------------------------
# Verifica ABI / info APK
# -----------------------------------------------------------------------------
.PHONY: verify
verify:
	@set -eu; \
	apk="$(APK)"; \
	if [ -z "$$apk" ]; then apk=$$(ls -t "$(DIST_DIR)"/*.apk 2>/dev/null | head -1); fi; \
	if [ -z "$$apk" ]; then \
		echo "ERRORE: nessun APK trovato in $(DIST_DIR)/."; \
		echo "  Esegui: make build"; \
		exit 1; \
	fi; \
	bash scripts/verify-apk.sh "$$apk" "$(DEVICE_ABI)"

.PHONY: apk-info
apk-info:
	@set -eu; \
	apk="$(APK)"; \
	if [ -z "$$apk" ]; then apk=$$(ls -t "$(DIST_DIR)"/*.apk 2>/dev/null | head -1); fi; \
	if [ -z "$$apk" ]; then \
		echo "ERRORE: nessun APK trovato in $(DIST_DIR)/."; \
		echo "  Esegui: make build"; \
		exit 1; \
	fi; \
	echo "==> $$apk"; \
	if [ -x "$(AAPT2)" ]; then \
		"$(AAPT2)" dump badging "$$apk" | grep -E "^(package:|sdkVersion:|targetSdkVersion:|native-code:|application-label:)"; \
	else \
		echo "aapt2 non trovato (esegui make setup)."; \
		bash scripts/verify-apk.sh "$$apk" "$(DEVICE_ABI)"; \
	fi

# -----------------------------------------------------------------------------
# Install via adb (opzionale; in Codespaces la TV non e' raggiungibile)
# -----------------------------------------------------------------------------
.PHONY: install
install:
	@set -eu; \
	apk="$(APK)"; \
	if [ -z "$$apk" ]; then apk=$$(ls -t "$(DIST_DIR)"/*.apk 2>/dev/null | head -1); fi; \
	if [ -z "$$apk" ]; then echo "ERRORE: nessun APK. Esegui: make build"; exit 1; fi; \
	if [ ! -x "$(ADB)" ]; then echo "ERRORE: adb non trovato. Esegui: make setup"; exit 1; fi; \
	"$(ADB)" $(if $(ADB_TARGET),-s $(ADB_TARGET),) install -r "$$apk"

# -----------------------------------------------------------------------------
# Diagnostica
# -----------------------------------------------------------------------------
.PHONY: doctor
doctor:
	@echo "==> Ambiente"
	@echo "    Host:        $(UNAME_S) $(UNAME_M)"
	@echo "    Progetto:    $(CURDIR)"
	@echo "    Device:      $(DEVICE_MODEL) / $(DEVICE_ABI) / API $(DEVICE_API)"
	@if [ -n "$(JAVA17_HOME)" ]; then \
		echo "    Java 17:     $(JAVA17_HOME)"; \
	else \
		echo "    Java 17:     NON TROVATO (make setup)"; \
	fi
	@echo "    Android SDK: $(ANDROID_SDK_ROOT)"
	@if [ -x "$(SDKMANAGER)" ]; then \
		echo "    sdkmanager:  OK ($(SDKMANAGER))"; \
	else \
		echo "    sdkmanager:  mancante (make setup)"; \
	fi
	@if [ -x "$(AAPT2)" ]; then \
		echo "    aapt2:       OK ($(AAPT2))"; \
	else \
		echo "    aapt2:       mancante (make setup)"; \
	fi
	@if [ -x "$(ADB)" ]; then \
		echo "    adb:         $(ADB)"; \
		"$(ADB)" devices; \
	else \
		echo "    adb:         mancante (make setup)"; \
	fi
	@if ls "$(DIST_DIR)"/*.apk >/dev/null 2>&1; then \
		echo "==> APK in $(DIST_DIR):"; \
		ls -lh "$(DIST_DIR)"/*.apk; \
	else \
		echo "==> Nessun APK in $(DIST_DIR) (make build)."; \
	fi

# -----------------------------------------------------------------------------
# Pulizia
# -----------------------------------------------------------------------------
.PHONY: clean distclean
clean:
	@echo "==> Pulizia output di build..."
	@rm -rf "$(DIST_DIR)" "$(APP_MODULE)/build" "build" ".gradle" ".kotlin"
	@echo "    Fatto (le cache di ~/.gradle restano)."

distclean: clean
	@rm -f local.properties
	@echo "    Rimosso anche local.properties."
