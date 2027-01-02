package strm.essentialemfcompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import strm.essentialemfcompat.CosmeticPose;
import strm.essentialemfcompat.EssentialEMFCompatClient;
import strm.essentialemfcompat.WingCapture;
import traben.entity_model_features.EMFAnimationApi;

/**
 * Essential's cosmetics layer poses the player model again before it reads the part positions.
 * This keeps the EMF pose through that call, either by putting it back afterwards or, if the
 * player chose so, by leaving the call out. Essential is closed source and changes between
 * releases, so the injection is optional: if the call is not found, Essential keeps its own
 * behaviour and nothing else is affected.
 */
@Pseudo
@Mixin(targets = "gg.essential.cosmetics.EssentialModelRenderer")
public abstract class EssentialModelRendererMixin {
    @Unique private AvatarRenderState essentialemfcompat$submitting;
    @Unique private CosmeticPose essentialemfcompat$pose;

    // Essential also calls render directly for previews and first-person arms. Only its
    // player layer submission follows the setup already performed by LivingEntityRenderer.
    // The typed override is called render in Essential 1.5.3 on 1.21.11 and submit on 26.x.
    // Always use its full descriptor to exclude the bridge and the internal render overload.
    @WrapMethod(method = {
            "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            // Essential is loaded after Loom remapping. Include its production Fabric descriptor.
            "render(Lnet/minecraft/class_4587;Lnet/minecraft/class_11659;ILnet/minecraft/class_10055;FF)V",
            "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V"
    }, require = 0)
    private void essentialemfcompat$submit(PoseStack matrices, SubmitNodeCollector collector, int light,
                                            AvatarRenderState state, float yaw, float pitch, Operation<Void> original) {
        AvatarRenderState previous = essentialemfcompat$submitting;
        essentialemfcompat$submitting = state;
        try {
            original.call(matrices, WingCapture.collector(collector, matrices, state), light, state, yaw, pitch);
        } finally {
            essentialemfcompat$submitting = previous;
        }
    }

    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/player/PlayerModel;setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V"
            ),
            require = 0
    )
    private void essentialemfcompat$keepEmfPose(PlayerModel model, AvatarRenderState state, Operation<Void> original) {
        if (state == null || state != essentialemfcompat$submitting
                || !EssentialEMFCompatClient.cosmeticsFollowEmf() || !EMFAnimationApi.isModelAnimatedByEMF(model)) {
            original.call(model, state);
            return;
        }
        if (EssentialEMFCompatClient.skipSetup()) return;
        if (essentialemfcompat$pose == null) essentialemfcompat$pose = new CosmeticPose();
        essentialemfcompat$pose.runKeepingPose(model, () -> original.call(model, state));
    }
}
