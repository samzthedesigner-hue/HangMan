# Hangman PWA (iOS-compatible)
A separate browser-based implementation of the existing Android Hangman game. The Android source and build workflow are not modified by this PWA.

## Run locally
Serve this directory over HTTP(S), for example:
`python3 -m http.server 8080` from the repository root, then open `http://localhost:8080/pwa/`.

## iPhone installation
Open the hosted PWA in Safari, choose Share → Add to Home Screen. HTTPS is required for service workers and offline caching.

## Included
- Existing 18 categories, 40 category/subcategory groups and the Android word list with original difficulty tiers.
- Solo gameplay, four difficulty levels, Continue, hint economy, scoring, coins, XP/levels, revive, sound, vibration, daily streaks, missions, achievements, stats/history and settings.
- Pass and Play for 2–4 players.
- Local Wi-Fi/hotspot multiplayer for 2–4 players using direct WebRTC data channels and manual offer/answer code exchange; no signalling server or internet matchmaking.
- Service-worker caching and device-local progress.

## Compatibility notes
The PWA does not change Android. iOS Safari does not expose the Bluetooth Classic RFCOMM socket interface used by the Android multiplayer implementation. Wi-Fi/hotspot play is provided as a separate browser-compatible local WebRTC data-channel connection: devices must be on the same Wi-Fi/hotspot and players exchange offer/answer codes manually. The connection uses no STUN server, signalling backend, online matchmaking or internet game server. This browser multiplayer is PWA-to-PWA only; it does not speak the Android app's existing TCP or Bluetooth protocol. Bluetooth remains unavailable in the iOS PWA. Browser/network combinations must still be tested on actual iPhones and Android devices.

## Checks
Run `npm test` from `pwa/`.
