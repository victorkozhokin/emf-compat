package strm.essentialemfcompat;

import net.minecraft.world.phys.Vec3;

/** Reusable geometry and result of a render-thread wing search. No references survive the draw. */
final class WingMeasurement {
    final CornerRecorder corners = new CornerRecorder();
    final WingParts parts = new WingParts();
    private Object model;
    private Vec3 left;
    private Vec3 right;
    private Vec3 lowerLeft;
    private Vec3 lowerRight;

    void clear() {
        model = null;
        corners.clear();
        parts.clear();
        left = right = lowerLeft = lowerRight = null;
    }

    void begin(Object instance) {
        model = instance;
        corners.clear();
        parts.clear();
    }

    boolean recording() {
        return model != null;
    }

    void boneBegins(Object bone) {
        if (recording()) parts.begin(bone, corners.count);
    }

    void boneEnds(Object bone) {
        if (recording()) parts.end(bone, corners.count);
    }

    boolean end(Object instance) {
        if (model == null || model != instance) return false;
        model = null;
        return corners.count > 0;
    }

    void center(float x, float y, float z) {
        for (int i = 0; i < corners.count * 3; i += 3) {
            corners.xyz[i] -= x;
            corners.xyz[i + 1] -= y;
            corners.xyz[i + 2] -= z;
        }
    }

    /** The private draw puts the player at the origin. Restore the player's actual world position. */
    void locate(double x, double y, double z, int first, int second, int third, int fourth) {
        left = position(x, y, z, first);
        right = position(x, y, z, second);
        lowerLeft = position(x, y, z, third);
        lowerRight = position(x, y, z, fourth);
    }

    private Vec3 position(double x, double y, double z, int corner) {
        if (corner < 0 || corner >= corners.count) return null;
        int at = corner * 3;
        return new Vec3(x + corners.xyz[at], y + corners.xyz[at + 1], z + corners.xyz[at + 2]);
    }

    Vec3 left() { return left; }
    Vec3 right() { return right; }
    Vec3 lowerLeft() { return lowerLeft; }
    Vec3 lowerRight() { return lowerRight; }
}
