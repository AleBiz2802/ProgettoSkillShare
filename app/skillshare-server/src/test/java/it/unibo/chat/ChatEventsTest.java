package it.unibo.chat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChatEventsTest {
    private ChatEvents events;
    private final String anna = "anna";
    private final String luca = "luca";
    private int annaCalls;
    private int lucaCalls;
    private int secondCalls;
    private final Runnable annaListener = () -> annaCalls++;
    private final Runnable lucaListener = () -> lucaCalls++;

    @BeforeEach
    void setUp() {
        events = new ChatEvents();
    }

    @Test
    void notifyUsers_attachedUser_runsItsListener() {
        events.attach(anna, annaListener);
        events.notifyUsers(anna  );

        assertEquals(1, annaCalls);
    }
    @Test
    void notifyUsers_otherUsers_runsOnlyTheListenersOfTheIndicatedUsers() {
        events.attach(anna, annaListener);
        events.attach(luca, lucaListener);

        events.notifyUsers(luca  );

        assertEquals(0, annaCalls);
        assertEquals(1, lucaCalls);
    }
    @Test
    void notifyUsers_severalUsers_runsTheListenersOfAll() {
        events.attach(anna, annaListener);
        events.attach(luca, lucaListener);
        events.notifyUsers(anna, luca  );

        assertEquals(1, annaCalls);
        assertEquals(1, lucaCalls);
    }
    @Test
    void notifyUsers_sameUserTwice_runsTheListenerOnce() {
        events.attach(anna, annaListener);
        events.notifyUsers(anna, anna  );

        assertEquals(1, annaCalls);
    }
    @Test
    void notifyUsers_severalListenersOfOneUser_runsAllOfThem() {
        events.attach(anna, annaListener);
        events.attach(anna, () -> secondCalls++);
        events.notifyUsers(anna  );

        assertEquals(1, annaCalls);
        assertEquals(1, secondCalls);
    }
    @Test
    void notifyUsers_attachedTwice_runsTheListenerOnce() {
        events.attach(anna, annaListener);
        events.attach(anna, annaListener);

        events.notifyUsers(anna  );

        assertEquals(1, annaCalls);
    }
    @Test
    void notifyUsers_afterDetach_doesNotRunTheListener() {
        events.attach(anna, annaListener);
        events.detach(anna, annaListener);
        events.notifyUsers(anna  );

        assertEquals(0, annaCalls);
    }
    @Test
    void detach_oneOfTwoListeners_keepsTheOther() {
        events.attach(anna, annaListener);
        events.attach(anna, () -> secondCalls++);

        events.detach(anna, annaListener);
        events.notifyUsers(anna  );

        assertEquals(0, annaCalls);
        assertEquals(1, secondCalls);
    }
    @Test
    void detach_neverAttached_hasNoEffect() {
        events.attach(anna, annaListener);
        events.detach(anna, () -> {});
        events.detach(luca, () -> {});
        events.notifyUsers(anna  );

        assertEquals(1, annaCalls);
    }
    @Test
    void notifyUsers_userWithoutListenersOrNull_doesNothing() {
        events.attach(anna, annaListener);
        events.notifyUsers(luca, null);

        assertEquals(0, annaCalls);
    }
    @Test
    void notifyUsers_calledTwice_runsTheListenerAtEveryNotification() {
        events.attach(anna, annaListener);
        events.notifyUsers(anna  );
        events.notifyUsers(anna  );

        assertEquals(2, annaCalls);
    }
}
