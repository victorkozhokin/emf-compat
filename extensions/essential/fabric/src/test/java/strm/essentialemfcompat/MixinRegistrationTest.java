package strm.essentialemfcompat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MixinRegistrationTest {
    private record Transformer(Processor processor) {}

    static final class Processor {
        private String selected;

        void select(String environment) {
            selected = environment;
        }
    }

    @Test
    void failedSelectionRetriesOnlySelectionWhenTheTransformerIsReady() throws ReflectiveOperationException {
        var registration = new MixinRegistration();
        var events = new ArrayList<String>();
        Runnable queue = () -> events.add("queue");
        assertFalse(registration.selected());
        assertThrows(NoSuchFieldException.class, () -> registration.register(queue,
                () -> MixinRegistration.select(new Object(), String.class, "early")));
        assertFalse(registration.selected());
        var processor = new Processor();
        var transformer = new Transformer(processor);
        assertThrows(NoSuchMethodException.class, () -> registration.register(queue,
                () -> MixinRegistration.select(transformer, Integer.class, 1)));
        assertTrue(registration.register(queue, () -> MixinRegistration.select(transformer, String.class, "client")));
        assertTrue(registration.selected());
        assertFalse(registration.register(queue, () -> fail("already selected")));
        assertEquals("client", processor.selected);
        assertEquals(List.of("queue"), events);
    }

    @Test
    void failedQueueingDoesNotSkipQueueingAtClientInit() throws ReflectiveOperationException {
        var registration = new MixinRegistration();
        assertThrows(IllegalStateException.class, () -> registration.register(
                () -> { throw new IllegalStateException(); }, () -> fail("not queued")));
        assertFalse(registration.selected());
        var events = new ArrayList<String>();
        assertTrue(registration.register(() -> events.add("queue"), () -> events.add("select")));
        assertEquals(List.of("queue", "select"), events);
    }
}
