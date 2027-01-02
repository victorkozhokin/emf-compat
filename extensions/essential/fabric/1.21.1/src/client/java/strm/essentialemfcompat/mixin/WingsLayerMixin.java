package strm.essentialemfcompat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import strm.essentialemfcompat.EssentialEMFCompatClient;
import strm.essentialemfcompat.EssentialWings;
import strm.essentialemfcompat.WingCapture;

@Mixin(ElytraLayer.class)
public abstract class WingsLayerMixin {
    // Contrails 1.4.7.5 collects its normal pair here. Suppress only the pixels.
    @ModifyVariable(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private MultiBufferSource essentialemfcompat$hide(MultiBufferSource given, PoseStack stack,
            MultiBufferSource buffers, int light, LivingEntity player, float stride, float speed,
            float partialTick, float age, float yaw, float pitch) {
        if (player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || !EssentialEMFCompatClient.wingsReplaceElytra() || !EssentialWings.shownOn(player)) return given;
        return WingCapture.nowhere();
    }
}
