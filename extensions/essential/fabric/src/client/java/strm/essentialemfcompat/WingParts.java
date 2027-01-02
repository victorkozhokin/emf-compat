package strm.essentialemfcompat;

import java.util.Arrays;

/**
 * Which corners belong to which bone of the wings model: each bone with everything that hangs on it is one stretch of
 * the {@link CornerRecorder}, in the order Essential draws them.
 */
final class WingParts {
    private static final int NONE = -1;

    Object[] bones = new Object[32];
    int[] start = new int[32];
    int[] limit = new int[32];
    /** The bone it hangs on, or -1. */
    int[] parent = new int[32];
    int count;
    private int open = NONE;
    // A glowing texture draws the same bones a second time.
    private boolean again;

    void clear() {
        Arrays.fill(bones, 0, count, null);
        count = 0;
        open = NONE;
        again = false;
    }

    void begin(Object bone, int corner) {
        if (open == NONE && count > 0 && bones[0] == bone) again = true;
        if (again) return;
        if (count == bones.length) {
            bones = Arrays.copyOf(bones, count * 2);
            start = Arrays.copyOf(start, count * 2);
            limit = Arrays.copyOf(limit, count * 2);
            parent = Arrays.copyOf(parent, count * 2);
        }
        bones[count] = bone;
        start[count] = corner;
        limit[count] = corner;
        parent[count] = open;
        open = count++;
    }

    void end(Object bone, int corner) {
        if (again || open == NONE || bones[open] != bone) return;
        limit[open] = corner;
        open = parent[open];
    }

    int find(Object bone) {
        for (int i = 0; i < count; i++) if (bones[i] == bone) return i;
        return NONE;
    }
}
