package strm.essentialemfcompat;

import dbrighthd.elytratrails.rendering.Emitter;
import dbrighthd.elytratrails.util.FrameCounterUtil;
import dbrighthd.elytratrails.util.ShaderChecksUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Match Contrails' first non-shadow draw per player and frame. No player is retained by its sample. */
public final class LegacyTrails {
    private static final Frames<Player> SAMPLES = new Frames<>();

    private LegacyTrails() {}

    static boolean needsSample(Player player) {
        return SAMPLES.needsSample(player, FrameCounterUtil.frameId) && !ShaderChecksUtil.isShadowPass();
    }

    static void remember(Player player, WingMeasurement sample) {
        SAMPLES.remember(player, FrameCounterUtil.frameId, sample);
    }

    public static List<Emitter> replace(Player player, List<Emitter> found, Map<Integer, List<Emitter>> snap) {
        return SAMPLES.replace(player, FrameCounterUtil.frameId, player.getId(), found, snap);
    }

    static final class Frames<K> {
        private final Map<K, Tips> samples = new WeakHashMap<>();

        boolean needsSample(K player, int current) {
            Tips tips = samples.get(player);
            return tips == null || tips.frame != current;
        }

        void remember(K player, int current, WingMeasurement sample) {
            samples.computeIfAbsent(player, ignored -> new Tips()).set(current, sample);
        }

        List<Emitter> replace(K player, int current, int id, List<Emitter> found, Map<Integer, List<Emitter>> snap) {
            Tips tips = samples.get(player);
            if (tips == null || found == null || found.isEmpty()) return found;
            return tips.replace(current, id, found, snap);
        }
    }

    static final class Tips {
        private int frame;
        private Vec3 left;
        private Vec3 right;
        private Vec3 lowerLeft;
        private Vec3 lowerRight;

        void set(int current, WingMeasurement sample) {
            frame = current;
            left = sample.left();
            right = sample.right();
            lowerLeft = sample.lowerLeft();
            lowerRight = sample.lowerRight();
        }

        List<Emitter> replace(int current, int id, List<Emitter> found, Map<Integer, List<Emitter>> snap) {
            if (frame != current) return found;
            return WingEmitters.replaceOrKeep(found, left, right, lowerLeft, lowerRight, snap, id);
        }
    }
}
