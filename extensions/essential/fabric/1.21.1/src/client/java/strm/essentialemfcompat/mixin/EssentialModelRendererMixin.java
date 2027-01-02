package strm.essentialemfcompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import strm.essentialemfcompat.WingCapture;

/** Essential reads the live EMF pose on this version. There is no second setupAnim to suppress. */
@Pseudo
@Mixin(targets = "gg.essential.cosmetics.EssentialModelRenderer", remap = false)
public abstract class EssentialModelRendererMixin {
    @WrapMethod(method = {
            "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",
            "render(Lnet/minecraft/class_4587;Lnet/minecraft/class_4597;ILnet/minecraft/class_742;FFFFFF)V"
    }, require = 0)
    private void essentialemfcompat$draw(PoseStack stack, MultiBufferSource buffers, int light,
            AbstractClientPlayer player, float stride, float speed, float partialTick, float age,
            float yaw, float pitch, Operation<Void> original) {
        boolean measuring = WingCapture.begin(player, stack);
        try {
            original.call(stack, measuring ? WingCapture.record(buffers) : buffers, light,
                    player, stride, speed, partialTick, age, yaw, pitch);
            if (measuring) WingCapture.publish(player);
        } finally {
            if (measuring) WingCapture.finish();
        }
    }
}
