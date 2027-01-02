package strm.essentialemfcompat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

/**
 * Finds the tips of Essential's wings while Elytra Contrails looks for the tips of the elytra.
 *
 * <p>To find them, Elytra Contrails draws the flying player a second time into a list of its own, which never reaches
 * the screen. Essential's cosmetics layer is part of that draw. For its length, the layer gets a collector that has
 * the wings model written into a {@link CornerRecorder} right away, with the pose and animation of this very frame.
 *
 * <p>Everything here runs on the render thread, inside that one call.
 */
public final class WingCapture {
    private static final WingTracking TRACKING = new WingTracking();
    private static final WingMeasurement SAMPLE = TRACKING.sample;
    private static int privateDraws;
    private static boolean wanted;
    private static final Matrix4f PLAYER_BOX = new Matrix4f();
    private static AvatarRenderState state;

    /** Takes the custom geometry of the wings and nothing else; the other cosmetics are not needed for the search. */
    private static final SubmitNodeCollector COLLECTOR = measuringCollector(SAMPLE);

    private WingCapture() {}

    static SubmitNodeCollector measuringCollector(WingMeasurement sample) {
        return (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),
                new Class<?>[]{SubmitNodeCollector.class}, handler(sample));
    }

    private static InvocationHandler handler(WingMeasurement sample) {
        // On 1.21.11 the game methods have intermediary names at runtime. Identify
        // order(int) and custom geometry by their types without allocating parameter arrays.
        return (proxy, method, args) -> {
            if (method.getReturnType().isInstance(proxy)) return proxy;
            if (args != null && args.length == 3 && args[2] instanceof SubmitNodeCollector.CustomGeometryRenderer geometry
                    && args[0] instanceof PoseStack stack) {
                if (sample.recording()) geometry.render(stack.last(), sample.corners);
                return null;
            }
            return switch (method.getName()) {
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "EMF Compat: Essential wing search";
                default -> null;
            };
        };
    }

    /** Keep vanilla wings available to the sampler even when measurement is disabled. */
    public static boolean startPlayer(boolean flying) {
        return startPlayer(flying, EssentialEMFCompatClient.trailsFromWings());
    }

    static boolean startPlayer(boolean flying, boolean trails) {
        if (!flying && trails) prepare();
        enter();
        if (flying && trails) begin();
        return flying && trails;
    }

    public static void endPlayer(boolean measuring) {
        if (measuring) finish();
        leave();
    }

    /** Elytra Contrails starts to draw an entity for itself. */
    public static void enter() {
        privateDraws++;
    }

    public static void leave() {
        privateDraws--;
    }

    /** True during such a draw. The elytra stays in it: Elytra Contrails decides by it whether there is a trail. */
    public static boolean inPrivateDraw() {
        return privateDraws > 0;
    }

    /** A collector that draws nothing. */
    public static SubmitNodeCollector nowhere() {
        return COLLECTOR;
    }

    private static boolean prepared = false;

    /** Resolve the measuring classes during the disposable world-entry query.
     * Do not change the pose, submit geometry or remember a synthetic wing. */
    public static void prepare() {
        if (prepared) return;
        EssentialWings.prepare();
        TRACKING.prepare();
        WingEmitters.prepare();
        prepared = true;
    }

    /** From here to {@link #finish}, wings that are drawn are measured. */
    public static void begin() {
        wanted = true;
        state = null;
        SAMPLE.clear();
    }

    public static void finish() {
        wanted = false;
        state = null;
        SAMPLE.clear();
    }

    /** The collector for Essential's cosmetics layer: the given one, or the measuring one. */
    public static SubmitNodeCollector collector(SubmitNodeCollector given, PoseStack matrices, AvatarRenderState drawn) {
        if (!wanted || !EssentialWings.shownOn(drawn)) return given;
        state = drawn;
        PLAYER_BOX.set(matrices.last().pose());
        return COLLECTOR;
    }

    /** Essential begins to draw one cosmetic. */
    public static void modelBegins(Object modelInstance) {
        if (!wanted || state == null || !EssentialWings.isWings(modelInstance)) return;
        SAMPLE.begin(modelInstance);
    }

    /** Essential begins to draw one bone of a model, with everything that hangs on it. */
    public static void boneBegins(Object bone) {
        SAMPLE.boneBegins(bone);
    }

    public static void boneEnds(Object bone) {
        SAMPLE.boneEnds(bone);
    }

    public static void modelEnds(Object modelInstance) {
        if (!SAMPLE.end(modelInstance)) return;
        TRACKING.locate(modelInstance, PLAYER_BOX, unfolded(), state.x, state.y, state.z);
    }

    /** False while the wings unfold, the time in which Elytra Contrails starts no trail. */
    public static boolean unfolded() {
        return state != null && state.fallFlyingScale() >= 1;
    }

    /** In the world, or null for a side without a wing. */
    public static Vec3 left() {
        return SAMPLE.left();
    }

    public static Vec3 right() {
        return SAMPLE.right();
    }

    /** The second pair of wings, or null. */
    public static Vec3 lowerLeft() {
        return SAMPLE.lowerLeft();
    }

    public static Vec3 lowerRight() {
        return SAMPLE.lowerRight();
    }
}
