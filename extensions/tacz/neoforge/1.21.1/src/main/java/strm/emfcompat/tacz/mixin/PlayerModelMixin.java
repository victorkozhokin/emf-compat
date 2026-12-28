package strm.emfcompat.tacz.mixin;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import strm.emfcompat.core.BodyStates;
import strm.emfcompat.core.PoseManager;
import strm.emfcompat.core.PoseSnapshot;
import strm.emfcompat.tacz.TACZEMFCompat;
import strm.emfcompat.tacz.compat.TACZCompat;

import java.util.HashMap;
import java.util.Map;

/**
 * Captures TACZ gun arm poses right after PlayerAnimator (copyFrom ordinal 0)
 * and sleeve/jacket copyFrom calls (ordinal 4), strictly BEFORE any @At("TAIL")
 * or @At("RETURN") mixins (such as FiguraXEMF Bridge) can trigger EMF animations.
 */
@Mixin(value = PlayerModel.class, priority = 2050)
public class PlayerModelMixin {

    @Unique
    private static final String SOURCE = "tacz";

    @Inject(
            method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/geom/ModelPart;copyFrom(Lnet/minecraft/client/model/geom/ModelPart;)V",
                    ordinal = 4,
                    shift = At.Shift.AFTER
            )
    )
    private void tacz$captureGunPose(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                     float ageInTicks, float netHeadYaw, float headPitch,
                                     CallbackInfo ci) {
        if (!(entity instanceof AbstractClientPlayer player)) {
            return;
        }
        if (ageInTicks == 0 || TACZCompat.isFirstPersonHand(player)) {
            return;
        }

        boolean active = TACZCompat.isGunPoseActive(player);
        if (active) {
            BodyStates.set(player.getUUID(), BodyStates.HOLDING_GUN, 1f, BodyStates.Part.ARMS);
            float aim = TACZCompat.aimingProgress(player);
            if (aim > 0f) {
                BodyStates.set(player.getUUID(), BodyStates.AIMING, aim,
                        BodyStates.Part.ARMS, BodyStates.Part.TORSO, BodyStates.Part.HEAD);
            } else {
                BodyStates.clear(player.getUUID(), BodyStates.AIMING);
            }
        } else {
            BodyStates.clear(player.getUUID(), BodyStates.HOLDING_GUN);
            BodyStates.clear(player.getUUID(), BodyStates.AIMING);
        }

        if (!TACZEMFCompat.isEnabled() || !active) {
            PoseManager.clearPoses(player.getUUID(), SOURCE);
            return;
        }

        @SuppressWarnings("unchecked")
        PlayerModel<AbstractClientPlayer> model = (PlayerModel<AbstractClientPlayer>) (Object) this;

        boolean paExpected = TACZCompat.isPlayerAnimatorPosingHead(player);
        boolean paActive = paExpected && TACZCompat.isPlayerAnimatorActuallyActive(player);

        if (paExpected && !paActive) {
            TACZCompat.applyVanillaFallbackPose(player, model);
        }

        Map<String, PoseSnapshot> parts = null;
        if (paActive) {
            parts = new HashMap<>();
            parts.put("head", new PoseSnapshot(model.head, true));
        }

        Vector3f bodyBase = TACZEMFCompat.isBodyFollow()
                ? new Vector3f(model.body.x, model.body.y, model.body.z)
                : null;
        PoseManager.savePoses(
                player.getUUID(), SOURCE,
                new PoseSnapshot(model.leftArm),
                new PoseSnapshot(model.rightArm),
                parts,
                bodyBase
        );
    }
}
