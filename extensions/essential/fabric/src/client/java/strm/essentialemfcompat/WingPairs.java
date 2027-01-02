package strm.essentialemfcompat;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wings with two pairs: one tip for each of the four wings.
 *
 * <p>A cosmetic does not say what a wing is, so its bones are looked at. A wing is a bone that, with everything on it,
 * reaches out to one side only, begins near the body and reaches about as far as the longest one on that side. Feathers
 * and the outer half of a wing mostly do not, and three or more in one place are feathers too. There are four trails only
 * if both sides have exactly two such wings, built alike and with their tips apart. Otherwise {@link WingTips} answers, with one tip for
 * each side.
 *
 * <p>The choice is made once and kept. Elytra Contrails starts its trails anew when their number changes.
 */
final class WingPairs {
    /** Compared with the longest wing of the side. */
    static final float ABOUT_AS_FAR = 0.6f;
    /** Blocks from the middle of the player, or this share of the wing's own reach. */
    static final float NEAR_BODY = 0.35f;
    /** Blocks between two tips on one side. */
    static final float APART = 0.35f;
    /** The two wings of a side are built alike. An arm and the bundle of feathers on it are not. */
    static final int ALIKE = 2;

    /** What a bone has shown so far, in the player model's own space. */
    private static final class Seen {
        float reach;
        boolean isLeft;
        // The most it reached out to both sides at once. A beat can bring a wing over to the other side.
        float both;
        // Where its corner nearest to the body was and where the tip was when it reached farthest
        float near;
        float x, y, z;
        // That tip, counted from the bone's first corner, and how many corners the bone had
        int tip, corners;
    }

    private static final class Wing {
        final Object bone;
        final boolean isLeft;
        final float height;
        // The farthest it has been out so far is known, so the tip does not change with the next beat.
        int corners;
        int tip;
        float reach;

        Wing(Object bone, boolean isLeft, Seen seen) {
            this.bone = bone;
            this.isLeft = isLeft;
            height = seen.y;
            corners = seen.corners;
            tip = seen.tip;
            reach = seen.reach;
        }
    }

    private WeakReference<Object> model = new WeakReference<>(null);
    private final Map<Object, Seen> seen = new IdentityHashMap<>();
    private final Matrix4f back = new Matrix4f();
    /** Upper left, upper right, lower left, lower right. Null until two pairs were found. */
    private Wing[] wings;
    /** Read-only view for this draw. The tracker reuses the storage on the next draw. */
    static final class Tips {
        private final int[] indices = new int[4];

        int at(int index) {
            return indices[index];
        }
    }

    private record Pair(Wing upper, Wing lower) {
    }

    private final Tips tips = new Tips();
    /** After this many frames with open wings and one pair only, it stays at that. A few wing beats at any frame rate. */
    private static final int ENOUGH = 1200;
    /** So many frames in a row have to show two pairs. In a single position feathers can look like wings. */
    static final int SURE = 30;
    private int frames;
    private int consecutivePairs;

    /**
     * Looks at one frame.
     *
     * @param decide false while the wings unfold: they are only watched, so that the choice is ready with the first trail
     * @return the corners of the four tips (left, right, left, right), or null for wings with one pair
     */
    Tips look(Object shown, WingParts parts, float[] xyz, Matrix4fc playerBox, boolean decide) {
        if (model.get() != shown) {
            model = new WeakReference<>(shown);
            seen.clear();
            wings = null;
            frames = 0;
            consecutivePairs = 0;
        }
        if (wings == null && frames >= ENOUGH) return null;
        back.set(playerBox).invert();
        if (!back.isFinite()) return null;
        if (wings == null) {
            for (int i = 0; i < parts.count; i++) watch(parts, i, xyz);
            Wing[] found = choose(parts);
            consecutivePairs = found == null ? 0 : consecutivePairs + 1;
            if (!decide) return null;
            frames++;
            if (consecutivePairs < SURE) return null;
            wings = found;
        }
        for (int i = 0; i < 4; i++) {
            int corner = follow(wings[i], parts, xyz);
            if (corner < 0) return null;
            tips.indices[i] = corner;
        }
        return tips;
    }

    private void watch(WingParts parts, int part, float[] xyz) {
        float left = 0, right = 0, near = Float.MAX_VALUE;
        int farLeft = -1, farRight = -1;
        for (int i = parts.start[part]; i < parts.limit[part]; i++) {
            if (!WingTips.nearPlayer(xyz, i * 3)) continue;
            float x = WingTips.sideways(back, xyz, i);
            if (!Float.isFinite(x)) continue;
            near = Math.min(near, Math.abs(x));
            if (x > 0 && WingTips.farther(back, xyz, x, i, left, farLeft)) {
                left = Math.max(left, x);
                farLeft = i;
            } else if (x < 0 && WingTips.farther(back, xyz, -x, i, right, farRight)) {
                right = Math.max(right, -x);
                farRight = i;
            }
        }
        if (farLeft < 0 && farRight < 0) return;
        Seen s = seen.computeIfAbsent(parts.bones[part], bone -> new Seen());
        s.both = Math.max(s.both, Math.min(left, right));
        if (Math.max(left, right) > s.reach) {
            s.reach = Math.max(left, right);
            s.isLeft = left >= right;
            int at = (s.isLeft ? farLeft : farRight) * 3;
            float x = xyz[at], y = xyz[at + 1], z = xyz[at + 2];
            s.near = near;
            s.tip = (s.isLeft ? farLeft : farRight) - parts.start[part];
            s.corners = parts.limit[part] - parts.start[part];
            s.x = back.m00() * x + back.m10() * y + back.m20() * z + back.m30();
            s.y = back.m01() * x + back.m11() * y + back.m21() * z + back.m31();
            s.z = back.m02() * x + back.m12() * y + back.m22() * z + back.m32();
        }
    }

