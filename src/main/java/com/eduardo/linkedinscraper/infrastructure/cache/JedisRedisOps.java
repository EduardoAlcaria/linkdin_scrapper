package com.eduardo.linkedinscraper.infrastructure.cache;

import redis.clients.jedis.JedisPooled;

public final class JedisRedisOps implements RedisOps, AutoCloseable {

    private final JedisPooled jedis;

    public JedisRedisOps(String host, int port) {
        this.jedis = new JedisPooled(host, port);
    }

    @Override
    public boolean exists(String key) {
        return jedis.exists(key);
    }

    @Override
    public void set(String key, String value) {
        jedis.set(key, value);
    }

    @Override
    public void close() {
        jedis.close();
    }
}
