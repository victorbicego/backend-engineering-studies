package dev.backendstudies.modernjava;

import java.util.function.Function;

/**
 * Lessons 1.2 and 1.9: a generic sealed result type.
 */
public sealed interface Result<T> {

    record Success<T>(T value) implements Result<T> {}

    record Failure<T>(String reason) implements Result<T> {}

    default <R> Result<R> map(Function<? super T, ? extends R> mapper) {
        return switch (this) {
            case Success<T>(var value) -> new Success<>(mapper.apply(value));
            case Failure<T>(var reason) -> new Failure<>(reason);
        };
    }
}
