# EMF Compat: Essential

This Fabric addon helps [Essential](https://modrinth.com/mod/essential) cosmetics follow the player pose animated by [Entity Model Features](https://modrinth.com/mod/entity-model-features). It is intended for packs such as [Fresh Animations: Player Extension](https://modrinth.com/resourcepack/fa-player-extension), including setups with Touch'n Motion.

## Supported versions

Use the Fabric JAR for your exact Minecraft version.

| Minecraft | Java | Essential 1.5.3 cosmetics layer |
|---|---|---|
| 1.21.11 | 21 | `render` with an avatar render state |
| 26.1.2, 26.2, 26.3 | 25 | `submit` with an avatar render state |

On **1.21.1**, Essential 1.5.3 reads the existing player model pose directly. It does not repeat the animation setup that this addon addresses, so there is no addon JAR for that version.

## How it works

The living entity renderer poses the player model before it submits the layers. Essential calls `setupAnim` again before it reads the positions for hats, wings and other cosmetics. That extra call can reset an animated pose and leave a cosmetic behind when the player moves.

The addon acts inside Essential's player layer submission when the render state matches and EMF reports that the model has animations. Direct calls to the cosmetics renderer outside that submission keep their usual behavior.

## Settings

Open **Essential** in the EMF Compat settings.

- **Cosmetics follow EMF** is on by default. Turn it off to leave the extra setup unchanged. The global EMF Compat switch also disables this feature.
- **Restore pose** is the default method. It lets Essential run its setup, including any emote handling, then restores the position, rotation, scale and visibility of each model part.
- **Skip setup** omits the second call. Try Restore pose if an emote or cosmetic looks wrong.

## Requirements

- Fabric and Fabric API for the same Minecraft version
- Entity Model Features 3.3.2 or later (3.3.11 or later on 26.3)
- EMF Compat Core 2.3.0 or later
- Essential for the cosmetics themselves. The addon can load without Essential.

Essential's loader can make its renderer available after the initial mixin selection. The addon registers its optional mixin when Essential is present at pre-launch or client initialization. This uses Mixin internals and may need updating if the loader or the renderer changes.

## Building

The four modules share their source and tests in `fabric/src`. From the repository root, run the following with JDK 25.

```sh
./gradlew --configure-on-demand :essential-fabric-1.21.11:build :essential-fabric-26.1.2:build :essential-fabric-26.2:build :essential-fabric-26.3:build
```

When checking a new Essential release, verify that the typed layer method still calls the internal `render` overload and that the overload calls `PlayerModel.setupAnim` before reading the pose. The two optional injections can miss a changed target without failing the build.
