# EMF Compat: Essential

This Fabric addon helps [Essential](https://modrinth.com/mod/essential) cosmetics follow the player pose animated by [Entity Model Features](https://modrinth.com/mod/entity-model-features). It is intended for packs such as [Fresh Animations: Player Extension](https://modrinth.com/resourcepack/fa-player-extension), including setups with Touch'n Motion.

## How it works

The living entity renderer poses the player model before it submits the layers. Essential calls `setupAnim` again before it reads the positions for hats, wings and other cosmetics. That extra call can reset an animated pose and leave a cosmetic behind when the player moves.

The addon acts inside Essential's player layer submission when the render state matches and EMF reports that the model has animations. Direct calls to the cosmetics renderer outside that submission keep their usual behavior.

## Settings

Open **Essential** in the EMF Compat settings.

- **Cosmetics follow EMF** is on by default. Turn it off to leave the extra setup unchanged. The global EMF Compat switch also disables this feature.
- **Restore pose** is the default method. It lets Essential run its setup, including any emote handling, then restores the position, rotation, scale and visibility of each model part.
- **Skip setup** omits the second call. Try Restore pose if an emote or cosmetic looks wrong.

## Requirements

- Minecraft 26.3 with Fabric and Fabric API
- Entity Model Features and EMF Compat Core 2.3.0 or later
- Essential for the cosmetics themselves. The addon can load without Essential.

Essential's loader can make its renderer available after the initial mixin selection. The addon registers its optional mixin when Essential is present at pre-launch or client initialization. This uses Mixin internals and may need updating if the loader or the renderer changes.
