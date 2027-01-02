package strm.essentialemfcompat;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

class WingMeasurementTest {
    private final WingMeasurement sample = new WingMeasurement();
    private final Object model = new ArrayList<>();
    private final Object bone = new Object();

    @Test
    void discardedArmorAndGlintAcceptEveryVertexChannelWithoutRecording() {
        var discard = new EmptyVertices();
        assertSame(discard, discard.addVertex(1, 2, 3).setColor(1, 2, 3, 4)
                .setUv(1, 2).setUv1(3, 4).setUv2(5, 6).setNormal(1, 0, 0));
        assertSame(discard, discard.setColor(0xff00ff00));
        assertSame(discard, discard.setUv3(2, 3));
        assertSame(discard, discard.setLineWidth(1));
        assertEquals(0, sample.corners.count);
    }

    @Test
    void cameraRelativeVerticesAreCenteredBeforeTrackingAndReturnedToWorldSpace() {
        sample.begin(model);
        sample.corners.addVertex(121, -5, 90);
        sample.corners.addVertex(119, -5, 90);
        assertTrue(sample.end(model));
        sample.center(120, -5, 90);
        assertTrue(WingTips.nearPlayer(sample.corners.xyz, 0));
        sample.locate(320, 70, 190, 0, 1, -1, -1);
        assertEquals(new Vec3(321, 70, 190), sample.left());
        assertEquals(new Vec3(319, 70, 190), sample.right());
    }

    @Test
    void onlyTheMatchingModelCompletesTheDraw() {
        sample.boneBegins(bone);
        sample.boneEnds(bone);
        assertEquals(0, sample.parts.count);
        assertFalse(sample.end(null));
        sample.begin(model);
        sample.boneBegins(bone);
        sample.corners.addVertex(1, 2, 3);
        sample.boneEnds(bone);
        assertFalse(sample.end(new ArrayList<>()));
        assertTrue(sample.recording());
        assertTrue(sample.end(model));
        assertEquals(1, sample.parts.limit[sample.parts.find(bone)]);
        assertFalse(sample.recording());
        assertFalse(sample.end(model));
        sample.begin(model);
        assertFalse(sample.end(model));
        assertEquals(-1, sample.parts.find(bone));
    }

    @Test
    void twoTipsReplaceAllFourWithoutCarryingOverLowerTrails() {
        sample.begin(model);
        sample.corners.addVertex(1, 2, 3);
        sample.corners.addVertex(-1, 2, 3);
        sample.corners.addVertex(.5f, 0, 1);
        sample.corners.addVertex(-.5f, 0, 1);
        assertTrue(sample.end(model));
        sample.locate(10, -5, 200, 0, 1, 2, 3);
        assertEquals(new Vec3(11, -3, 203), sample.left());
        assertEquals(new Vec3(9, -3, 203), sample.right());
        assertEquals(new Vec3(10.5, -5, 201), sample.lowerLeft());
        assertEquals(new Vec3(9.5, -5, 201), sample.lowerRight());

        sample.begin(model);
        sample.corners.addVertex(2, 3, 4);
        sample.corners.addVertex(-2, 3, 4);
        assertTrue(sample.end(model));
        sample.locate(0, 0, 0, 1, 0, -1, -1);
        assertEquals(new Vec3(-2, 3, 4), sample.left());
        assertEquals(new Vec3(2, 3, 4), sample.right());
        assertNull(sample.lowerLeft());
        assertNull(sample.lowerRight());
        sample.locate(0, 0, 0, 2, -1, -1, -1);
        assertNull(sample.left());
        assertNull(sample.right());
    }

    @Test
    void cleanupAlsoReleasesAnInterruptedCapture() {
        sample.begin(model);
        sample.boneBegins(bone);
        sample.corners.addVertex(1, 1, 1);
        sample.locate(0, 0, 0, 0, 0, 0, 0);
        sample.clear();
        assertFalse(sample.recording());
        assertNull(sample.parts.bones[0]);
        assertEquals(0, sample.corners.count);
        assertNull(sample.left());
        assertNull(sample.right());
        assertNull(sample.lowerLeft());
        assertNull(sample.lowerRight());
    }
}
