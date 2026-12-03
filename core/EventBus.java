package sugilanon.core;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * OBSERVER PATTERN (OOP: abstraction + polymorphism) built on two data structures:
 * an EnumMap (GameEvent -> list) for O(1) lookup of who listens to what, and an ArrayList of listeners.
 * The code that makes something happen (the World opens a portal, the Libro finds a creature) never has to know who reacts.
 * This is also a SINGLETON: there is exactly one bus.
 */
public final class EventBus {
    /** Things that can happen in the game. */
    public enum GameEvent { PORTAL_OPENED, ENEMY_DISCOVERED, REWARD_RECEIVED, DIALOGUE_FINISHED }

    private static final EventBus INSTANCE = new EventBus();
    private final Map<GameEvent, List<Consumer<Object>>> listeners = new EnumMap<>(GameEvent.class);

    private EventBus() { }

    public static EventBus get() { return INSTANCE; }

    /** Registers a reaction. The payload type depends on the event (a String name for discoveries and rewards). */
    public void subscribe(GameEvent event, Consumer<Object> listener) {
        listeners.computeIfAbsent(event, e -> new ArrayList<>()).add(listener);
    }

    public void publish(GameEvent event, Object payload) {
        List<Consumer<Object>> list = listeners.get(event);
        if (list == null) return;
        for (Consumer<Object> l : new ArrayList<>(list)) l.accept(payload);                  // copy: a listener may subscribe while we notify
    }

    public void publish(GameEvent event) { publish(event, null); }
}
