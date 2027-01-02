package strm.essentialemfcompat;

import dbrighthd.elytratrails.rendering.Emitter;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WingEmittersTest {
    private static final Vec3 LEFT = new Vec3(1, 2, 3);
    private static final Vec3 RIGHT = new Vec3(-1, 2, 3);

    @Test
    void listSamplersPreserveIdentityOnFallback() {
        List<Emitter> empty = List.of();
        assertSame(empty, WingEmitters.replaceOrKeep(empty, LEFT, RIGHT, null, null, null, 1));
        var pair = List.of(new Emitter(Vec3.ZERO, true, "elytra", "left", true),
                new Emitter(Vec3.ZERO, false, "elytra", "right", true));
        assertSame(pair, WingEmitters.replaceOrKeep(pair, LEFT, RIGHT, null, null, new HashMap<>(), 1));
        assertEquals(LEFT, WingEmitters.replaceOrKeep(pair, LEFT, RIGHT, null, null, null, 1).getFirst().position());
    }

    @Test
    void movesBothNestedFaPlayerTipsWithoutRenamingOrReorderingThem() {
        // FA+ Player keeps both tips under right_wing. The final bone determines the side.
        for (String model : List.of("elytra", "elytra2")) {
            var right = new Emitter(Vec3.ZERO, false, model, "/right_wing/wings/right_wing2/rightWingTip", true);
            var left = new Emitter(Vec3.ZERO, true, model, "/right_wing/wings/left_wing2/leftWingTip", true);
            var body = new Emitter(Vec3.ZERO, false, "player", "/body/trailSpawner", true);
            var original = List.of(right, left);
            var snap = new HashMap<Integer, List<Emitter>>();
            snap.put(7, List.of(body, right, left));

            var tips = WingEmitters.replace(original, LEFT, RIGHT, snap, 7);
            assertNotNull(tips);
            assertEquals(2, tips.size());
            assertEquals(new Emitter(RIGHT, false, model, right.boneName(), true), tips.get(0));
            assertEquals(new Emitter(LEFT, true, model, left.boneName(), true), tips.get(1));
            assertSame(body, snap.get(7).get(0));
            assertSame(tips.get(0), snap.get(7).get(1));
            assertSame(tips.get(1), snap.get(7).get(2));
            assertEquals(tips, WingEmitters.replace(original, LEFT, RIGHT, null, 7));
        }
    }

    @Test
    void keepsOrdinaryTipsAndRejectsUnrelatedModelsAndIncompletePairs() {
        var left = new Emitter(Vec3.ZERO, true, "elytra", "/leftWingTip", true);
        var right = new Emitter(Vec3.ZERO, false, "elytra", "/rightWingTip", true);
        assertNotNull(WingEmitters.replace(List.of(left, right), LEFT, RIGHT, null, 7));
        for (var other : List.of(
                new Emitter(Vec3.ZERO, false, "player", "/body/rightWingTip", true),
                new Emitter(Vec3.ZERO, false, "elytra", "/wings/rightWingTip", false),
                new Emitter(Vec3.ZERO, true, "elytra", "/wings/leftWingTip", true))) {
            var original = List.of(left, other);
            var snap = new HashMap<Integer, List<Emitter>>();
            snap.put(7, original);
            assertNull(WingEmitters.replace(original, LEFT, RIGHT, snap, 7));
            assertSame(original, snap.get(7));
        }
    }

    @Test
    void addsTheSecondPairAfterTheFirstInTheListAndInTheSnapEntries() {
        var lowerLeft = new Vec3(1, 1, 3);
        var lowerRight = new Vec3(-1, 1, 3);
        var right = new Emitter(Vec3.ZERO, false, "elytra", "/rightWingTip", true);
        var left = new Emitter(Vec3.ZERO, true, "elytra", "/leftWingTip", true);
        var body = new Emitter(Vec3.ZERO, false, "player", "/body/trailSpawner", true);
        var snap = new HashMap<Integer, List<Emitter>>();
        snap.put(7, List.of(body, right, left));
        var tips = WingEmitters.replace(List.of(right, left), LEFT, RIGHT, lowerLeft, lowerRight, snap, 7);
        assertEquals(List.of(RIGHT, LEFT, lowerRight, lowerLeft), tips.stream().map(Emitter::position).toList());
        assertEquals(List.of(false, true, false, true), tips.stream().map(Emitter::isLeftWing).toList());
        assertEquals(5, snap.get(7).size());
        assertSame(body, snap.get(7).get(0));
        assertEquals(tips, snap.get(7).subList(1, 5));
        // An incomplete second pair leaves the two tips
        assertEquals(2, WingEmitters.replace(List.of(right, left), LEFT, RIGHT, lowerLeft, null, null, 7).size());
    }
}
