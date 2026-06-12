package com.eduardo.linkedinscraper;

import com.eduardo.linkedinscraper.infrastructure.cache.RedisOps;
import com.eduardo.linkedinscraper.infrastructure.cache.SeenCache;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SeenCacheTest {

    @Test
    void unseenThenSeen() {
        RedisOps ops = mock(RedisOps.class);
        when(ops.exists("seen:123")).thenReturn(false, true);
        SeenCache cache = new SeenCache(ops);

        assertFalse(cache.isSeen("123"));
        cache.markSeen("123");
        assertTrue(cache.isSeen("123"));

        verify(ops).set("seen:123", "1");
    }

    @Test
    void markSeenIsNamespaced() {
        RedisOps ops = mock(RedisOps.class);
        SeenCache cache = new SeenCache(ops);
        cache.markSeen("42");
        verify(ops).set("seen:42", "1");
    }
}
