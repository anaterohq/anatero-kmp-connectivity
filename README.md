# anatero-kmp-connectivity

[![Maven Central](https://img.shields.io/maven-central/v/com.anatero.kmp/connectivity?label=Maven%20Central)](https://central.sonatype.com/artifact/com.anatero.kmp/connectivity)
[![CI](https://github.com/anaterohq/anatero-kmp-connectivity/actions/workflows/ci.yml/badge.svg)](https://github.com/anaterohq/anatero-kmp-connectivity/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https://raw.githubusercontent.com/anaterohq/anatero-gradle-plugins/main/gradle/libs.versions.toml&query=%24.versions.kotlin&label=Kotlin&logo=kotlin&color=7F52FF)](https://kotlinlang.org)
[![Platforms](https://img.shields.io/badge/platforms-android%2024%2B%20%7C%20iOS%20%7C%20JVM%20%7C%20wasm%20%7C%20js-lightgrey)](#install)
[![API reference](https://javadoc.io/badge2/com.anatero.kmp/connectivity/API%20reference.svg)](https://javadoc.io/doc/com.anatero.kmp/connectivity)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

Whether the device has a network, on Android, iOS, desktop and web, and a retry that waits for it.

| Artifact | Package | What it holds |
|---|---|---|
| `com.anatero.kmp:connectivity` | `com.anatero.kmp.connectivity` | `ConnectivityRepository`, `retryWhenOnline` and `OfflineException` |
| `com.anatero.kmp:connectivity-testing` | `com.anatero.kmp.connectivity.testing` | `FakeConnectivityRepository`, a network a test switches |

## Why it exists

A screen that fails because the device is offline should say so, and reload by itself once the network is back. Each platform tells you about the network differently, and the usual mistakes are easy to make: trusting a stale "online", keeping a listener alive in the background, or retrying in a tight loop behind a captive portal. This library does it once.

Don't use `online` to decide that the server is unreachable. Only a request that fails tells you that.

## Install

```kotlin
kotlin.sourceSets {
    commonMain.dependencies {
        implementation(anatero.connectivity)
        // or, without the Anatero catalog:
        // implementation("com.anatero.kmp:connectivity:1.0.0")
    }
    commonTest.dependencies {
        implementation("com.anatero.kmp:connectivity-testing:1.0.0")
    }
}
```

Targets: `android · iosArm64 · iosSimulatorArm64 · jvm · wasmJs · js`. On Android it adds `ACCESS_NETWORK_STATE`, granted at install, and finds the application context itself. There is no DI dependency, so it fits any app.

## Use

Create one `ConnectivityRepository()` for the whole app and pass it to the ViewModels that need it, like any repository:

```kotlin
val connectivity = ConnectivityRepository()
val viewModel = ProjectViewModel(api, connectivity)
```

With Koin, that is the app's own `single<ConnectivityRepository> { ConnectivityRepository() }`; any other DI framework, or none, works the same way.

Have the API client throw `OfflineException` for transport failures (no network, timeouts, hosts that don't resolve, gRPC `UNAVAILABLE`). Then, in a ViewModel's `load()`:

```kotlin
override fun load() = api.watchProject(id)
    .onEach { p -> update { copy(project = ScreenState.Content(p)) } }
    .retryWhenOnline(connectivity) { e -> update { copy(project = project.failed(e)) } }
    .catch { e -> update { copy(project = project.failed(e)) } }
```

When a load fails offline, `retryWhenOnline` reports it, waits for the network, and tries again: after 1, 2, 4, 8, 16, then every 30 seconds while requests keep failing. The wait is part of the flow, so it stops when the screen leaves.

In tests, pass a `FakeConnectivityRepository` from `connectivity-testing` and switch `online`; `waits` counts how many times something waited for the network.

## Contribute

```bash
./gradlew check
```

See [CONTRIBUTING.md](CONTRIBUTING.md).
