# Linux build host. Each stage declares its own inputs; documentation is outside the build graph.
SHELL := /bin/bash
.SHELLFLAGS := -eu -o pipefail -c
.DELETE_ON_ERROR:
.DEFAULT_GOAL := apk
SDK := $(ANDROID_HOME)
NDK := $(SDK)/ndk/28.2.13676358
LLVM := $(NDK)/toolchains/llvm/prebuilt/linux-x86_64
BT := $(SDK)/build-tools/37.0.0
PLATFORM := $(firstword $(wildcard $(SDK)/platforms/android-37/android.jar $(SDK)/platforms/android-37.0/android.jar))
CACHE ?= $(HOME)/.cache/melcloud-home
VERSION_CODE ?= $(shell git rev-list --first-parent --count HEAD)
KEYSTORE ?= $(HOME)/.android/debug.keystore
MOBILE := nodejs-mobile-android-24.22.1-0.zip
MOBILE_SHA := d6fd9f610fe5d81fede8f0d400c5a62723247725a19831835f15abf4f0604250
JAVA_SOURCES := $(shell find src -name '*.java')
HOST := build/native/libbridge_runner.so
NODE := build/native/libnode.so
STL := build/native/libc++_shared.so
JAVAC ?= java -m jdk.compiler/com.sun.tools.javac.Main

.PHONY: apk verify
apk: build/Matterbridge-G0-arm64.apk
verify: apk
	$(BT)/apksigner verify --verbose build/Matterbridge-G0-arm64.apk
	$(BT)/zipalign -c -P 16 4 build/Matterbridge-G0-arm64.apk
	unzip -tq build/Matterbridge-G0-arm64.apk

$(CACHE)/$(MOBILE): build-support/fetch.py
	python3 $< https://github.com/fogtape/nodejs-mobile/releases/download/v24.22.1-0/$(MOBILE) $(MOBILE_SHA) $@

$(NODE): $(CACHE)/$(MOBILE) Makefile
	mkdir -p $(@D)
	echo "$(MOBILE_SHA)  $<" | sha256sum -c -
	unzip -p $< bin/arm64-v8a/libnode.so > $@

$(STL): $(LLVM)/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so Makefile
	mkdir -p $(@D)
	cp $< $@
	$(LLVM)/bin/llvm-strip --strip-debug $@

$(HOST): native/main.cpp $(NODE) $(STL) Makefile
	$(LLVM)/bin/aarch64-linux-android31-clang++ -O2 -fPIE -pie -Wl,-z,max-page-size=16384 -Wl,-rpath,'$$ORIGIN' -o $@ $< -Lbuild/native -lnode

build/npm/.ready: runtime/package.json runtime/package-lock.json Makefile
	mkdir -p $(@D)
	cp runtime/package*.json $(@D)/
	cd $(@D) && npm ci --omit=dev --no-fund --no-audit
	touch $@

build/assets/bundle.zip: build/npm/.ready build-support/archive.py
	mkdir -p $(@D)
	python3 build-support/archive.py bundle $@

build/assets/ui-bundle.zip: build/assets/bundle.zip build-support/frontend.py build-support/ui-status.js
	python3 build-support/frontend.py $< $@

build/assets/bundle.id: build/assets/ui-bundle.zip runtime/bridge.cjs ../scripts/g0-diagnostics.mjs ../examples/g0-example.config.json
	sha256sum $^ | sha256sum | cut -d' ' -f1 > $@

build/licenses/ndk.txt: $(NDK)/NOTICE
	mkdir -p $(@D)
	cp $< $@

build/licenses/node.txt: build-support/fetch.py
	python3 $< https://raw.githubusercontent.com/nodejs/node/v24.22.1/LICENSE 5888dbb9a1d2b18f2c3e6c5f6af1b39de658372b402a0577b002777f14c62ace $@

build/licenses/mobile.txt: build-support/fetch.py
	python3 $< https://raw.githubusercontent.com/fogtape/nodejs-mobile/v24.22.1-0/LICENSE c373dabed995013e091b1908996a69a1647ef19d400e6c1fd4b7fb06d8bc0f66 $@

build/resources.apk: AndroidManifest.xml Makefile $(PLATFORM)
	$(BT)/aapt2 link -I "$(PLATFORM)" --manifest $< --replace-version --version-code $(VERSION_CODE) -o $@

build/dex/classes.dex: $(JAVA_SOURCES) Makefile $(PLATFORM)
	rm -rf build/classes
	mkdir -p build/classes $(@D)
	$(JAVAC) -encoding UTF-8 -source 8 -target 8 -bootclasspath "$(PLATFORM):$(BT)/core-lambda-stubs.jar" -d build/classes $(JAVA_SOURCES)
	$(BT)/d8 --min-api 31 --lib "$(PLATFORM)" --output $(@D) $$(find build/classes -name '*.class')

build/unaligned.apk: build/assets/bundle.id build/resources.apk build/dex/classes.dex $(HOST) $(NODE) $(STL) build/licenses/node.txt build/licenses/mobile.txt build/licenses/ndk.txt build-support/archive.py
	python3 build-support/archive.py apk $@ "build/licenses/ndk.txt"

build/aligned.apk: build/unaligned.apk
	$(BT)/zipalign -P 16 -f 4 $< $@

$(KEYSTORE):
	mkdir -p "$(@D)"
	umask 077 && keytool -genkeypair -keystore "$@" -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"

build/Matterbridge-G0-arm64.apk: build/aligned.apk $(KEYSTORE)
	$(BT)/apksigner sign --ks "$(KEYSTORE)" --ks-pass pass:android --key-pass pass:android --out $@ $<
