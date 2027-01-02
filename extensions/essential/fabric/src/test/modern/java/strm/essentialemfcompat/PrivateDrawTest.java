package strm.essentialemfcompat;

import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrivateDrawTest {
    private final Object model = new Object();
    private final Object bone = new Object();

    @Test
    void groundedFlyingAndDisabledQueriesAlwaysLeaveThePrivateDraw() {
        for (boolean enabled : new boolean[]{true, false}) {
            for (boolean flying : new boolean[]{false, true}) {
                boolean measuring = WingCapture.startPlayer(flying, enabled);
                try {
                    assertTrue(WingCapture.inPrivateDraw());
                    assertEquals(enabled && flying, measuring);
                    assertFalse(WingCapture.unfolded());
                    assertNull(WingCapture.left());
                } finally {
                    WingCapture.endPlayer(measuring);
                }
                assertFalse(WingCapture.inPrivateDraw());
            }
        }
    }

    @Test
    void customGeometryUsesTheCurrentPoseOnlyWhileRecording() {
        var sample = new WingMeasurement();
        var ordered = WingCapture.measuringCollector(sample).order(2);
        var matrices = new PoseStack();
        sample.begin(model);
        ordered.submitCustomGeometry(matrices, null, (pose, consumer) -> {
            assertSame(matrices.last(), pose);
            consumer.addVertex(2, 0, 1);
            consumer.addVertex(-2, 0, 1);
        });
        assertTrue(sample.end(model));
        ordered.submitCustomGeometry(matrices, null, (pose, consumer) -> fail("Recording ended"));
        assertEquals(2, sample.corners.count);
    }

    @Test
    void orderedSubmissionsKeepTheMeasuringCollector() {
        var collector = WingCapture.nowhere();
        assertSame(collector, collector.order(0));
        assertSame(collector, collector.order(3));
        assertTrue(collector.equals(collector.order(1)));
        assertNotEquals(collector, new Object());
        assertEquals(System.identityHashCode(collector), collector.hashCode());
        assertEquals("EMF Compat: Essential wing search", collector.toString());
        collector.submitCustomGeometry(new PoseStack(), null,
                (pose, consumer) -> fail("Geometry outside a wing sample must be ignored"));
    }

    @Test
    void repeatedGroundedProbesDoNotStartAPrivateDrawOrReplaceTheCollector() {
        WingCapture.prepare();
        WingCapture.prepare();
        assertFalse(WingCapture.inPrivateDraw());
        assertNull(WingCapture.left());
        assertNull(WingCapture.right());
        WingCapture.begin();
        try {
            assertNull(WingCapture.collector(null, null, null));
            assertFalse(WingCapture.unfolded());
        } finally {
            WingCapture.finish();
        }
    }

    @Test
    void nestedPrivateDrawsWithoutWingsLeaveTheOriginalTrailSampleAvailable() {
        assertFalse(WingCapture.inPrivateDraw());
        WingCapture.enter();
        WingCapture.begin();
        try {
            WingCapture.enter();
            try {
                assertTrue(WingCapture.inPrivateDraw());
                WingCapture.modelBegins(model);
                WingCapture.boneBegins(bone);
                WingCapture.boneEnds(bone);
                WingCapture.modelEnds(model);
            } finally {
                WingCapture.leave();
            }
            assertTrue(WingCapture.inPrivateDraw());
            assertFalse(WingCapture.unfolded());
            assertNull(WingCapture.left());
            assertNull(WingCapture.right());
            assertNull(WingCapture.lowerLeft());
            assertNull(WingCapture.lowerRight());
        } finally {
            WingCapture.finish();
            WingCapture.leave();
        }
        assertFalse(WingCapture.inPrivateDraw());
        assertSame(WingCapture.nowhere(), WingCapture.collector(WingCapture.nowhere(), null, null));
    }
}
