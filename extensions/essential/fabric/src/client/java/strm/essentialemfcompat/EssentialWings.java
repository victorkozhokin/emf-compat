package strm.essentialemfcompat;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Asks Essential whether a player wears wings. Essential is not on the compile path (its code is only added when the
 * game starts), so its methods are looked up by name. If one is missing, this says "no wings" from then on, with one
 * line in the log, and the elytra and its trails stay as they are without this addon.
 */
public final class EssentialWings {
    private static final String WINGS = "WINGS";
    private static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("essential")
            || FabricLoader.getInstance().isModLoaded("essential-container");

    private static final WingAccess ACCESS = new WingAccess(
            name -> Class.forName(name, false, EssentialWings.class.getClassLoader()),
            error -> LoggerFactory.getLogger("EMF Compat: Essential")
                    .warn("Could not ask Essential for wings; the elytra is drawn as usual ({})", error.toString()),
            PlayerCosmetics.LIVE_PLAYER);

    private EssentialWings() {}

    static void prepare() {
        if (INSTALLED) ACCESS.prepare();
    }

    /** True if Essential draws a wings cosmetic on this player. */
    public static boolean shownOn(Object renderState) {
        return INSTALLED && PlayerCosmetics.PLAYER.isInstance(renderState) && ACCESS.shownOn(renderState);
    }

    static boolean isWings(Object modelInstance) {
        return ACCESS.isWings(modelInstance);
    }

    static Object modelOf(Object modelInstance) {
        return ACCESS.modelOf(modelInstance);
    }

    static boolean isWingSlot(Object slotId) {
        return WINGS.equals(slotId);
    }

    static boolean hasWingsCategory(Object categories) {
        return categories instanceof Map<?, ?> membership && membership.containsKey(WINGS);
    }
}
