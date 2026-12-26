package strm.emfcompat.parcool.mixin;

import com.alrex.parcool.common.action.impl.Slide;
import com.alrex.parcool.common.attachment.common.Parkourability;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import strm.emfcompat.parcool.EMFCompatParCoolMod;
import traben.entity_model_features.models.animation.math.variables.VariableRegistry;
import traben.entity_model_features.models.animation.state.EMFState;

import java.util.function.BooleanSupplier;

@Mixin(value = VariableRegistry.class, remap = false)
public abstract class ParCool3CrawlVariableMixin {

    @ModifyArgs(method = "<init>", at = @At(value = "INVOKE", target =
            "Ltraben/entity_model_features/models/animation/math/variables/VariableRegistry;registerSimpleBoolVariable(Ljava/lang/String;Ljava/util/function/BooleanSupplier;)V"))
    private void emfcompat$distinguishSlideFromCrawl(Args args) {
        if (!"is_crawling".equals(args.get(0))) return;
        BooleanSupplier original = args.get(1);
        args.set(1, (BooleanSupplier) () -> {
            if (!original.getAsBoolean()) return false;
            if (!EMFCompatParCoolMod.isEnabled() || !(EMFState.emfEntity() instanceof Player player)) return true;
            Parkourability ability = Parkourability.get(player);
            Slide slide = ability == null ? null : ability.get(Slide.class);
            return slide == null || !slide.isDoing();
        });
    }
}
