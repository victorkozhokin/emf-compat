package strm.essentialemfcompat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class WingAccessTest {
    public record Live(State player) {
        public Manager wearablesManager() {
            return player.essential$getCosmetics().wearablesManager();
        }
    }

    @Test
    void livePlayersUseTheSameCategoryAndVisibilityChecksAsSnapshots() {
        var access = new WingAccess(name -> switch (name) {
            case "gg.essential.cosmetics.CosmeticsRenderState", "gg.essential.cosmetics.CosmeticsRenderState$Live" -> Live.class;
            default -> lookup(name);
        }, error -> fail(error), State.class);
        var back = new Instance(new Cosmetic("x", new Slot("WINGS"), Map.of("BACK", 1)),
                new Locator(true), new Object());
        assertFalse(access.shownOn(state(back, Map.of())));
        assertTrue(access.shownOn(state(item("WINGS", true), Map.of())));
        assertFalse(access.shownOn(state(item("WINGS", false), Map.of())));
        assertFalse(access.shownOn(state(item("WINGS", true), Map.of("cosmetic", Set.of(Part.BODY)))));
        assertFalse(access.shownOn(new Object()));
    }

    enum Part { HEAD, BODY }

    record State(Cosmetics essential$getCosmetics) {}
    record Cosmetics(Manager wearablesManager) {}
    record Manager(Map<String, Instance> getModels, Visibility getState) {}
    record Visibility(Map<String, Set<?>> getHiddenParts) {}
    record Instance(Cosmetic getCosmetic, Locator getLocator, Object getModel) {}
    record Locator(boolean getWearableVisible) {}
    record Cosmetic(String getId, Slot getSlot, Map<String, Integer> getCategories) {}
    record Slot(String getId) {}

    private static Class<?> lookup(String name) throws ClassNotFoundException {
        return switch (name) {
            case "gg.essential.mixins.impl.client.model.PlayerEntityRenderStateExt" -> State.class;
            case "gg.essential.cosmetics.CosmeticsRenderState" -> Cosmetics.class;
            case "gg.essential.cosmetics.WearablesManager" -> Manager.class;
            case "gg.essential.cosmetics.CosmeticsState" -> Visibility.class;
            case "gg.essential.model.ModelInstance" -> Instance.class;
            case "gg.essential.cosmetics.state.WearableLocator" -> Locator.class;
            case "gg.essential.network.cosmetics.Cosmetic" -> Cosmetic.class;
            case "gg.essential.mod.cosmetics.CosmeticSlot" -> Slot.class;
            default -> throw new ClassNotFoundException(name);
        };
    }

    private static Instance item(String slot, boolean visible) {
        return new Instance(new Cosmetic("cosmetic", new Slot(slot), Map.of("WINGS", 0)), new Locator(visible), new Object());
    }

    private static State state(Instance item, Map<String, Set<?>> hidden) {
        return new State(new Cosmetics(new Manager(Map.of("slot", item), new Visibility(hidden))));
    }

    @Test
    void bothRenderPathsRequireTheWingSlotAndCategoryOnTheSameCosmetic() {
        var access = new WingAccess(WingAccessTest::lookup, error -> fail(error));
        var backInWingSlot = new Cosmetic("a", new Slot("WINGS"), Map.of("BACK", 1));
        var wingsInBackSlot = new Cosmetic("b", new Slot("BACK"), Map.of("WINGS", 1));
        var visible = new Locator(true);
        var first = new Instance(backInWingSlot, visible, new Object());
        var second = new Instance(wingsInBackSlot, visible, new Object());
        var manager = new Manager(Map.of("a", first, "b", second), new Visibility(Map.of()));
        assertFalse(access.shownOn(new State(new Cosmetics(manager))));
        assertFalse(access.isWings(first));
        assertFalse(access.isWings(second));
        assertFalse(access.shownOn(state(first, Map.of())));

        var missing = new Instance(null, visible, new Object());
        assertFalse(access.isWings(missing));
        assertFalse(access.isWings(new Instance(new Cosmetic("c", null, Map.of("WINGS", 1)), visible, new Object())));
        assertFalse(access.isWings(new Instance(new Cosmetic("d", new Slot("WINGS"), null), visible, new Object())));
        assertFalse(access.isWings(new Instance(new Cosmetic("e", new Slot("WINGS"), Map.of()), visible, new Object())));
        var wings = new Instance(new Cosmetic("f", new Slot("WINGS"), Map.of("EVENT", 1, "WINGS", 0)), visible, new Object());
        assertTrue(access.isWings(wings));
        assertTrue(access.shownOn(state(wings, Map.of())));
    }

    @Test
    void onlyVisibleWingSlotsCanReplaceTheElytra() {
        var access = new WingAccess(WingAccessTest::lookup, error -> fail(error));
        assertFalse(access.shownOn(new Object()));
        assertFalse(access.shownOn(new State(null)));
        assertFalse(access.shownOn(new State(new Cosmetics(null))));
        var back = item("BACK", true);
        assertFalse(access.shownOn(state(back, Map.of())));
        assertFalse(access.isWings(back));
        assertFalse(access.isWings(item(null, true)));
        assertFalse(access.isWings(item("wings", true)));
        var wings = item("WINGS", true);
        assertTrue(access.isWings(wings));
        assertSame(wings.getModel(), access.modelOf(wings));
        assertTrue(access.shownOn(state(wings, Map.of())));
        assertTrue(access.shownOn(state(wings, Map.of("cosmetic", Set.of("BODY", Part.HEAD)))));
        assertFalse(access.shownOn(state(wings, Map.of("cosmetic", Set.of(Part.BODY)))));
        assertFalse(access.shownOn(state(item("WINGS", false), Map.of())));
        var both = new Manager(Map.of("a", back, "b", wings), new Visibility(Map.of("different", Set.of(Part.BODY))));
        assertTrue(access.shownOn(new State(new Cosmetics(both))));
    }

    @Test
    void partialDiscoveryIsRetriedAndOnlyACompleteBindingIsCached() {
        var attempts = new AtomicInteger();
        var access = new WingAccess(name -> {
            if (attempts.incrementAndGet() == 5) throw new ClassNotFoundException(name);
            return lookup(name);
        }, error -> fail(error));
        access.prepare();
        assertEquals(5, attempts.get());
        assertTrue(access.shownOn(state(item("WINGS", true), Map.of())));
        assertEquals(13, attempts.get());
        access.prepare();
        assertFalse(access.isWings(item("BACK", true)));
        assertEquals(13, attempts.get());
    }

    @Test
    void failedDrawDisablesFurtherProbesAndReportsOnlyOnce() {
        var errors = new ArrayList<Throwable>();
        var access = new WingAccess(name -> Object.class, errors::add);
        var instance = item("WINGS", true);
        assertFalse(access.shownOn(state(instance, Map.of())));
        assertFalse(access.shownOn(state(instance, Map.of())));
        assertFalse(access.isWings(instance));
        access.prepare();
        assertSame(instance, access.modelOf(instance));
        assertEquals(1, errors.size());
        assertInstanceOf(NoSuchMethodException.class, errors.getFirst());
    }

    @Test
    void badModelInstanceFallsBackAndDisablesTheBinding() {
        var errors = new ArrayList<Throwable>();
        var access = new WingAccess(WingAccessTest::lookup, errors::add);
        assertFalse(access.isWings(new Object()));
        assertFalse(access.isWings(item("WINGS", true)));
        assertEquals(1, errors.size());
    }
}
