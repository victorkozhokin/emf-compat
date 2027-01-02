package strm.essentialemfcompat.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import strm.essentialemfcompat.WingCapture;

/** Tells the wing search which cosmetic Essential is drawing. Optional, like the hook in the cosmetics renderer. */
@Pseudo
@Mixin(targets = "gg.essential.model.ModelInstance")
public abstract class ModelInstanceMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void essentialemfcompat$begins(CallbackInfo ci) {
        WingCapture.modelBegins(this);
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0)
    private void essentialemfcompat$ends(CallbackInfo ci) {
        WingCapture.modelEnds(this);
    }
}
