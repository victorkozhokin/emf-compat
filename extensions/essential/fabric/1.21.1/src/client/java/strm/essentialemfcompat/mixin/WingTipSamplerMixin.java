package strm.essentialemfcompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dbrighthd.elytratrails.config.ModConfig;
import dbrighthd.elytratrails.rendering.Emitter;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import strm.essentialemfcompat.LegacyTrails;

import java.util.List;
import java.util.Map;

@Pseudo
@Mixin(value = WingTipSampler.class, remap = false)
public abstract class WingTipSamplerMixin {
    // Spelling from Contrails 1.4.7.5. The sampler always fills this separate snap cache.
    @Shadow public Map<Integer, List<Emitter>> gatherdTrailsThisFrameSnapCache;

    @WrapMethod(method = "getPlayerTrailEmitterPositions", require = 0)
    private List<Emitter> essentialemfcompat$replace(Player player, float partialTick, ModConfig config,
            Operation<List<Emitter>> original) {
        List<Emitter> found = original.call(player, partialTick, config);
        return LegacyTrails.replace(player, found, gatherdTrailsThisFrameSnapCache);
    }
}
