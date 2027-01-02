package strm.essentialemfcompat;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.lang.ref.WeakReference;

/**
 * Which corner of a wings model is the tip, one per side.
 *
 * <p>A cosmetic says nothing about where its tips are, so the outermost corner on each side of the player is taken.
 * Essential writes the corners of one model in the same order on every frame, so the corner is remembered by its
 * number and followed from then on: the trail moves with the animated wing and does not jump between corners.
 *
 * <p>The first frame can show folded wings. Another corner takes over when it once reaches clearly farther out than
 * the followed one ever did ({@link #CLEARLY}). The reach only grows, so this settles with the first full spread.
 */
final class WingTips {
    /** Blocks from the middle of the player. Closer than this is a back piece, not a wing (the body ends at 0.25). */
    static final float LEAST_REACH = 0.3f;
    /** Two pixels of the player model, in blocks. */
    static final float CLEARLY = 2 / 16f;
    /** Half a pixel of the player model. */
    static final float EQUAL = 1 / 32f;

    // The private draw is centred on the player. Essential can park hidden parts
    // thousands of blocks away. Leave room for oversized cosmetics.
    private static final float MAX_DISTANCE_SQUARED = 32 * 32;

    private WeakReference<Object> model = new WeakReference<>(null);
    private final Matrix4f back = new Matrix4f();
    private int corners = -1;
    private final Side left = new Side(1);
    private final Side right = new Side(-1);

    /** One persistent tracker per side. Frame candidates do not allocate during a draw. */
    private static final class Side {
        final int sign;
        int tip = -1;
        float reach;
        int candidate;
        float maximum;

        Side(int sign) {
            this.sign = sign;
        }

        void forget() {
            tip = -1;
            reach = 0;
        }

        boolean hidden(float[] xyz) {
            return tip >= 0 && !nearPlayer(xyz, tip * 3);
        }

        void begin() {
            maximum = 0;
            candidate = -1;
        }

        void consider(Matrix4f back, float[] xyz, float distance, int corner) {
            if (farther(back, xyz, distance, corner, maximum, candidate)) {
                maximum = Math.max(maximum, distance);
                candidate = corner;
            }
        }

        void track(Matrix4f back, float[] xyz, int other) {
            if (candidate != other && maximum >= LEAST_REACH && (tip < 0 || maximum > reach + CLEARLY)) {
                tip = candidate;
            }
            if (tip >= 0) reach = Math.max(reach, sign * sideways(back, xyz, tip));
        }
    }

    private void reset() {
        left.forget();
        right.forget();
    }

    /**
     * Looks at one frame.
     *
     * @param shown     the model the corners belong to; another model starts the search again, as does another
     *                  number of corners (parts of the cosmetic were switched on or off)
     * @param xyz       the corners, three numbers each, as they are drawn
     * @param count     how many corners
     * @param playerBox from the player model's own space to the space of the corners
     */
    void look(Object shown, float[] xyz, int count, Matrix4fc playerBox) {
        if (model.get() != shown || corners != count) {
            model = new WeakReference<>(shown);
            corners = count;
            reset();
        } else if (left.hidden(xyz) || right.hidden(xyz)) {
            reset();
        }
        back.set(playerBox).invert();
        if (!back.isFinite()) {
            reset();
            return;
        }
        scan(xyz, count);
        followSpread(xyz);
    }

    private void scan(float[] xyz, int count) {
        left.begin();
        right.begin();
        for (int i = 0; i < count; i++) {
            if (!nearPlayer(xyz, i * 3)) continue;
            float x = sideways(back, xyz, i);
            if (!Float.isFinite(x)) continue;
            if (x > 0) left.consider(back, xyz, x, i);
            else if (x < 0) right.consider(back, xyz, -x, i);
        }
    }

    private void followSpread(float[] xyz) {
        boolean spread = left.maximum >= LEAST_REACH && right.maximum >= LEAST_REACH;
        // A folded pose can move both tips to one side. Preserve the learned pair until spread.
        if (!spread && (left.tip >= 0 || right.tip >= 0)) return;
        if (crossed(xyz)) return;
        if (spread && (left.tip < 0 || right.tip < 0)) reset();
        left.track(back, xyz, right.tip);
        right.track(back, xyz, left.tip);
    }

    private boolean crossed(float[] xyz) {
        return left.tip >= 0 && right.tip >= 0
                && (sideways(back, xyz, left.tip) <= 0 || sideways(back, xyz, right.tip) >= 0);
    }

    /** Up and down in the player model's space, up is negative. */
    static float height(Matrix4f back, float[] xyz, int corner) {
        int at = corner * 3;
        return back.m01() * xyz[at] + back.m11() * xyz[at + 1] + back.m21() * xyz[at + 2] + back.m31();
    }

    /**
     * Many wings are flat boxes whose outer edge is upright: two corners reach equally far. The upper one is taken, or
     * the two sides could end up with different ones.
     */
    static boolean farther(Matrix4f back, float[] xyz, float reach, int corner, float most, int far) {
        if (far < 0 || Math.abs(reach - most) > EQUAL) return reach > most;
        return height(back, xyz, corner) < height(back, xyz, far) - EQUAL;
    }

    static boolean nearPlayer(float[] xyz, int at) {
        float x = xyz[at], y = xyz[at + 1], z = xyz[at + 2];
        return x * x + y * y + z * z <= MAX_DISTANCE_SQUARED;
    }

    static float sideways(Matrix4f back, float[] xyz, int corner) {
        int at = corner * 3;
        return back.m00() * xyz[at] + back.m10() * xyz[at + 1] + back.m20() * xyz[at + 2] + back.m30();
    }

    int left() {
        return left.tip;
    }

    int right() {
        return right.tip;
    }
}
