package com.eduardo.linkedinscraper.infrastructure.cache;

public final class SeenCache {

    private final RedisOps ops;

    public SeenCache(RedisOps ops) {
        this.ops = ops;
    }

    private static String key(String jobId) {
        return "seen:" + jobId;
    }

    public boolean isSeen(String jobId) {
        return ops.exists(key(jobId));
    }

    public void markSeen(String jobId) {
        ops.set(key(jobId), "1");
    }
}
