package strm.essentialemfcompat.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import strm.essentialemfcompat.WingCapture;

/**
 * Tells the wing search which part of the model is being drawn, for wings with two pairs. Optional: without it there is
 * one trail on each side. The method's name ends in a hash that Kotlin adds, so it is found by its beginning.
 */
@Pseudo
@Mixin(targets = "gg.essential.model.Bone")
public abstract class BoneMixin {
    @Inject(method = "/^render(-[\\w-]+)?$/", at = @At("HEAD"), require = 0)
    private void essentialemfcompat$begins(CallbackInfo ci) {
        WingCapture.boneBegins(this);
    }

    @Inject(method = "/^render(-[\\w-]+)?$/", at = @At("RETURN"), require = 0)
    private void essentialemfcompat$ends(CallbackInfo ci) {
        WingCapture.boneEnds(this);
    }
}
