# Contributing

This project is AI-managed: most changes are written by Claude from an issue and checked by a human. The most helpful
contribution is therefore a **precise issue**. Pull requests are welcome as well.

## Issues

Choose a template. What makes the difference:

- **Bugs:** steps that always lead to it, the exact message or chat format of the server, and `latest.log`.
- **Ideas:** the problem you have, and how you would notice that it is solved.
- One topic per issue. English or German.

Please remove private messages, addresses and tokens from logs and pictures before you upload them.

## Development

Start with [README](README.md#try-it-out) to run it and [docs/architecture.md](docs/architecture.md) for how it works. Every
module has a README with its rules.

```bash
scripts/install-owo.sh
```

```bash
./gradlew build
```

`build` runs all tests that do not need the game. Changes to what players see also need the
[tests in the real game](app-fabric/README.md#tests-in-the-real-game).

## Minecraft versions

Every change has to work for all [supported versions](README.md#supported-minecraft-versions), not only for the newest. Say
in the pull request which ones you have checked.

## Pull requests

- Explain what players notice and how you have checked it. Add a picture if something looks different.
- New behavior comes with a test. Texts are added in English **and** German.
- Do not copy code, texts or pictures from the original AdvancedChat mods. Their license (MPL-2.0) does not fit.
- Say if AI has written the change. That is fine here, hiding it is not.

The rules for the code are in [CLAUDE.md](CLAUDE.md), they apply to humans too.
