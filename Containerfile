FROM docker.io/library/ubuntu:24.04

ENV DEBIAN_FRONTEND=noninteractive \
    JAVA_HOME=/opt/java \
    ANDROID_HOME=/opt/android-sdk \
    ANDROID_SDK_ROOT=/opt/android-sdk \
    GRADLE_USER_HOME=/cache/gradle

RUN apt-get update && apt-get install -y --no-install-recommends \
        ca-certificates \
        curl \
        git \
        openjdk-17-jdk-headless \
        python3 \
        python3-pip \
        python3-venv \
        unzip \
        zip \
    && rm -rf /var/lib/apt/lists/* \
    && ln -s /usr/lib/jvm/java-17-openjdk-* /opt/java

# WeeWX 5 in an isolated venv for skin render tests and zip builds
RUN python3 -m venv /opt/weewx-venv \
    && /opt/weewx-venv/bin/pip install --no-cache-dir --upgrade pip \
    && /opt/weewx-venv/bin/pip install --no-cache-dir weewx

# Gradle 8.10.2
ARG GRADLE_VERSION=8.10.2
RUN mkdir -p /opt/gradle \
    && curl -fsSL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o /tmp/gradle.zip \
    && unzip -q /tmp/gradle.zip -d /opt/gradle \
    && rm -f /tmp/gradle.zip

# Android SDK Command-Line Tools + API 35 platform & build-tools
RUN mkdir -p /opt/android-sdk/cmdline-tools \
    && (curl -fsSL "https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip" -o /tmp/cmdline.zip \
        || curl -fsSL "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip" -o /tmp/cmdline.zip) \
    && unzip -q /tmp/cmdline.zip -d /opt/android-sdk/cmdline-tools \
    && mv /opt/android-sdk/cmdline-tools/cmdline-tools /opt/android-sdk/cmdline-tools/latest \
    && rm -f /tmp/cmdline.zip \
    && yes | /opt/android-sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=/opt/android-sdk --licenses >/dev/null \
    && /opt/android-sdk/cmdline-tools/latest/bin/sdkmanager --sdk_root=/opt/android-sdk \
        "platform-tools" \
        "platforms;android-35" \
        "build-tools;35.0.0"

# World-readable toolchains + writable Gradle cache for rootless --userns=keep-id
RUN chmod -R a+rX /opt/android-sdk /opt/gradle /opt/weewx-venv \
    && mkdir -p /cache/gradle \
    && chmod 0777 /cache/gradle

ENV PATH="/opt/weewx-venv/bin:/opt/gradle/gradle-${GRADLE_VERSION}/bin:/opt/android-sdk/cmdline-tools/latest/bin:/opt/android-sdk/platform-tools:${JAVA_HOME}/bin:${PATH}"

WORKDIR /workspace
