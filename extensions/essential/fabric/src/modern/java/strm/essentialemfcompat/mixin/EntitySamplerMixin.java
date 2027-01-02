package strm.essentialemfcompat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dbrighthd.elytratrails.config.pack.ResolvedSampleSettings;
import dbrighthd.elytratrails.rendering.WingTipSampler;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import strm.essentialemfcompat.WingCapture;

@Pseudo
@Mixin(WingTipSampler.class)
public abstract class EntitySamplerMixin {
    /** The mod's search for trail bones in a pack's player model: another private draw, left as it is. */
    @WrapMethod(method = "getEntityTrailEmitterPositions", require = 0)
    private WingTipSampler.EntityEmitters essentialemfcompat$privateDraw(Entity entity, float partialTick,
            ResolvedSampleSettings settings, Operation<WingTipSampler.EntityEmitters> original) {
        WingCapture.enter();
        try {
            return original.call(entity, partialTick, settings);
        } finally {
            WingCapture.leave();
        }
    }
}
