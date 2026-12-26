package strm.emfcompat.tacz;

import com.tacz.guns.api.item.IGun;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;
import traben.entity_model_features.EMFAnimationApi;

/**
 * Keeps TACZ's first-person gun arms free of resource-pack animations.
 */
public final class TACZAnimationHook extends EMFAnimationApi.EMFAnimationHook {

    public static void register() {
        try {
            EMFAnimationApi.registerAnimationHook(new TACZAnimationHook());
        } catch (Throwable t) {
            LoggerFactory.getLogger("emf_compat").warn(
                    "[EMF Compat: TACZ] could not register the EMF animation hook", t);
        }
    }

    @Override
    public boolean onAnimationStart(AnimationContext context, boolean isCancelledByHook) {
        if (!TACZEMFCompat.isEnabled()) return true;
        var state = context.activeState();
        if (state == null || !state.isFirstPersonHand()) return true;

        var player = Minecraft.getInstance().player;
        // Use the actual hand render pass, not the camera mode: a first-person body
        // mod can still render the full player model and should retain its animations.
        return player == null || !player.getUUID().equals(state.uuid())
                || IGun.getIGunOrNull(player.getMainHandItem()) == null;
    }
}
