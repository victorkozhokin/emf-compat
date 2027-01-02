# EMF Compat: Essential

This Fabric addon helps [Essential](https://modrinth.com/mod/essential) cosmetics follow the player pose animated by [Entity Model Features](https://modrinth.com/mod/entity-model-features). It is intended for packs such as [Fresh Animations: Player Extension](https://modrinth.com/resourcepack/fa-player-extension), including setups with Touch'n Motion.

It also hides the elytra on a player who wears Essential wings, and lets [Elytra Contrails](https://modrinth.com/mod/elytra-contrails-mod) start its trails at the tips of those wings.

## Supported versions

Use the Fabric JAR for your exact Minecraft version. Elytra Contrails is optional.

| Minecraft | Java | Essential 1.5.3 cosmetics layer | Elytra Contrails |
|---|---|---|---|
| 1.21.1 | 21 | Reads the live player model | 1.4.7.5 |
| 1.21.11 | 21 | `render` with an avatar render state | 1.4.9 |
| 26.1.2 | 25 | `submit` with an avatar render state | 1.5.1 |
| 26.2 | 25 | `submit` with an avatar render state | 1.6.91 |
| 26.3 | 25 | `submit` with an avatar render state | 1.6.x |

## How it works

### Cosmetics on the animated pose

On 1.21.11 and newer, the living entity renderer poses the player model before it submits the layers. Essential calls `setupAnim` again before it reads the positions for hats, wings and other cosmetics. That extra call can reset an animated pose and leave a cosmetic behind when the player moves.

The addon acts inside Essential's player layer submission when the render state matches and EMF reports that the model has animations. Direct calls to the cosmetics renderer outside that submission keep their usual behavior.

On 1.21.1, Essential reads the existing player model pose directly. There is no extra call to correct, so that version only has the wings options.

### Wings and elytra

Essential draws its wings and the game draws the elytra on the same back. While a wings cosmetic is shown on a player, the addon leaves out the elytra. Only the look changes. The elytra stays in its slot and flies as before.

A cosmetic counts as wings only if it is in the Wings category and uses the WINGS slot. Some Back cosmetics, such as Warden Crawler, use that slot too. They keep the elytra.

### Trails

On 1.21.11 and newer, Elytra Contrails draws the flying player a second time, off screen, to find the tips of the elytra. The addon measures the Essential wings in the same draw and passes on the outermost corner on each side. On 1.21.1, it measures the wings during the visible draw. If no tip is found, the trails stay where the tips of the elytra would be.

Wings with two pairs leave four trails. The addon looks for exactly two parts on each side that begin near the body, reach about equally far, have a similar number of boxes and end apart from each other. Other wings leave two trails.

## Settings

Open **Essential** in the EMF Compat settings. The global EMF Compat switch also disables all of these.

- **Cosmetics follow EMF** is on by default. Turn it off to leave the extra setup unchanged. Not on 1.21.1.
- **Method** is **Restore pose** by default. It lets Essential run its setup, including any emote handling, then restores the position, rotation, scale and visibility of each model part. **Skip setup** omits the second call. Try Restore pose if an emote or cosmetic looks wrong. Not on 1.21.1.
- **Wings replace the elytra** is on by default. Turn it off to draw both.
- **Trails from the wing tips** is on by default. Turn it off to start the trails where the tips of the elytra would be.
- **Four trails for double wings** is on by default. Turn it off for two trails on all wings.

## Requirements

- Fabric and Fabric API for the same Minecraft version
- Entity Model Features 3.3.16 or later (3.3.11 or later on 26.3)
- EMF Compat Core 2.3.0 or later
- Essential for the cosmetics themselves. The addon can load without Essential.

Essential's loader can make its renderer available after the initial mixin selection. The addon registers its optional mixins when Essential is present at pre-launch or client initialization. This uses Mixin internals and may need updating if the loader or the renderer changes.

## Building

The five modules share their source and tests in `fabric/src`. From the repository root, run the following with JDK 25. Loom reads the Core JARs while it sets up the addon, so in a fresh checkout build Core first.

```sh
./gradlew --configure-on-demand :core-fabric-1.21.1:build :core-fabric-1.21.11:build :core-fabric-26.1.2:build :core-fabric-26.2:build :core-fabric-26.3:build
./gradlew --configure-on-demand :essential-fabric-1.21.1:build :essential-fabric-1.21.11:build :essential-fabric-26.1.2:build :essential-fabric-26.2:build :essential-fabric-26.3:build
```

When checking a new Essential release, verify that the typed layer method still calls the internal `render` overload and that the overload calls `PlayerModel.setupAnim` before reading the pose. On 1.21.1, check the queued geometry callback in `BedrockModel`. The optional injections can miss a changed target without failing the build. At startup the addon logs a warning if a renderer target is missing.
