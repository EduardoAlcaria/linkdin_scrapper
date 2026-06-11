package com.eduardo.linkedinscraper;

/** Minimal Redis operations the cache needs. Abstracted for testability. */
public interface RedisOps {

    boolean exists(String key);

    void set(String key, String value);
}
