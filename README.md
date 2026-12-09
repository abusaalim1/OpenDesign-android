# OpenDesign for Android

The open-source Claude Design alternative, on your phone.

A native Android (Kotlin + Jetpack Compose) port of [nexu-io/open-design](https://github.com/nexu-io/open-design) **v0.27.3** (Apache-2.0) — the same screens, flows, catalogs and generation logic, written in Android's language. Describe a brief, lock a direction from a real design system, stream an artifact into the preview, refine it in chat, and export it.

## What's inside

- **Home composer** exactly like desktop: "Let's create prototypes / slide decks / documents", artifact pills (Prototype · Motion design · Slide deck · Image · Document · HyperFrames · Website clone · Video · Audio · Live artifact · WebGL), design-system picker, BYOK execution switcher
- **152 real design systems** bundled from upstream — full `DESIGN.md`, color tokens and swatches for every one (Linear, Stripe, Vercel, Airbnb, Apple, Tesla, …)
- **169 real skills** bundled from upstream — full `SKILL.md` bodies, categories, triggers
- **Upstream prompt stack**: the actual `composeSystemPrompt` layers from `packages/contracts` (API-mode override, discovery directives + direction library, identity charter, DESIGN.md layer, SKILL.md layer, project metadata, deck framework) bundled verbatim and assembled the same way
- **BYOK generation** with upstream's provider catalogue: 33 known providers (Anthropic, OpenAI, OpenRouter, DeepSeek, Google Gemini, Azure, Ollama, SenseAudio, AIHubMix, …) across 7 wire protocols, streamed directly from your phone to the provider — your key never leaves the device except to that provider
- **Workspace**: chat + preview, file tabs, Preview/Code with editing, Desktop / Tablet 820×1180 / Mobile 390×844 viewports
- **Export**: standalone HTML, PDF (print), image, .zip
- **Projects stored on-device** — no account, no cloud
- Light-only UI with upstream's exact design tokens, Albert Sans + JiduMono Pro fonts and app icon

## Download

Grab `OpenDesign.apk` from the [latest release](../../releases/latest). Android 10+ (arm64-v8a).

## Honest limitations vs desktop

- Desktop coding-agent CLIs (Claude Code, Codex, Cursor…) cannot run inside an Android app, so generation is **BYOK only** — bring your own API key in Settings → Models & providers.
- Cloud/team features (workspaces, sharing, community publishing, marketplace sources, credits) need the OpenDesign service and are not in this port. Community shows the bundled upstream templates.
- Export is HTML / PDF / image / zip — no PPTX or MP4 rendering on-device. Image/video/audio briefs generate HTML artifacts with your BYOK model.
- MCP servers, connectors, automations and Orbit need the desktop daemon.

## Build

```bash
./gradlew :app:assembleRelease   # or any Gradle 8.13 + JDK 17 + Android SDK 35
```

Signing uses `OD_KEYSTORE`, `OD_STORE_PASSWORD`, `OD_KEY_ALIAS`, `OD_KEY_PASSWORD` environment variables; without them the release build is unsigned.

## About

An independent Android port of the open-source OpenDesign workspace, made by Abu Saalim. Not an official OpenDesign app. Upstream code and content remain under Apache-2.0 — see [LICENSE](LICENSE) and [NOTICE](NOTICE).

## Support

If this helped you, consider supporting:

- **UPI:** `aabu.x@fam`

  <img src="screenshots/upi-qr.png" width="180" alt="UPI QR">

- **USDT (TRON):** `TGWr6J4xzfiL5KaVVVuvNZm6CwMuyxZo7s`
- **Bitcoin:** `bc1qqwsdaa8juzrd698px252lh7t763seac5xy559h`

## License

Apache-2.0 — see [LICENSE](LICENSE) and [NOTICE](NOTICE).
