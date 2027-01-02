package strm.essentialemfcompat.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import strm.essentialemfcompat.WingCapture;

import java.util.List;

/** ModelInstance queues the draw. Only the matching BedrockModel callback emits its vertices. */
@Pseudo
@Mixin(targets = "gg.essential.model.BedrockModel", remap = false)
public abstract class QueuedGeometryMixin {
    @Inject(method = "render$render", at = @At("HEAD"), require = 0)
    private static void essentialemfcompat$start(@Coerce Object state, @Coerce Object model, @Coerce Object entry,
            List<?> parts, @Coerce Object metadata, float time, @Coerce Object consumer, CallbackInfo ci) {
        WingCapture.geometryBegins(model);
    }

    @Inject(method = "render$render", at = @At("RETURN"), require = 0)
    private static void essentialemfcompat$end(CallbackInfo ci) {
        WingCapture.geometryEnds();
    }
}
