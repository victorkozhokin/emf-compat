package strm.essentialemfcompat;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WingTipsTest {
    private final Object model = new Object();

    /** Player drawn turned, pitched forward and upside down in model space, as the game does it while gliding. */
    private static Matrix4f gliding() {
        return new Matrix4f().rotateY(1.1f).rotateX(-1.2f).rotateZ(0.4f).scale(-0.9375f, -0.9375f, 0.9375f)
                .translate(0, -1.501f, 0);
    }

    /** Corners in the player model's space, moved to where they are drawn. */
    private static float[] drawn(Matrix4f box, float... local) {
        float[] out = new float[local.length];
        for (int i = 0; i < local.length; i += 3) {
            Vector3f p = box.transformPosition(new Vector3f(local[i], local[i + 1], local[i + 2]));
            out[i] = p.x;
            out[i + 1] = p.y;
            out[i + 2] = p.z;
        }
        return out;
    }

    private void look(WingTips tips, Object shown, float... local) {
        tips.look(shown, drawn(gliding(), local), local.length / 3, gliding());
    }

    @Test
    void takesTheOutermostCornerOnEachSideWhateverWayThePlayerFaces() {
        var tips = new WingTips();
        look(tips, model, 0.1f, 0, 0, 1.4f, 0.2f, 0.3f, 1.2f, 0, 0, -0.1f, 0, 0, -1.2f, 0, 0, -1.5f, 0.1f, 0.2f);
        assertEquals(1, tips.left());
        assertEquals(5, tips.right());
    }

    @Test
    void followsTheSameCornerThroughTheWingBeat() {
        var tips = new WingTips();
        look(tips, model, 1.4f, 0, 0, 1.3f, 0.5f, 0, -1.4f, 0, 0, -1.3f, 0.5f, 0);
        // Wing up: the other corner is a little farther out now, less than two pixels beyond the best reach so far.
        look(tips, model, 0.9f, -0.8f, 0, 1.45f, -0.5f, 0, -0.9f, -0.8f, 0, -1.45f, -0.5f, 0);
        assertEquals(0, tips.left());
        assertEquals(2, tips.right());
    }

    @Test
    void foldedWingsAtFirstAreCorrectedOnceTheySpread() {
        var tips = new WingTips();
        look(tips, model, 0.5f, 0, 0, 0.4f, 1, 0, -0.5f, 0, 0, -0.4f, 1, 0);
        assertEquals(0, tips.left());
        look(tips, model, 0.5f, 0, 0, 1.6f, 1, 0, -0.5f, 0, 0, -1.6f, 1, 0);
        assertEquals(1, tips.left());
        assertEquals(3, tips.right());
        look(tips, model, 0.5f, 0, 0, 0.4f, 1, 0, -0.5f, 0, 0, -0.4f, 1, 0);
        assertEquals(1, tips.left());
        assertEquals(3, tips.right());
    }

    @Test
    void aSideWithoutAWingHasNoTip() {
        var tips = new WingTips();
        look(tips, model, 1.2f, 0, 0, -0.2f, 0, 0);
        assertEquals(0, tips.left());
        assertEquals(-1, tips.right());
        look(tips, model, 0.2f, 0, 0, -0.2f, 0, 0);
        assertEquals(0, tips.left(), "keeps following while the wing is close to the body");
    }

    @Test
    void anotherModelOrAnotherNumberOfCornersStartsAgain() {
        var tips = new WingTips();
        look(tips, model, 1.5f, 0, 0, 1f, 0, 0);
        assertEquals(0, tips.left());
        look(tips, new Object(), 0.5f, 0, 0, 1f, 0, 0);
        assertEquals(1, tips.left());
        look(tips, model, 0.1f, 0, 0, 0.2f, 0, 0, 0.6f, 0, 0);
        assertEquals(2, tips.left());
    }

    @Test
    void aFoldedCornerCannotBecomeBothTips() {
        var tips = new WingTips();
        look(tips, model, .9f, 0, 0, -.2f, 0, 0);
        look(tips, model, -.9f, 0, 0, .2f, 0, 0);
        assertEquals(-1, tips.right());
        look(tips, model, .9f, 0, 0, -.8f, 0, 0);
        assertEquals(0, tips.left());
        assertEquals(1, tips.right());
    }

    @Test
    void followsBothTipsAcrossTheCentreDuringAFlap() {
        var tips = new WingTips();
        look(tips, model, .6f, 0, 0, -.6f, 0, 0, 0, 0, 0);
        look(tips, model, .456f, 0, 0, .105f, 0, 0, 1.1f, 0, 0);
        assertEquals(0, tips.left());
        assertEquals(1, tips.right());
        look(tips, model, -.326f, 0, 0, -.940f, 0, 0, -1.1f, 0, 0);
        assertEquals(0, tips.left());
        assertEquals(1, tips.right());
    }

    @Test
    void bothTipsCanCrossAndReturnWithoutSwitchingTrails() {
        var tips = new WingTips();
        look(tips, model, 1.5f, 0, 0, -1.5f, 0, 0);
        look(tips, model, -.8f, 0, 0, .9f, 0, 0);
        assertEquals(0, tips.left());
        assertEquals(1, tips.right());
        look(tips, model, 1.5f, 0, 0, -1.5f, 0, 0);
        assertEquals(0, tips.left());
        assertEquals(1, tips.right());
    }

    @Test
    void ignoresHiddenPartsOnEveryAxisAndReplacesAHiddenCachedTip() {
        var tips = new WingTips();
        for (int axis = 0; axis < 3; axis++) {
            float[] xyz = {2,0,0, -2,0,0, 1,0,0, -1,0,0};
            var shown = new Object();
            tips.look(shown, xyz, 4, new Matrix4f());
            assertEquals(0, tips.left());
            xyz[axis] = 10000;
            xyz[axis + 3] = -10000;
            tips.look(shown, xyz, 4, new Matrix4f());
            assertEquals(2, tips.left());
            assertEquals(3, tips.right());
            tips.look(shown, xyz, 4, new Matrix4f().zero());
            assertEquals(-1, tips.left());
            assertEquals(-1, tips.right());
        }
    }

    @Test
    void aHiddenRightTipResetsBothSidesAndAValidFrameRecovers() {
        var tips = new WingTips();
        var box = new Matrix4f();
        float[] frame = {1, 0, 0, -1, 0, 0, .8f, 0, 0, -.8f, 0, 0};
        tips.look(model, frame, 4, box);
        assertEquals(1, tips.right());
        frame[4] = Float.NaN;
        tips.look(model, frame, 4, box);
        assertEquals(0, tips.left());
        assertEquals(3, tips.right());
        tips.look(model, frame, 4, new Matrix4f().zero());
        assertEquals(-1, tips.left());
        assertEquals(-1, tips.right());
        frame[4] = 0;
        tips.look(model, frame, 4, box);
        assertEquals(0, tips.left());
        assertEquals(1, tips.right());
    }

    @Test
    void aRightOnlyFoldCanSpreadWithoutStealingTheTip() {
        var tips = new WingTips();
        var box = new Matrix4f();
        tips.look(model, new float[]{-1,0,0, 0,0,0}, 2, box);
        assertEquals(-1, tips.left());
        assertEquals(0, tips.right());
        tips.look(model, new float[]{1,0,0, .1f,0,0}, 2, box);
        assertEquals(-1, tips.left());
        assertEquals(0, tips.right());
        tips.look(model, new float[]{1,0,0, -1,0,0}, 2, box);
        assertEquals(0, tips.left());
        assertEquals(1, tips.right());
    }

    @Test
    void thresholdAndEqualReachPreferUpperCorners() {
        var tips = new WingTips();
        var box = new Matrix4f();
        float r = WingTips.LEAST_REACH;
        tips.look(model, new float[]{r,1,0, -r,1,0, r,-1,0, -r,-1,0}, 4, box);
        assertEquals(2, tips.left());
        assertEquals(3, tips.right());
        float edge = r + WingTips.CLEARLY;
        tips.look(model, new float[]{edge,1,0, -edge,1,0, r,-1,0, -r,-1,0}, 4, box);
        assertEquals(2, tips.left());
        assertEquals(3, tips.right());
        tips.look(model, new float[]{edge+.01f,1,0, -edge-.01f,1,0, r,-1,0, -r,-1,0}, 4, box);
        assertEquals(0, tips.left());
        assertEquals(1, tips.right());
    }

    @Test
    void ignoresInfiniteOutliers() {
        var tips = new WingTips();
        tips.look(model, new float[]{Float.POSITIVE_INFINITY, 0, 0, .8f, 0, 0, -.8f, 0, 0}, 3, new Matrix4f());
        assertEquals(1, tips.left());
        assertEquals(2, tips.right());
    }
}
