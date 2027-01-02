# EMF Compat: Essential — Changelog

## 1.0.1

- Added Fabric 1.21.1.
- Essential wings replace the elytra while they are shown. A cosmetic counts as wings only with both the Wings category and the WINGS slot, so Back cosmetics such as Warden Crawler keep the elytra and its usual trails.
- With Elytra Contrails installed, the trails start at the moving tips of the Essential wings. Wings with two pairs leave four trails.
- Added the options Wings replace the elytra, Trails from the wing tips and Four trails for double wings.
- Raised the Entity Model Features requirement to 3.3.16 on 1.21.11, 26.1.2 and 26.2.

## 1.0.0

- Added a Fabric addon for Minecraft 1.21.11, 26.1.2, 26.2 and 26.3 that keeps Essential cosmetics aligned with EMF player animations.
- Added the Cosmetics follow EMF switch and a choice between Restore pose and Skip setup.
- Scoped both hooks to Essential's cosmetics layer. Restore pose reuses the model's part list and saves transforms in a buffer owned by that renderer.
