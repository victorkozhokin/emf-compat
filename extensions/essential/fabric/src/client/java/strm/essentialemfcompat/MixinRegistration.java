package strm.essentialemfcompat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Essential may arrive between preLaunch and client init. Retry selection without queuing twice. */
final class MixinRegistration {
    private enum Phase { WAITING, QUEUED, SELECTED }

    private volatile Phase phase = Phase.WAITING;

    @FunctionalInterface
    interface Selection {
        void run() throws ReflectiveOperationException;
    }

    boolean selected() {
        return phase == Phase.SELECTED;
    }

    // EssentialMixins.add serializes the two entrypoints.
    boolean register(Runnable enqueue, Selection selection) throws ReflectiveOperationException {
        if (selected()) return false;
        if (phase == Phase.WAITING) {
            enqueue.run();
            phase = Phase.QUEUED;
        }
        selection.run();
        phase = Phase.SELECTED;
        return true;
    }

    static void select(Object transformer, Class<?> environmentType, Object environment)
            throws ReflectiveOperationException {
        Field processorField = transformer.getClass().getDeclaredField("processor");
        processorField.setAccessible(true);
        Object processor = processorField.get(transformer);
        Method select = processor.getClass().getDeclaredMethod("select", environmentType);
        select.setAccessible(true);
        select.invoke(processor, environment);
    }
}
