package fun.nightvisuals.optimization;

import java.util.Iterator;
import java.util.function.Predicate;

public final class CollectionCleanup {

    private CollectionCleanup() {
    }

    public static <T> void removeIf(Iterable<T> iterable, Predicate<T> predicate) {
        Iterator<T> iterator = iterable.iterator();
        while (iterator.hasNext()) {
            if (predicate.test(iterator.next())) {
                iterator.remove();
            }
        }
    }
}
