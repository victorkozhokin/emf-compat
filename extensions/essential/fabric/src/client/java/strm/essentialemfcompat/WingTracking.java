package strm.essentialemfcompat;

import org.joml.Matrix4f;

import java.util.Map;
import java.util.WeakHashMap;

/** One render-thread scratch sample, with persistent tip choices per cosmetic instance. */
final class WingTracking {
    final WingMeasurement sample = new WingMeasurement();

    void prepare() {
        spare = new WingTips();
        new WingPairs().look(null, sample.parts, sample.corners.xyz, new Matrix4f(), true);
    }

    /** Per wings a player wears (Essential's ModelInstance). */
    private final Map<Object, WingTips> trackers = new WeakHashMap<>();
    private final Map<Object, WingPairs> pairs = new WeakHashMap<>();

    private WingTips spare;

    private WingTips tracker(Object instance) {
        WingTips known = trackers.get(instance);
        if (known != null) return known;
        WingTips next = spare;
        spare = null;
        if (next == null) next = new WingTips();
        trackers.put(instance, next);
        return next;
    }

    void locate(Object modelInstance, Matrix4f playerBox, boolean unfolded, double x, double y, double z) {
        locate(modelInstance, EssentialWings.modelOf(modelInstance), playerBox, unfolded,
                EssentialEMFCompatClient.fourTrails(), x, y, z);
    }

    void locate(Object modelInstance, Object model, Matrix4f playerBox, boolean unfolded,
            boolean doubleWings, double x, double y, double z) {
        WingTips tips = tracker(modelInstance);
        tips.look(model, sample.corners.xyz, sample.corners.count, playerBox);
        WingPairs.Tips four = doubleWings
                ? pairs.computeIfAbsent(modelInstance, instance -> new WingPairs())
                        .look(model, sample.parts, sample.corners.xyz, playerBox, unfolded)
                : null;
        if (four == null) {
            sample.locate(x, y, z, tips.left(), tips.right(), -1, -1);
        } else {
            sample.locate(x, y, z, four.at(0), four.at(1), four.at(2), four.at(3));
        }
    }
}
