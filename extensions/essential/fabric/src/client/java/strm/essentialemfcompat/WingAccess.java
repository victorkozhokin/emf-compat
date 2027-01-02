package strm.essentialemfcompat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Lazy, all-or-nothing binding to Essential. A failed warm-up does not disable a later draw. */
final class WingAccess {
    @FunctionalInterface
    interface Types {
        Class<?> load(String name) throws ClassNotFoundException;
    }

    private final Types types;
    private final Class<?> livePlayer;
    private final Consumer<Throwable> report;
    private volatile Access access;
    private volatile boolean failed;

    WingAccess(Types types, Consumer<Throwable> report) {
        this(types, report, null);
    }

    WingAccess(Types types, Consumer<Throwable> report, Class<?> livePlayer) {
        this.livePlayer = livePlayer;
        this.types = types;
        this.report = report;
    }

    private record Access(Class<?> stateExt, Method getCosmetics, Constructor<?> live,
                          Method getManager, Method models, Method state,
                          Method hiddenParts, Method model, Method getCosmetic, Method locator, Method visible,
                          Method slot, Method slotId, Method categories, Method getId) {
        static Access find(Types types, Class<?> livePlayer) throws ReflectiveOperationException {
            Class<?> ext = livePlayer != null ? livePlayer : types.load("gg.essential.mixins.impl.client.model.PlayerEntityRenderStateExt");
            Class<?> manager = types.load("gg.essential.cosmetics.WearablesManager");
            Class<?> instance = types.load("gg.essential.model.ModelInstance");
            Class<?> cosmetic = types.load("gg.essential.network.cosmetics.Cosmetic");
            return new Access(ext,
                    livePlayer == null ? ext.getMethod("essential$getCosmetics") : null,
                    livePlayer == null ? null : types.load("gg.essential.cosmetics.CosmeticsRenderState$Live")
                            .getConstructor(livePlayer),
                    types.load("gg.essential.cosmetics.CosmeticsRenderState").getMethod("wearablesManager"),
                    manager.getMethod("getModels"),
                    manager.getMethod("getState"),
                    types.load("gg.essential.cosmetics.CosmeticsState").getMethod("getHiddenParts"),
                    instance.getMethod("getModel"),
                    instance.getMethod("getCosmetic"),
                    instance.getMethod("getLocator"),
                    types.load("gg.essential.cosmetics.state.WearableLocator").getMethod("getWearableVisible"),
                    cosmetic.getMethod("getSlot"),
                    types.load("gg.essential.mod.cosmetics.CosmeticSlot").getMethod("getId"),
                    cosmetic.getMethod("getCategories"),
                    cosmetic.getMethod("getId"));
        }

        boolean isWings(Object instance) throws ReflectiveOperationException {
            Object cosmetic = getCosmetic.invoke(instance);
            if (cosmetic == null) return false;
            Object equippedSlot = slot.invoke(cosmetic);
            // Some Back cosmetics occupy the wing slot. Only consult membership for wing candidates.
            return equippedSlot != null && EssentialWings.isWingSlot(slotId.invoke(equippedSlot))
                    && EssentialWings.hasWingsCategory(categories.invoke(cosmetic));
        }

        boolean shownOn(Object renderState) throws ReflectiveOperationException {
            if (!stateExt.isInstance(renderState)) return false;
            // 1.21.1 uses Essential's live visibility rules directly on the client player.
            Object cosmetics = live == null ? getCosmetics.invoke(renderState) : live.newInstance(renderState);
            // Null for an invisible player or a spectator, and with cosmetics switched off in the inventory.
            Object manager = cosmetics == null ? null : getManager.invoke(cosmetics);
            if (manager == null) return false;
            for (Object instance : ((Map<?, ?>) models.invoke(manager)).values()) {
                if (isWings(instance) && drawn(manager, instance)) return true;
            }
            return false;
        }

        /** False while an emote or another cosmetic hides the wings, or everything on the body. */
        private boolean drawn(Object manager, Object instance) throws ReflectiveOperationException {
            if (!(Boolean) visible.invoke(locator.invoke(instance))) return false;
            Object id = getId.invoke(getCosmetic.invoke(instance));
            Object hidden = ((Map<?, ?>) hiddenParts.invoke(state.invoke(manager))).get(id);
            if (hidden instanceof Set<?> parts) {
                for (Object part : parts) {
                    if (part instanceof Enum<?> name && name.name().equals("BODY")) return false;
                }
            }
            return true;
        }
    }

    /** Resolve optional methods during the first grounded probe. A later draw may retry. */
    void prepare() {
        if (failed || access != null) return;
        try {
            access();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unavailable) {
            // The real draw reports a persistent failure through fail().
        }
    }

    /** True if Essential draws a wings cosmetic on the player of this render state. */
    boolean shownOn(Object renderState) {
        if (failed) return false;
        try {
            return access().shownOn(renderState);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            fail(e);
            return false;
        }
    }

    /** True if this ModelInstance of Essential is a wings cosmetic. */
    boolean isWings(Object modelInstance) {
        if (failed) return false;
        try {
            return access().isWings(modelInstance);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            fail(e);
            return false;
        }
    }

    /** The geometry of a ModelInstance; another object once the player picks another variant. */
    Object modelOf(Object modelInstance) {
        try {
            return access().model.invoke(modelInstance);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            fail(e);
            return modelInstance;
        }
    }

    private Access access() throws ReflectiveOperationException {
        Access ready = access;
        return ready != null ? ready : resolve();
    }

    private synchronized Access resolve() throws ReflectiveOperationException {
        if (access == null) access = Access.find(types, livePlayer);
        return access;
    }

    private synchronized void fail(Throwable error) {
        if (failed) return;
        failed = true;
        report.accept(error);
    }
}
