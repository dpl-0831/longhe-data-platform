package com.agrismart.server.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * 幂等键缓存：创建类接口携带 Idempotency-Key 时，24 小时内相同键返回首次结果。
 * 演示用内存实现；生产环境应替换为 Redis 等共享存储。
 */
@Service
public class IdempotencyService {

    private static final long TTL_MILLIS = 24 * 60 * 60 * 1000L;

    private final Map<String, Entry> cache = new ConcurrentHashMap<>();

    public <T> T execute(String key, Supplier<T> action) {
        return execute("default", key, action);
    }

    /**
     * 按接口命名空间隔离幂等键，避免不同接口复用同一个 Idempotency-Key 时取到类型不匹配的结果。
     */
    public synchronized <T> T execute(String namespace, String key, Supplier<T> action) {
        if (key == null || key.isBlank()) {
            return action.get();
        }
        String cacheKey = namespace + ":" + key;
        long now = System.currentTimeMillis();
        Entry entry = cache.get(cacheKey);
        if (entry != null && now - entry.at() < TTL_MILLIS) {
            @SuppressWarnings("unchecked")
            T value = (T) entry.value();
            return value;
        }
        T value = action.get();
        cache.put(cacheKey, new Entry(value, now));
        return value;
    }

    private record Entry(Object value, long at) {
    }
}
