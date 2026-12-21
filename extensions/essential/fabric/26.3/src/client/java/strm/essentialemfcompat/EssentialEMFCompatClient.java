package strm.essentialemfcompat;

import net.fabricmc.api.ClientModInitializer;
import strm.emfcompat.core.ConfigRegistry;
import strm.emfcompat.core.EMFCompatConfig;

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

    public static boolean cosmeticsFollowEmf() {
        return EMFCompatConfig.getBoolean(KEY_ENABLED, true);
    }

    public static boolean skipSetup() {
        return EMFCompatConfig.getNumber(KEY_METHOD, METHOD_RESTORE) == METHOD_SKIP;
    }
}