    private Wing[] choose(WingParts parts) {
        List<Integer> left = new ArrayList<>(), right = new ArrayList<>();
        for (int i = 0; i < parts.count; i++) if (parts.parent[i] < 0) collect(parts, i, left, right);
        Pair a = pair(parts, left, true), b = pair(parts, right, false);
        return a == null || b == null ? null : new Wing[]{a.upper(), b.upper(), a.lower(), b.lower()};
    }

    private void collect(WingParts parts, int part, List<Integer> left, List<Integer> right) {
        Seen s = seen.get(parts.bones[part]);
        if (s == null || s.reach < WingTips.LEAST_REACH) return;
        boolean both = s.both >= Math.max(WingTips.LEAST_REACH, s.reach * 0.5f);
        // The bone of one side can still hold two wings.
        if (!both && wingsOn(parts, part, s) != 2) {
            if (beginsAtBody(s)) (s.isLeft ? left : right).add(part);
            return;
        }
        for (int i = part + 1; i < parts.count; i++) if (parts.parent[i] == part) collect(parts, i, left, right);
    }

    private int wingsOn(WingParts parts, int part, Seen whole) {
        int wings = 0;
        int only = -1;
        for (int i = part + 1; i < parts.count; i++) {
            if (parts.parent[i] != part) continue;
            Seen s = seen.get(parts.bones[i]);
            if (s == null || s.reach < whole.reach * ABOUT_AS_FAR || !beginsAtBody(s)) continue;
            wings++;
            only = i;
        }
        // One bone in between, as a hinge: look at what hangs on it.
        return wings == 1 ? wingsOn(parts, only, seen.get(parts.bones[only])) : wings;
    }

    private static boolean beginsAtBody(Seen s) {
        return s.near <= Math.max(NEAR_BODY, s.reach * NEAR_BODY);
    }

    /** The two wings of a side, the upper one first, or null. */
    private Pair pair(WingParts parts, List<Integer> side, boolean isLeft) {
        side.sort(Comparator.comparingDouble(i -> -seen.get(parts.bones[i]).reach));
        if (side.size() != 2) return null;
        Object first = parts.bones[side.get(0)];
        Seen longest = seen.get(first);
        Object second = parts.bones[side.get(1)];
        Seen s = seen.get(second);
        if (s.reach < longest.reach * ABOUT_AS_FAR) return null;
        if (Math.max(s.corners, longest.corners) > ALIKE * Math.min(s.corners, longest.corners)) return null;
        float x = s.x - longest.x, y = s.y - longest.y, z = s.z - longest.z;
        if (x * x + y * y + z * z < APART * APART) return null;
        Wing a = new Wing(first, isLeft, longest), b = new Wing(second, isLeft, s);
        // In the game's player model, up is -y.
        return a.height <= b.height ? new Pair(a, b) : new Pair(b, a);
    }

    /** The corner that is this wing's tip, the same one through the whole beat (as in {@link WingTips}), or -1. */
    private int follow(Wing wing, WingParts parts, float[] xyz) {
        int part = parts.find(wing.bone);
        if (part < 0) return -1;
        int start = parts.start[part], count = parts.limit[part] - start;
        if (count == 0) return -1;
        if (wing.corners != count || !WingTips.nearPlayer(xyz, (start + wing.tip) * 3)) {
            wing.corners = count;
            wing.tip = -1;
            wing.reach = 0;
        }
        updateTip(wing, xyz, start, count);
        if (wing.tip < 0) {
            wing.corners = -1;
            return -1;
        }
        float now = WingTips.sideways(back, xyz, start + wing.tip);
        wing.reach = Math.max(wing.reach, wing.isLeft ? now : -now);
        return start + wing.tip;
    }

    private void updateTip(Wing wing, float[] xyz, int start, int count) {
        float most = 0;
        int far = -1;
        for (int i = 0; i < count; i++) {
            if (!WingTips.nearPlayer(xyz, (start + i) * 3)) continue;
            float x = WingTips.sideways(back, xyz, start + i);
            if (!wing.isLeft) x = -x;
            if (x > 0 && Float.isFinite(x) && WingTips.farther(back, xyz, x, start + i, most, far < 0 ? -1 : start + far)) {
                most = Math.max(most, x);
                far = i;
            }
        }
        if (far >= 0 && (wing.tip < 0 || most > wing.reach + WingTips.CLEARLY)) wing.tip = far;
    }
}
