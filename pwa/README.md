# Hangman PWA (Android + iPhone)

One responsive, installable PWA codebase supports Android phones/tablets and iPhone/iPad. The existing Android APK, Android source, and Android build workflow remain untouched.

## Installation

- **Android:** Open the hosted PWA in Chrome (or another supported browser). Use the browser's Install app prompt, or menu → Install app / Add to Home screen.
- **iPhone/iPad:** Open the hosted PWA in Safari, choose Share → Add to Home Screen.
- HTTPS is required for service workers and offline caching. The app adapts its installation instructions to the device/browser.

## Included Android-game features

- Existing 18 categories, 40 category/subcategory groups and Android word bank with original difficulty tiers.
- Solo gameplay, four difficulty levels, Continue, hints, scoring, coins, XP/levels, revive, sound, vibration, daily streaks, missions, achievements, stats/history and settings.
- Pass and Play for 2–4 players on one device.
- Local Wi-Fi/hotspot multiplayer for 2–4 PWA devices using direct WebRTC data channels and manual offer/answer code exchange. No signalling server, online matchmaking or internet game server.
- Offline service-worker caching and device-local progress.

## Multiplayer compatibility boundaries

- **Pass and Play** works without any connection and is the fallback whenever PWA network multiplayer cannot be established or is lost.
- **Bluetooth Classic:** The Android APK's multiplayer uses Bluetooth Classic/RFCOMM. Browser PWAs cannot access that socket interface, so Bluetooth multiplayer remains an APK-only capability. The APK is not modified.
- **PWA Wi-Fi/hotspot:** The browser implementation uses WebRTC and is currently PWA-to-PWA. It does not speak the APK's existing TCP/DNS-SD or Bluetooth protocol, so Android APK ↔ PWA multiplayer is not supported without changing the APK or introducing a separate compatible bridge. No such APK change or online relay is included.
- Actual Android and iPhone device/network testing is still required for WebRTC connectivity across browser and hotspot combinations.

## Run locally

Serve the repository over HTTP(S), for example:
`python3 -m http.server 8080` from the repository root, then open `http://localhost:8080/pwa/`.

## Checks

Run `npm test` from `pwa/`.

## Install Hangman

Users should install from the hosted Hangman website, not from the ZIP files attached to GitHub Releases.

- **Android:** Open the website in Chrome and tap the visible **Install** button. Confirm the browser's install prompt.
- **iPhone/iPad:** Open the website in Safari, tap **Install**, then follow the short Add to Home Screen steps. iOS requires the user to confirm this action in Safari's Share menu.

The Android and iPhone release ZIPs are optional source-distribution packages. They are not directly installable app files.
