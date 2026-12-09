# OpenDesign for Android

The open-source Claude Design alternative, on your phone.

OpenDesign is a local-first AI design workspace: describe a brief, lock a direction from a brand-grade design system, stream a real artifact into a sandboxed preview, critique it in chat, and export it. This Android build brings that workflow to arm64 phones.

![Home](screenshots/od-home.png) ![Preview](screenshots/od-preview.png)

## Features

- **Brief composer** with artifact types: prototype, website, mobile app, live dashboard, deck, image, video / HyperFrames, design system
- **24 design systems** (Linear, Stripe, Vercel, Airbnb, Spotify, Notion, Apple, Tesla, Miro, Figma, GitHub, Netflix and more) with DESIGN.md direction and tokens
- **12 composable skills**: web prototype, mobile app, dashboard, slide deck, landing page, poster, motion, wireframe, brand identity, email, docs
- **BYOK generation** through any OpenAI-compatible endpoint (OpenAI, DeepSeek, OpenRouter, custom) — your key stays on your device
- **On-device template engine** so the app works with no key and no network
- **Sandboxed preview** with desktop / tablet / mobile widths, chat critique + refine, code view
- **Projects stored on-device**, HTML export and share

## Download

Grab `OpenDesign.apk` from the [latest release](../../releases/latest). Android 10+ (arm64-v8a).

> Note: desktop coding-agent CLIs (Claude Code, Codex, Cursor…) cannot run inside an Android app, so generation runs through your BYOK endpoint or the on-device engine. Everything else — preview, projects, design systems, skills, export — works fully on-device.

## About

An independent Android build of the open-source [OpenDesign](https://github.com/nexu-io/open-design) workspace (Apache-2.0), converted with [CraftAnything](https://github.com/storytold/craft-anything) clean-room workflow. Made by Abu Saalim. Not an official OpenDesign app.

## Support

If this helped you, consider supporting:

- **UPI:** `aabu.x@fam`

  <img src="screenshots/upi-qr.png" width="180" alt="UPI QR">

- **USDT (TRON):** `TGWr6J4xzfiL5KaVVVuvNZm6CwMuyxZo7s`
- **Bitcoin:** `bc1qqwsdaa8juzrd698px252lh7t763seac5xy559h`

## License

Apache-2.0 — see [LICENSE](LICENSE) and [NOTICE](NOTICE).
