package dev.backendstudies.algorithms;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LruCacheTest {

    @Test
    void evictsTheLeastRecentlyUsedEntry() {
        var cache = new LruCache<String, Integer>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");          // "a" becomes the most recently used
        cache.put("c", 3);       // evicts "b"

        assertThat(cache.get("b")).isNull();
        assertThat(cache.get("a")).isEqualTo(1);
        assertThat(cache.get("c")).isEqualTo(3);
        assertThat(cache.size()).isEqualTo(2);
    }

    @Test
    void overwritingAnExistingKeyDoesNotEvict() {
        var cache = new LruCache<String, Integer>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("a", 10);      // same key: updates the value and makes "a" the most recently used

        assertThat(cache.size()).isEqualTo(2);
        assertThat(cache.get("a")).isEqualTo(10);
        assertThat(cache.get("b")).isEqualTo(2);
    }

    @Test
    void capacityOneKeepsOnlyTheLastEntry() {
        var cache = new LruCache<String, Integer>(1);
        cache.put("a", 1);
        cache.put("b", 2);

        assertThat(cache.get("a")).isNull();
        assertThat(cache.get("b")).isEqualTo(2);
        assertThat(cache.size()).isEqualTo(1);
    }

    @Test
    void missingKeysStayMissingAfterSeveralEvictions() {
        var cache = new LruCache<Integer, Integer>(2);
        for (int i = 0; i < 10; i++) {
            cache.put(i, i * i);
        }

        assertThat(cache.get(0)).isNull();
        assertThat(cache.get(7)).isNull();
        assertThat(cache.get(42)).isNull();
        assertThat(cache.get(8)).isEqualTo(64);
        assertThat(cache.get(9)).isEqualTo(81);
    }

    @Test
    void rejectsInvalidCapacity() {
        assertThatThrownBy(() -> new LruCache<String, Integer>(0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
