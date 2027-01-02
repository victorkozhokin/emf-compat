package strm.essentialemfcompat;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WingPairsTest {
    /** A bone with its own boxes (corners in the player model's space) and the bones on it. */
    private static final class Part {
        final List<float[]> corners = new ArrayList<>();
        final List<Part> on = new ArrayList<>();
        boolean hidden;

        Part(Part... parts) { on.addAll(List.of(parts)); }

        /** From the body to the tip, both 0.2 high. */
        Part wing(float fromX, float fromY, float toX, float toY) {
            corners.add(new float[]{fromX, fromY, .2f});
            corners.add(new float[]{fromX, fromY + .2f, .2f});
            corners.add(new float[]{toX, toY, .3f});
            corners.add(new float[]{toX * .97f, toY + .2f, .3f});
            return this;
        }

        void draw(CornerRecorder out, WingParts parts, float beat) {
            parts.begin(this, out.count);
            if (!hidden) {
                for (float[] c : corners) {
                    // The beat swings a wing up and in, the more the farther out
                    float x = c[0] * (float) Math.cos(beat), y = c[1] - Math.abs(c[0]) * (float) Math.sin(beat);
                    Vector3f p = BOX.transformPosition(new Vector3f(x, y, c[2]));
                    out.addVertex(p.x, p.y, p.z);
                }
                for (Part part : on) part.draw(out, parts, beat);
            }
            parts.end(this, out.count);
        }
    }

    private static final Matrix4f BOX = new Matrix4f().rotateY(1.1f).rotateX(-1.2f).rotateZ(0.4f)
            .scale(-0.9375f, -0.9375f, 0.9375f).translate(0, -1.501f, 0);

    private final CornerRecorder corners = new CornerRecorder();
    private final WingParts parts = new WingParts();
    private final WingPairs pairs = new WingPairs();
    private final Object model = new Object();

    private int[] draw(Part root, float beat, boolean decide, int passes) {
        return draw(pairs, root, beat, decide, passes);
    }

    /** The same picture until the choice counts. */
    private int[] draw(WingPairs search, Part root, float beat, boolean decide, int passes) {
        int[] found = null;
        for (int frame = 0; frame < WingPairs.SURE && found == null; frame++) {
            corners.clear();
            parts.clear();
            for (int i = 0; i < passes; i++) root.draw(corners, parts, beat);
            WingPairs.Tips result = search.look(model, parts, corners.xyz, BOX, decide);
            if (result != null) found = new int[]{result.at(0), result.at(1), result.at(2), result.at(3)};
        }
        return found;
    }

    private Vector3f at(int corner) {
        return new Matrix4f(BOX).invert().transformPosition(new Vector3f(corners.xyz[corner * 3], corners.xyz[corner * 3 + 1], corners.xyz[corner * 3 + 2]));
    }

    private static Part left(float y, float toX, float toY) { return new Part().wing(.1f, y, toX, toY); }

    private static Part right(float y, float toX, float toY) { return new Part().wing(-.1f, y, -toX, toY); }

    /** Every tip where it belongs: left and right, the upper pair first. */
    private void fourTips(int[] tips, float upperY, float lowerY) {
        assertNotNull(tips);
        assertTrue(at(tips[0]).x > .5f && at(tips[1]).x < -.5f && at(tips[2]).x > .5f && at(tips[3]).x < -.5f);
        assertEquals(upperY, at(tips[0]).y, .01f);
        assertEquals(upperY, at(tips[1]).y, .01f);
        assertEquals(lowerY, at(tips[2]).y, .01f);
        assertEquals(lowerY, at(tips[3]).y, .01f);
    }

    @Test
    void trackingKeepsSeparateChoicesAcrossPlayersAndDiscardsLowerTipsWhenDisabled() {
        var tracking = new WingTracking();
        tracking.prepare();
        var sample = tracking.sample;
        var body = new Part(new Part(left(.1f, 1.6f, -.4f), right(.1f, 1.6f, -.4f),
                left(.5f, 1.2f, 1.1f), right(.5f, 1.2f, 1.1f)));
        Object first = new Object();
        Object second = new Object();
        for (int i = 0; i < WingPairs.SURE; i++) {
            sample.begin(first);
            body.draw(sample.corners, sample.parts, 0);
            assertTrue(sample.end(first));
            tracking.locate(first, model, BOX, true, true, 10, 20, 30);
        }
        assertNotNull(sample.lowerLeft());
        assertNotNull(sample.lowerRight());
        var left = sample.left();
        tracking.locate(second, model, BOX, true, false, 0, 0, 0);
        assertNull(sample.lowerLeft());
        assertNull(sample.lowerRight());
        assertNotNull(sample.right());
        tracking.locate(first, model, BOX, true, true, 10, 20, 30);
        assertEquals(left, sample.left());
        assertNotNull(sample.lowerLeft());
    }

    @Test
    void doubleWingsHaveFourTipsWhateverTheOrderOfTheBones() {
        fourTips(draw(new Part(new Part(right(.5f, 1.2f, 1.1f), left(.1f, 1.6f, -.4f), left(.5f, 1.2f, 1.1f), right(.1f, 1.6f, -.4f))),
                0, true, 1), -.4f, 1.1f);
    }

    @Test
    void findsThemInBonesForEachPairOrEachSide() {
        for (boolean bySide : new boolean[]{false, true}) {
            Part ul = left(.1f, 1.6f, -.4f), ur = right(.1f, 1.6f, -.4f), ll = left(.5f, 1.2f, 1.1f), lr = right(.5f, 1.2f, 1.1f);
            Part body = bySide ? new Part(new Part(ul, ll), new Part(ur, lr)) : new Part(new Part(ul, ur), new Part(ll, lr));
            fourTips(draw(new WingPairs(), body, 0, true, 1), -.4f, 1.1f);
        }
    }

    @Test
    void findsThemBehindAHingeOnEachSide() {
        Part l = new Part(new Part(left(.1f, 1.6f, -.4f), left(.5f, 1.2f, 1.1f))), r = new Part(new Part(right(.1f, 1.6f, -.4f), right(.5f, 1.2f, 1.1f)));
        fourTips(draw(new Part(new Part(l, r)), 0, true, 1), -.4f, 1.1f);
    }

    @Test
    void oneWingInSegmentsWithFeathersStaysOneWing() {
        Part[] sides = new Part[2];
        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? 1 : -1;
            Part hand = new Part(new Part().wing(s * .9f, 0, s * 1.7f, -.5f), new Part().wing(s * .9f, .1f, s * 1.7f, .2f), new Part().wing(s * .9f, .2f, s * 1.6f, .9f));
            sides[i] = new Part(hand).wing(s * .1f, .1f, s * .9f, 0);
        }
        assertNull(draw(new Part(new Part(sides)), 0, true, 1));
        // The same feathers beside the arm, not on it
        for (int i = 0; i < 2; i++) sides[i].on.addAll(sides[i].on.removeFirst().on);
        assertNull(draw(new Part(new Part(sides)), 0, true, 1));
    }

    @Test
    void aSmallPartOrTwoTipsTogetherAreNoSecondPair() {
        assertNull(draw(new Part(new Part(left(.1f, 1.6f, 0), right(.1f, 1.6f, 0), left(.5f, .7f, 1), right(.5f, .7f, 1))), 0, true, 1), "short");
        assertNull(draw(new Part(new Part(left(.1f, 1.6f, 0), right(.1f, 1.6f, 0), left(.2f, 1.6f, .2f), right(.2f, 1.6f, .2f))), 0, true, 1), "together");
        assertNull(draw(new Part(new Part(left(.1f, 1.6f, 0), right(.1f, 1.6f, 0), left(.5f, 1.6f, 1))), 0, true, 1), "three");
    }

    @Test
    void bothWingsInOneBoneCannotBeToldApart() {
        assertNull(draw(new Part(new Part().wing(.1f, 0, 1.6f, -.4f).wing(-.1f, 0, -1.6f, -.4f).wing(.1f, .5f, 1.4f, 1).wing(-.1f, .5f, -1.4f, 1)), 0, true, 1));
    }

    @Test
    void theSameCornersThroughTheBeatAndWithAGlowingTexture() {
        Part root = new Part(new Part(left(.1f, 1.6f, -.4f), right(.1f, 1.6f, -.4f), left(.5f, 1.2f, 1.1f), right(.5f, 1.2f, 1.1f)));
        assertNull(draw(root, 1.2f, false, 2), "watched only while the wings unfold");
        assertNull(draw(root, 0, false, 2));
        int[] first = draw(root, 1.3f, true, 2);
        assertNotNull(first, "folded now, but seen open before");
        int[] open = draw(root, 0, true, 2);
        assertArrayEquals(open, first, "the tips are known from then");
        for (float beat = -1.4f; beat < 1.7f; beat += .05f) assertArrayEquals(open, draw(root, beat, true, 2), "beat " + beat);
        assertTrue(open[3] < corners.count / 2, "from the first pass");
    }

    @Test
    void aHiddenWingEndsTheSecondPairAndItComesBack() {
        Part lower = left(.5f, 1.2f, 1.1f);
        Part root = new Part(new Part(left(.1f, 1.6f, -.4f), right(.1f, 1.6f, -.4f), lower, right(.5f, 1.2f, 1.1f)));
        assertNotNull(draw(root, 0, true, 1));
        lower.hidden = true;
        assertNull(draw(root, 0, true, 1));
        lower.hidden = false;
        fourTips(draw(root, 0, true, 1), -.4f, 1.1f);
    }

    @Test
    void threeOrMorePartsOnASideAreFeathers() {
        assertNull(draw(new Part(new Part(left(.1f, 1.6f, -.4f), left(.3f, 1.5f, .3f), left(.5f, 1.4f, 1.1f)),
                new Part(right(.1f, 1.6f, -.4f), right(.3f, 1.5f, .3f), right(.5f, 1.4f, 1.1f))), 0, true, 1));
    }

    @Test
    void anArmAndTheFeathersOnItAreOneWing() {
        Part l = left(.5f, 1.2f, 1.1f).wing(.1f, .5f, 1.1f, .9f).wing(.1f, .5f, 1f, .7f);
        Part r = right(.5f, 1.2f, 1.1f).wing(-.1f, .5f, -1.1f, .9f).wing(-.1f, .5f, -1f, .7f);
        assertNull(draw(new Part(new Part(left(.1f, 1.6f, -.4f), l), new Part(right(.1f, 1.6f, -.4f), r)), 0, true, 1));
    }

    @Test
    void onePositionAloneDecidesNothing() {
        Part root = new Part(new Part(left(.1f, 1.6f, -.4f), right(.1f, 1.6f, -.4f), left(.5f, 1.2f, 1.1f), right(.5f, 1.2f, 1.1f)));
        root.draw(corners, parts, 0);
        assertNull(pairs.look(model, parts, corners.xyz, BOX, true));
    }

    @Test
    void anUprightOuterEdgeGivesTheUpperCornerOnBothSides() {
        // The corners of the two sides come in opposite order.
        var c = new CornerRecorder();
        for (float[] p : new float[][]{{1.5f, .8f}, {1.5f, -.6f}, {.1f, 0}, {-1.5f, -.6f}, {-1.5f, .8f}, {-.1f, 0}}) {
            Vector3f at = BOX.transformPosition(new Vector3f(p[0], p[1], 0));
            c.addVertex(at.x, at.y, at.z);
        }
        var tips = new WingTips();
        tips.look(model, c.xyz, c.count, BOX);
        assertEquals(1, tips.left());
        assertEquals(3, tips.right());
    }

    @Test
    void changingCosmeticRestartsDetectionAndNeverBorrowsAnotherTrackersTips() {
        Part root = new Part(new Part(left(.1f, 1.6f, -.4f), right(.1f, 1.6f, -.4f),
                left(.5f, 1.2f, 1.1f), right(.5f, 1.2f, 1.1f)));
        assertNotNull(draw(root, 0, true, 1));
        WingPairs.Tips result = pairs.look(model, parts, corners.xyz, BOX, true);
        assertNotNull(result);
        assertSame(result, pairs.look(model, parts, corners.xyz, BOX, true));
        assertNull(pairs.look(model, parts, corners.xyz, new Matrix4f().zero(), true));
        Object replacement = new Object();
        for (int i = 1; i < WingPairs.SURE; i++) {
            assertNull(pairs.look(replacement, parts, corners.xyz, BOX, true));
        }
        assertNotNull(pairs.look(replacement, parts, corners.xyz, BOX, true));
        WingPairs other = new WingPairs();
        assertNotNull(draw(other, root, 0, true, 1));
        assertNotSame(result, other.look(model, parts, corners.xyz, BOX, true));
    }

    @Test
    void missingOrInvalidCornersCannotLeakASecondTrail() {
        Part upper = left(.1f, 1.6f, -.4f);
        Part root = new Part(new Part(upper, right(.1f, 1.6f, -.4f), left(.5f, 1.2f, 1.1f), right(.5f, 1.2f, 1.1f)));
        assertNotNull(draw(root, 0, true, 1));
        parts.clear();
        assertNull(pairs.look(model, parts, corners.xyz, BOX, true));
        upper.corners.add(new float[]{.5f, .5f, .5f});
        assertNotNull(draw(root, 0, true, 1));
        upper.corners.forEach(c -> c[0] = Float.NaN);
        assertNull(draw(root, 0, true, 1));
        upper.corners.clear();
        upper.wing(.1f, .1f, 1.6f, -.4f);
        assertNotNull(draw(root, 0, true, 1));
    }

    @Test
    void singlePairTimeoutResetsOnModelChange() {
        for (int i = 0; i < 1201; i++) {
            assertNull(pairs.look(model, parts, corners.xyz, BOX, true));
        }
        Part root = new Part(new Part(left(.1f, 1.6f, -.4f), right(.1f, 1.6f, -.4f),
                left(.5f, 1.2f, 1.1f), right(.5f, 1.2f, 1.1f)));
        assertNull(draw(root, 0, true, 1));
        assertNull(pairs.look(new Object(), parts, corners.xyz, BOX, true));
        assertNotNull(draw(root, 0, true, 1));
    }

    @Test
    void noBonesNoPairs() {
        corners.addVertex(1, 0, 0);
        assertNull(pairs.look(model, parts, corners.xyz, BOX, true));
    }
}
