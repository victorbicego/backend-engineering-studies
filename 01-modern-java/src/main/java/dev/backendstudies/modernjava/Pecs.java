package dev.backendstudies.modernjava;

import java.util.Collection;
import java.util.Comparator;

/**
 * Lesson 1.9: PECS (producer extends, consumer super) in method signatures.
 */
public final class Pecs {

    private Pecs() {}

    /** Producer extends: reads values from any collection of subtypes of {@code T}. */
    public static <T extends Comparable<? super T>> T largest(Collection<? extends T> items) {
        return items.stream().max(Comparator.<T>naturalOrder()).orElseThrow();
    }

    /** Consumer super: writes into any collection that accepts {@code T} or a supertype. */
    public static <T> void copyInto(Collection<? extends T> source, Collection<? super T> destination) {
        destination.addAll(source);
    }
}
