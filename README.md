<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmLang: one language per player, for every UXM plugin" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-lang/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-lang%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-lang/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-lang/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmLang** keeps one language per player for the whole server, and for a network that shares a database. It
registers the language service uxmLib reads, so every UXM plugin on the server speaks the language a player chose
here. Players pick it with `/lang` or in the language window.

One jar, nothing else required. English, Turkish, German, Spanish, French, Portuguese and Russian ship with it.

**[Download](https://github.com/UXPLIMA/uxm-lang/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmlang)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-lang/issues)**

## What it does

### Pick once, read everywhere

<img src="docs/images/language.jpg" alt="The language window with seven flags and the follow my client button hovered" width="100%">

Each language is drawn with its flag and named the way its readers write it. A player who picks nothing reads the
language their client is set to, and `/lang reset` goes back to that. An operator can force one language for
everybody.

### Add a language with a file

The languages on offer are the message files in `messages/`; adding a file adds the language, and every other UXM
plugin's files work the same way.

### Across a network

The choice is a row in the database, read while the player logs in, so every server on the same database knows it
before the player's first message. With Redis a change reaches the server a player is already on at once. A lost
message costs nothing, because the row is the truth.

## Install

Download `uxmLang-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-lang/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmlang).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
