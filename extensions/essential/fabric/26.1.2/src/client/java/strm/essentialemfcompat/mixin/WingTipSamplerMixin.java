package strm.essentialemfcompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dbrighthd.elytratrails.ElytraTrailsClient;
import dbrighthd.elytratrails.config.ModConfig;
import dbrighthd.elytratrails.rendering.Emitter;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import strm.essentialemfcompat.WingCapture;
import strm.essentialemfcompat.WingEmitters;

import java.util.List;
import java.util.Map;

/** Contrails 1.5.1 returns the actual list and reads its settings from the client. */
@Pseudo
@Mixin(value = WingTipSampler.class, remap = false)
public abstract class WingTipSamplerMixin {
    @Shadow public Map<Integer, List<Emitter>> gatheredTrailsThisFrame;

    @WrapMethod(method = "getPlayerTrailEmitterPositions", require = 0)
    private List<Emitter> essentialemfcompat$fromEssentialWings(Avatar player, float partialTick,
            Operation<List<Emitter>> original) {
        boolean measure = WingCapture.startPlayer(player.isFallFlying());
        try {
            List<Emitter> found = original.call(player, partialTick);
            if (!measure || found == null || !WingCapture.unfolded()) return found;
            ModConfig config = ElytraTrailsClient.getConfig();
            return WingEmitters.replaceOrKeep(found, WingCapture.left(), WingCapture.right(),
                    WingCapture.lowerLeft(), WingCapture.lowerRight(),
                    config != null && config.alwaysSnapTrail ? gatheredTrailsThisFrame : null, player.getId());
        } finally {
            WingCapture.endPlayer(measure);
        }
    }
}
