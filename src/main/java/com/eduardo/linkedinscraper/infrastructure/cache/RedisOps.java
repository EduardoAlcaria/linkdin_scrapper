package com.eduardo.linkedinscraper.infrastructure.cache;

public interface RedisOps {

    boolean exists(String key);

    void set(String key, String value);
}
