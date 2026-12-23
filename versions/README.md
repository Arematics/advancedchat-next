# versions

What differs between the Minecraft versions. Every folder is one version that is built, tested and released. Which ones that
are is decided in the [main README](../README.md#supported-minecraft-versions).

- `version.properties`: the versions of Minecraft, Fabric API and Paper
- `platform-mc`, `app-fabric`: classes and files that cannot be the same. Everything else is in the shared module.

A class here has the same name and the same methods in every folder. Keep them small: they only call the game, decisions
belong into shared code.

## A new Minecraft version

1. Copy the folder of the newest version, name the copy after the new one and change `version.properties`.
2. Fix what does not compile. If shared code does not compile, move only the call that differs into `versions`.
3. Compare the mixins with the new source of the game. The compiler does not check them.
4. Run the tests of [`app-fabric`](../app-fabric/README.md#tests-in-the-real-game) with OpenGL and Vulkan, and compare the
   pictures with those of the version before.
5. Add the version to the table in the main README, with the date six months after its release.
