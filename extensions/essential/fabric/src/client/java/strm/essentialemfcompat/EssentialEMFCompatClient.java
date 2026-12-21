package strm.essentialemfcompat;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import strm.emfcompat.core.ConfigRegistry;
import strm.emfcompat.core.EMFCompatConfig;

import java.util.Map;

public class EssentialEMFCompatClient implements ClientModInitializer {

    public static final String MOD_ID = "emf_compat_essential";

    public static final String KEY_ENABLED = "essential.enabled";
    public static final String KEY_METHOD = "essential.cosmetics.method";

    /** Essential's second pose setup runs, then the EMF pose is put back. */
    public static final double METHOD_RESTORE = 0;
    /** Essential's second pose setup is left out; the model still holds the EMF pose. */
    public static final double METHOD_SKIP = 1;

    @Override
    public void onInitializeClient() {
        EssentialMixins.add(); // if Essential was not in place yet at preLaunch
        EssentialMixins.checkTargets();
        // Core reads its file in its own client entrypoint. Either addon can initialize first.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            if (migrateEnabled(EMFCompatConfig.get().booleans)) EMFCompatConfig.save();
        });
        ConfigRegistry.section(MOD_ID, "Essential")
                .group(ConfigRegistry.DEFAULT_GROUP, null)
                .addBoolean(KEY_ENABLED, "Cosmetics follow EMF", true,
                        "On", "Essential cosmetics move with the EMF-animated player model.",
                        "Off", "Essential places cosmetics on the vanilla pose, as without this addon.")
                .addChoice(KEY_ENABLED, KEY_METHOD, "Method",
                        new double[]{METHOD_RESTORE, METHOD_SKIP},
                        new String[]{"Restore pose", "Skip setup"},
                        METHOD_RESTORE,
                        "Restore pose runs Essential's setup before restoring the animated pose. "
                                + "Skip setup omits that call. Try Restore pose if emotes or cosmetics look wrong.");
    }

    static boolean migrateEnabled(Map<String, Boolean> options) {
        Boolean old = options.get("essential.cosmetics");
        if (old == null || options.get(KEY_ENABLED) != null) return false;
        // Keep the old value available to players who switch back to the earlier addon.
        options.put(KEY_ENABLED, old);
        return true;
    }

    public static boolean cosmeticsFollowEmf() {
        return EMFCompatConfig.getBoolean(KEY_ENABLED, true);
    }

    public static boolean skipSetup() {
        return EMFCompatConfig.getNumber(KEY_METHOD, METHOD_RESTORE) == METHOD_SKIP;
    }
}
