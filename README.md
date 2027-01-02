# EMF Compat

A modular, client-side compatibility framework for **Minecraft** that lets poses added by other mods survive **[Entity Model Features](https://modrinth.com/mod/entity-model-features)** player animations.

Resource-pack animations through EMF override everything the player model does, so poses from other mods — swinging a weapon, carrying a chest, aiming a gun, sitting down — disappear. Each addon here fixes that for one mod, while leaving the rest of the body animated by the pack.

**[EMF Compat Core](core/README.md)** is the shared piece every addon needs, and holds the settings screen for all of them.

## Addons

| Addon                                                            | Makes these work with EMF | Modrinth                                                                | CurseForge |
|------------------------------------------------------------------|---|-------------------------------------------------------------------------|------------|
| [Touch'n Motion](extensions/touch_n_motion/README.md)            | Foot IK, balance, environmental interactions, cockpit controls and everyday gestures | [link](https://modrinth.com/project/touch-and-motion) | [link](https://www.curseforge.com/minecraft/mc-mods/touch-and-motion) |
| [Better Combat](extensions/better_combat/README.md)              | Weapon swings, attack poses, RPG Series spellcasting | [link](https://modrinth.com/project/emf-compat-better-combat)           | [link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-better-combat)   |
| [Carry On](extensions/carryon/README.md)                         | Carrying blocks, chests and mobs | [link](https://modrinth.com/project/emf-compat-carry-on)                |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-carry-on)            |
| [Create](extensions/create/README.md)                            | Skyhook, grappling hooks, handles, jetpacks, physics objects | [link](https://modrinth.com/project/emf-compat-create)                  |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-create)            |
| [Essential](extensions/essential/README.md)                      | Essential cosmetics (hats, wings, back items) on animated models, trails from Essential wings | not published yet | not published yet |
| [Exposure](extensions/exposure/README.md)                        | Photos, selfies and tripod cameras | [link](https://modrinth.com/project/emf-compat-exposure)                |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-exposure)            |
| [Gliders](extensions/gliders/README.md)                          | Paragliders, Gliders, Reliable Gliders | [link](https://modrinth.com/project/emf-compat-gliders)                 |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-gliders)            |
| [Hackers 'n Slashers](extensions/hackers_and_slashers/README.md) | Attacks, blocks, rolls and weapon stances | [link](https://modrinth.com/project/emf-compat-hackers-n-slashers)      |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-hackers-n-slashers)            |
| [Immersive Melodies](extensions/immersive_melodies/README.md)    | Playing instruments | [link](https://modrinth.com/project/emf-compat-immersive-melodies)      |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-immersive-melodies)            |
| [Iron's Spells 'n Spellbooks](extensions/iron_spells/README.md)  | Spellcasting poses | [link](https://modrinth.com/project/emf-compat-irons-spells-n-spellbooks) |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-irons-spells-n-spellbooks)           |
| [Not Enough Animations](extensions/nea/README.md)                | Eating, rowing, riding, petting and more | [link](https://modrinth.com/project/emf-compat-not-enough-animations)   |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-not-enough-animations)           |
| [ParCool](extensions/parcool/README.md)                          | Vaults, wall runs, rolls, climbing | [link](https://modrinth.com/project/emf-compat-parcool)                 |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-parcool)            |
| [Quark](extensions/quark/README.md)                              | Quark emotes | [link](https://modrinth.com/project/emf-compat-quark)                   |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-quark)            |
| [Supplementaries](extensions/supplementaries/README.md)          | Flute, slingshot, bubble blower | [link](https://modrinth.com/project/emf-compat-supplementaries)         |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-supplementaries)            |
| [TACZ](extensions/tacz/README.md)                                | Holding, aiming and reloading guns | [link](https://modrinth.com/project/emf-compat-tacz)                    |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-tacz)            |
| [Take a Seat](extensions/takeaseat/README.md)                    | Sitting on chairs and benches | [link](https://modrinth.com/project/emf-compat-take-a-seat)             |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-take-a-seat)            |
| [WATUT](extensions/watut/README.md)                              | Typing, menu and idle status poses | [link](https://modrinth.com/project/emf-compat-watut)                   |[link](https://www.curseforge.com/minecraft/mc-mods/emf-compat-watut)            |
## Build

```bash
./gradlew build
```

Built jars are placed in `upload/<Project>/<loader>/<minecraft-version>/`.

## License

[GPL-3.0](LICENSE), with one exception: the Fresh Animations: Player Extension files inside the ParCool addon's optional pack (`extensions/parcool/**/resourcepacks/parcool_animations`) belong to FreshLX and stay under [Fresh Animations' terms](https://modrinth.com/resourcepack/fresh-animations) - see that pack's `credits.txt`.
