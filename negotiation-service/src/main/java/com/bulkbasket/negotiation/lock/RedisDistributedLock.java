package com.bulkbasket.negotiation.lock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RedisDistributedLock {

    private static final Logger log = LoggerFactory.getLogger(RedisDistributedLock.class);
    private final StringRedisTemplate redisTemplate;

    public RedisDistributedLock(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public boolean acquireLock(String lockKey, Duration expireTime) {
        try {
            Boolean success = redisTemplate.opsForValue().setIfAbsent(lockKey, "LOCKED", expireTime);
            return Boolean.TRUE.equals(success);
        } catch (Exception e) {
            log.warn("Redis lock error for key {}: {}. Falling back to permit execution.", lockKey, e.getMessage());
            return true;
        }
    }

    public void releaseLock(String lockKey) {
        try {
            redisTemplate.delete(lockKey);
        } catch (Exception e) {
            log.warn("Redis unlock error for key {}: {}", lockKey, e.getMessage());
        }
    }
}
