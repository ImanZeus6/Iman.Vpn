# IMAN VPN — Android project (Alpha 0.1)

An open-source Android VPN client project focused on user-controlled configuration import, encrypted local profile storage, and a transparent path toward integrating Xray and sing-box.

> **Important truth-in-labeling:** This repository is currently a buildable client foundation, NOT a functioning VPN tunnel. It does not contain an integrated Xray or sing-box engine, and the Connect control is deliberately disabled. Building this project produces an APK for testing the profile manager only. Do not distribute it as a working VPN until both engine adapters and real-device traffic tests are completed.

## Included now

- Android/Kotlin + Jetpack Compose application shell.
- Import of VLESS, VMess, Trojan, Shadowsocks, SOCKS and HTTP URI links.
- Basic Base64 subscription payload decoding.
- Nine user-supplied HTTPS raw-GitHub sources preloaded as optional import presets (their availability and safety are not guaranteed).
- HTTPS-only subscription fetching with timeouts and a 2 MB response cap.
- Duplicate filtering.
- AES-256-GCM encrypted profile file using a non-exportable Android Keystore key.
- GitHub Actions workflow: unit tests, debug APK build, and artifact upload.
- Connect action remains disabled rather than pretending a VPN is active.

## Not implemented yet (release blockers)

1. Xray Android native engine adapter (libv2ray / Xray core).
2. sing-box libbox adapter and its required platform callbacks.
3. A single foreground Android `VpnService` lifecycle that hands the TUN file descriptor to exactly one engine.
4. Profile conversion/validation for each supported URI scheme and engine-specific config generation.
5. Connectivity probes, throughput sampling, smart selection, network handover, bounded reconnect, DNS leak tests, IPv6 handling, and kill-switch behavior.
6. Instrumented tests on real Android devices and representative Iranian mobile/Wi-Fi networks.

Never run Xray and sing-box simultaneously on the same TUN. AUTO must select one engine, validate the profile with that engine, then start one tunnel owner.

## Build in GitHub

1. Create a public or private repository named `IMAN-VPN`.
2. Upload the **contents** of this folder (not the ZIP file itself) to the repository root.
3. Commit to `main`.
4. Open **Actions → Android build**. Wait for the workflow to finish.
5. Open the successful run and download artifact `iman-vpn-debug-apk`.

The first build may take several minutes. The workflow compiles the profile-manager alpha only; it does not activate a proxy tunnel.

## Local build

Requires JDK 17, Android SDK platform 35, and Gradle 8.9:

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Upstream engine references

- Xray Android binding: https://github.com/2dust/AndroidLibXrayLite (LGPL-3.0)
- Android client integration reference: https://github.com/2dust/v2rayNG (GPL-3.0)
- sing-box Android library: https://github.com/singbox-android/libbox
- Official Android VPN API: https://developer.android.com/develop/connectivity/vpn

Before redistributing native libraries or adapting upstream code, preserve notices and comply with each component's license. Do not copy GPL code into a differently licensed project without adopting compatible terms.

## Security notes

- Do not commit subscription URLs, UUIDs, passwords, private keys, or release signing keys.
- The nine bundled community feeds are third-party sources and are not audited or guaranteed; imported nodes are untrusted operators: they may observe destination metadata and may log traffic. HTTPS protects content in transit to HTTPS websites, not all metadata.
- Subscription updates are restricted to HTTPS. Treat remote subscription content as untrusted input.
- No telemetry or analytics SDK is included.

## Roadmap to a real release

Engine integration must be done against pinned, reviewed upstream versions. The sing-box Android library publishes a Gradle artifact; the Xray Android binding is commonly built from source using gomobile. Their APIs and lifecycle requirements are not interchangeable. The next engineering milestone is a tested engine adapter contract, not enabling the UI button prematurely.
