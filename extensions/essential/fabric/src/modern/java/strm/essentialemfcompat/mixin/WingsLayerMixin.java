package strm.essentialemfcompat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import strm.essentialemfcompat.EssentialEMFCompatClient;
import strm.essentialemfcompat.EssentialWings;
import strm.essentialemfcompat.WingCapture;

/**
 * Leaves the elytra out on a player who wears Essential wings, so the two pairs of wings are not drawn together.
 *
 * <p>The layer itself still runs and only draws into nothing: Essential notes the pose of the elytra in it, and some of
 * its cosmetics are fixed to that pose. Without it they would not be drawn either.
 */
@Mixin(WingsLayer.class)
public abstract class WingsLayerMixin {
    @ModifyVariable(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private SubmitNodeCollector essentialemfcompat$leaveOutElytra(SubmitNodeCollector given, PoseStack matrices,
            SubmitNodeCollector collector, int light, HumanoidRenderState state, float yaw, float pitch) {
        if (state.chestEquipment.isEmpty() || WingCapture.inPrivateDraw()
                || !EssentialEMFCompatClient.wingsReplaceElytra() || !EssentialWings.shownOn(state)) return given;
        return WingCapture.nowhere();
    }
}
