package strm.essentialemfcompat;

import dbrighthd.elytratrails.rendering.Emitter;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LegacyTrailsTest {
    @Test
    void queuedGeometryIsMeasuredOnlyForTheSelectedModelAndStillReachesTheScreen() {
        var queue = new WingCapture.QueuedWings();
        var visible = new CornerRecorder();
        var out = WingCapture.record(type -> visible).getBuffer(null);
        var model = new Object();
        var bone = new Object();
        try {
            queue.begin(model);
            assertFalse(queue.end());
            assertFalse(queue.active());
            assertFalse(queue.complete());
            queue.start(new Matrix4f().translation(120, 1, 0));
            assertTrue(queue.active());
            assertFalse(queue.complete());
            queue.begin(model);
            assertFalse(queue.end());
            queue.select(new Object(), model);
            queue.begin(new Object());
            out.addVertex(500, 0, 0);
            assertFalse(queue.end());
            queue.begin(model);
            WingCapture.boneBegins(bone);
            out.addVertex(122, 1, 0);
            out.addVertex(118, 1, 0);
            WingCapture.boneEnds(bone);
            assertTrue(queue.end());
            var sample = queue.locate(new Vec3(10, 10, 10), false);
            assertTrue(queue.complete());
            assertFalse(queue.active());
            assertEquals(2, sample.corners.count);
            assertEquals(3, visible.count);
            assertEquals(new Vec3(132, 11, 10), sample.left());
            assertEquals(new Vec3(128, 11, 10), sample.right());
            assertTrue(sample.parts.find(bone) >= 0);
            queue.begin(model);
            assertFalse(queue.end());
        } finally {
            queue.clear();
            assertFalse(queue.complete());
            assertFalse(queue.active());
            WingCapture.finish();
        }
    }

    @Test
    void glintAndBaseUseDifferentDiscardBuffers() {
        var discard = WingCapture.nowhere();
        assertNotSame(discard.getBuffer(null), discard.getBuffer(null));
        WingCapture.modelBegins(new Object());
        WingCapture.geometryBegins(new Object());
        WingCapture.geometryEnds();
        WingCapture.finish();
    }

    @Test
    void replacesOnlyTheCurrentFramesMatchingSnapPair() {
        var sample = new WingMeasurement();
        for (int x : new int[]{2, -2, 1, -1}) sample.corners.addVertex(x, 0, 0);
        sample.locate(10, 20, 30, 0, 1, 2, 3);
        var frames = new LegacyTrails.Frames<Object>();
        var player = new Object();
        assertTrue(frames.needsSample(player, 17));
        frames.remember(player, 17, sample);
        assertFalse(frames.needsSample(player, 17));
        assertTrue(frames.needsSample(player, 18));
        assertTrue(frames.needsSample(new Object(), 17));
        sample.clear();
        var original = List.of(new Emitter(Vec3.ZERO, true, "elytra", "left_wing", true),
                new Emitter(Vec3.ZERO, false, "elytra", "right_wing", true));
        var snap = new HashMap<Integer, List<Emitter>>();
        snap.put(6, original);
        assertSame(original, frames.replace(new Object(), 17, 6, original, snap));
        assertNull(frames.replace(player, 17, 6, null, snap));
        assertTrue(frames.replace(player, 17, 6, List.of(), snap).isEmpty());
        assertSame(original, frames.replace(player, 18, 6, original, snap));
        assertSame(original, frames.replace(player, 17, 7, original, snap));
        assertSame(original, snap.get(6));
        var four = frames.replace(player, 17, 6, original, snap);
        assertEquals(4, four.size());
        assertEquals(new Vec3(12, 20, 30), four.get(0).position());
        assertEquals(new Vec3(9, 20, 30), four.get(3).position());
        assertEquals(four, snap.get(6));
    }
}
