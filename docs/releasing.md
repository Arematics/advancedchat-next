# Releasing

A release is a git tag. GitHub Actions builds it and publishes the mod and the plugins with the text of the changelog.

1. Look at the [supported versions](../README.md#supported-minecraft-versions) and remove those that are over.
2. For **each** of them, run the tests in the real game, they do not run on GitHub: `runReleaseJarTest` with OpenGL and
   Vulkan, with `-Pmods=old` and with a folder of common mods (`-Pmods=<folder>`). See
   [app-fabric](../app-fabric/README.md#tests-in-the-real-game). Then `runServersTest`
   for the plugins on [real servers](../app-fabric/README.md#with-real-servers), once with the new mod and once with the
   one released before.
3. Set `mod_version` in `gradle.properties` and run `scripts/compat-examples.sh`. Later versions are tested with what it
   writes, see [compatibility](compatibility.md).
4. Rename `## Unreleased` in `CHANGELOG.md` to `## <version>` and add a new empty one above.
5. Commit and push, then:

```bash
git tag v0.1.0
```

```bash
git push origin v0.1.0
```

The name of every mod and Paper plugin contains its Minecraft version. The versions come from the folders in `versions`, so
there is nothing to set in the pipeline. The Velocity plugin does not depend on Minecraft and exists once.

`release.yml` stops if tag, version and changelog do not belong together, or if the examples are missing.
Versions with a hyphen such as `0.2.0-beta.1` become a prerelease.

| Workflow | When | What |
|---|---|---|
| `build.yml` | Every push to `main`, pull requests, releases | Build, tests without the game, jars as a download |
| `release.yml` | Tags `v*` | Check, build, GitHub release with the mod and both plugins for every Minecraft version, upload to Modrinth |

Actions are pinned to a commit, since a tag of an action can be changed by others.

## Where to publish

| Place | State |
|---|---|
| GitHub Releases | Works with the tag: mod and Paper plugin for every Minecraft version, one Velocity plugin |
| CurseForge | Asks for a visible note on AI-made pictures that could mislead (December 2026). No automatic upload yet. |
| Modrinth | Uploads each file for its Minecraft version with all small updates if the secret `MODRINTH_TOKEN` (scope `VERSION_CREATE`) exists. Read below first. |

[Modrinth's rules](https://modrinth.com/legal/rules) (section 6, since August 2026) do not allow public projects whose
content is mainly the output of generative AI, nor AI-made icons, banners and other pictures. That describes this project.
Its [help page](https://support.modrinth.com/en/articles/16551575-disclosure-and-usage-of-ai) says that such projects can
in most cases still be unlisted. Ask their moderation before adding the token, describe honestly how the project is made and
turn on the note about AI-generated content. Screenshots of the game show the real mod, the logo is AI-made.

## Before the first public release

- [ ] Choose the final name and ids, changing them later breaks settings and servers
- [x] Tell the author of the community continuation of AdvancedChat about the project
- [ ] Try it on Windows and Linux, with other common mods and on public servers
- [ ] Turn on private vulnerability reports in the settings of the repository
