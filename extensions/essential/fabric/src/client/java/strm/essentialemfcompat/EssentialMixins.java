package strm.essentialemfcompat;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/**
 * Adds essential_emf_compat.essential.mixins.json (the hook in Essential's cosmetics renderer) once Essential is in
 * the game. Essential's loader puts the mod ("essential") and its jar in place in its own preLaunch entrypoint,
 * after Mixin has read the mixin configs, so a config naming Essential's classes from the start never finds them.
 * This runs in preLaunch when Essential is already there, otherwise at the start of the client entrypoint, and has
 * Mixin read the new config at once, the way Essential's loader does it for its own configs. Essential's cosmetics
 * renderer is only loaded later, when entity renderers are made.
 */
public class EssentialMixins implements PreLaunchEntrypoint {
    private static final Logger LOG = LoggerFactory.getLogger("EMF Compat: Essential");
    private static final String CONFIG = "essential_emf_compat.essential.mixins.json";
    private static boolean queued;
    private static boolean selected;

    @Override
    public void onPreLaunch() {
        add();
    }

    static void checkTargets() {
        if (!selected) return;
        try {
            String missing = EssentialTargets.missing();
            if (missing != null) {
                LOG.warn("Missing Essential cosmetics hook target ({}). Cosmetics may not follow EMF.", missing);
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not verify Essential's cosmetics renderer ({})", e.toString());
        }
    }

    /** Adds the config if Essential is installed and it has not been added yet. */
    public static synchronized void add() {
        if (selected || !FabricLoader.getInstance().isModLoaded("essential")) return;
        try {
            if (!queued) {
                Mixins.addConfiguration(CONFIG);
                queued = true;
            }
            Object transformer = MixinEnvironment.getDefaultEnvironment().getActiveTransformer();
            Field processorField = transformer.getClass().getDeclaredField("processor");
            processorField.setAccessible(true);
            Object processor = processorField.get(transformer);
            Method select = processor.getClass().getDeclaredMethod("select", MixinEnvironment.class);
            select.setAccessible(true);
            select.invoke(processor, MixinEnvironment.getDefaultEnvironment());
            selected = true;
            LOG.info("Registered Essential cosmetics mixin configuration");
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("Could not select the Essential cosmetics mixin configuration ({})", e.toString());
        }
    }
}
