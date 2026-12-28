package strm.emfcompat.tacz.compat;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.other.ThirdPersonManager;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.compat.playeranimator.PlayerAnimatorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Bridges both official TACZ 1.2.0+ (1.21.1) and legacy MUKSC 1.21.1 builds.
 */
public final class TACZCompat {

    private static final Method IS_FIRST_PERSON_HAND;
    private static final boolean OFFICIAL_ANIM_CONTEXT;
    private static final Method PA_GET_ANIMATION;
    private static final Method PA_IS_ACTIVE;

    static {
        Method fpMethod = null;
        try {
            Class<?> ctx = Class.forName("com.tacz.guns.client.animation.third.AnimationRenderContext");
            fpMethod = ctx.getMethod("isFirstPersonHand", Object.class);
        } catch (Throwable ignored) {
        }
        IS_FIRST_PERSON_HAND = fpMethod;
        OFFICIAL_ANIM_CONTEXT = (fpMethod != null);

        Method getAnim = null;
        Method isAct = null;
        try {
            Class<?> animatedPlayer = Class.forName("dev.kosmx.playerAnim.impl.IAnimatedPlayer");
            getAnim = animatedPlayer.getMethod("playerAnimator_getAnimation");
            Class<?> applier = getAnim.getReturnType();
            isAct = applier.getMethod("isActive");
        } catch (Throwable ignored) {
        }
        PA_GET_ANIMATION = getAnim;
        PA_IS_ACTIVE = isAct;
    }

    private TACZCompat() {
    }

    public static boolean isFirstPersonHand(Player player) {
        if (IS_FIRST_PERSON_HAND == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(IS_FIRST_PERSON_HAND.invoke(null, player));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isGunPoseActive(Player player) {
        if (!OFFICIAL_ANIM_CONTEXT && Minecraft.getInstance().isPaused()) {
            return false;
        }
        ItemStack mainHand = player.getMainHandItem();
        if (IGun.getIGunOrNull(mainHand) == null) {
            return false;
        }
        if (player.getPose() == Pose.SLEEPING
                || player.onClimbable()
                || player.isSwimming()
                || player.getPose() == Pose.FALL_FLYING) {
            return false;
        }
        return TimelessAPI.getGunDisplay(mainHand).isPresent();
    }

    public static boolean isPlayerAnimatorPosingHead(Player player) {
        try {
            if (!PlayerAnimatorCompat.isInstalled()) {
                return false;
            }
            Optional<GunDisplayInstance> display = TimelessAPI.getGunDisplay(player.getMainHandItem());
            return display.isPresent() && PlayerAnimatorCompat.hasPlayerAnimator3rd(player, display.get());
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isPlayerAnimatorActuallyActive(AbstractClientPlayer player) {
        if (PA_GET_ANIMATION == null || PA_IS_ACTIVE == null) {
            return false;
        }
        try {
            Object applier = PA_GET_ANIMATION.invoke(player);
            return applier != null && Boolean.TRUE.equals(PA_IS_ACTIVE.invoke(applier));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void applyVanillaFallbackPose(AbstractClientPlayer player, PlayerModel<?> model) {
        try {
            Optional<GunDisplayInstance> opt = TimelessAPI.getGunDisplay(player.getMainHandItem());
            if (opt.isEmpty()) return;
            String animName = opt.get().getThirdPersonAnimation();
            float aim = aimingProgress(player);
            if (aim <= 0f) {
                ThirdPersonManager.getAnimation(animName)
                        .animateGunHold(player, model.rightArm, model.leftArm, model.body, model.head);
            } else {
                ThirdPersonManager.getAnimation(animName)
                        .animateGunAim(player, model.rightArm, model.leftArm, model.body, model.head, aim);
            }
            model.leftSleeve.copyFrom(model.leftArm);
            model.rightSleeve.copyFrom(model.rightArm);
        } catch (Throwable ignored) {
        }
    }

    public static float aimingProgress(Player player) {
        try {
            return IGunOperator.fromLivingEntity(player).getSynAimingProgress();
        } catch (Throwable t) {
            return 0f;
        }
    }
}
