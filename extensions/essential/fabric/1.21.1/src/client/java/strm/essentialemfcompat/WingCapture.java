package strm.essentialemfcompat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Contrails 1.4.7.5 samples the visible render, in camera-relative coordinates. */
public final class WingCapture {
    private static final boolean CONTRAILS = FabricLoader.getInstance().isModLoaded("elytratrails");
    private static final WingTracking TRACKING = new WingTracking();
    private static final WingMeasurement SAMPLE = TRACKING.sample;
    private static final Matrix4f CENTERED = new Matrix4f();
    private static final VertexConsumer RECORDER = new EmptyVertices() {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (SAMPLE.recording()) SAMPLE.corners.addVertex(x, y, z);
            return this;
        }
    };
    private static final MultiBufferSource DISCARD = new MultiBufferSource() {
        // Vanilla requires distinct consumers for the glint and the underlying texture.
        private final EmptyVertices first = new EmptyVertices();
        private final EmptyVertices second = new EmptyVertices();
        private boolean alternate;

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            alternate = !alternate;
            return alternate ? first : second;
        }
    };
    private static final QueuedWings QUEUE = new QueuedWings();

    private WingCapture() {}

    public static MultiBufferSource nowhere() {
        return DISCARD;
    }

    public static boolean begin(AbstractClientPlayer drawn, PoseStack stack) {
        if (!CONTRAILS || !RenderSystem.isOnRenderThread() || QUEUE.active() || !drawn.isFallFlying() || drawn.getFallFlyingTicks() < 10
                || !EssentialEMFCompatClient.trailsFromWings() || !EssentialWings.shownOn(drawn)
                || !LegacyTrails.needsSample(drawn)) return false;
        QUEUE.start(stack.last().pose());
        return true;
    }

    public static MultiBufferSource record(MultiBufferSource buffers) {
        return type -> VertexMultiConsumer.create(buffers.getBuffer(type), RECORDER);
    }

    public static void finish() {
        QUEUE.clear();
    }

    public static void modelBegins(Object instance) {
        if (QUEUE.active() && EssentialWings.isWings(instance)) {
            QUEUE.select(instance, EssentialWings.modelOf(instance));
        }
    }

    public static void geometryBegins(Object model) {
        QUEUE.begin(model);
    }

    public static void boneBegins(Object bone) {
        SAMPLE.boneBegins(bone);
    }

    public static void boneEnds(Object bone) {
        SAMPLE.boneEnds(bone);
    }

    public static void geometryEnds() {
        if (!QUEUE.end()) return;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        QUEUE.locate(camera, EssentialEMFCompatClient.fourTrails());
    }

    /** Only publish after the whole layer succeeds. The player stays on the caller's stack. */
    public static void publish(AbstractClientPlayer player) {
        if (QUEUE.complete()) LegacyTrails.remember(player, SAMPLE);
    }

    /** Keep the exact model selected when the command was queued, including its variant. */
    static final class QueuedWings {
        private final Matrix4f box = new Matrix4f();
        private boolean drawing;
        private boolean measured;
        private Object wings;
        private Object geometry;

        void start(Matrix4f transform) {
            box.set(transform);
            drawing = true;
        }

        boolean active() {
            return drawing && !measured;
        }

        boolean complete() {
            return drawing && measured;
        }

        void clear() {
            drawing = false;
            measured = false;
            wings = null;
            geometry = null;
            SAMPLE.clear();
        }

        void select(Object instance, Object model) {
            wings = instance;
            geometry = model;
        }

        void begin(Object model) {
            if (active() && wings != null && geometry == model) SAMPLE.begin(wings);
        }

        boolean end() {
            return SAMPLE.end(wings);
        }

        WingMeasurement locate(Vec3 camera, boolean four) {
            // Center first so the hidden-part distance check works far from the camera.
            CENTERED.set(box).setTranslation(0, 0, 0);
            SAMPLE.center(box.m30(), box.m31(), box.m32());
            TRACKING.locate(wings, geometry, CENTERED, true, four,
                    camera.x + box.m30(), camera.y + box.m31(), camera.z + box.m32());
            wings = null;
            geometry = null;
            measured = true;
            return SAMPLE;
        }
    }
}
