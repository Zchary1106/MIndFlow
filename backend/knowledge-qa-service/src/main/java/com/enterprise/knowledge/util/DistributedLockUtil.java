package com.enterprise.knowledge.util;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RReadWriteLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 分布式锁工具类
 * 基于 Redisson 实现
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DistributedLockUtil {

    private final RedissonClient redissonClient;

    /**
     * 锁前缀
     */
    private static final String LOCK_PREFIX = "lock:";

    /**
     * 获取锁并执行任务
     * 
     * @param lockKey 锁的 key
     * @param waitTime 等待时间
     * @param leaseTime 锁持有时间
     * @param unit 时间单位
     * @param supplier 要执行的任务
     * @return 任务结果
     */
    public <T> T executeWithLock(String lockKey, long waitTime, long leaseTime, 
            TimeUnit unit, Supplier<T> supplier) {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + lockKey);
        boolean locked = false;
        
        try {
            locked = lock.tryLock(waitTime, leaseTime, unit);
            if (locked) {
                log.debug("Acquired lock: {}", lockKey);
                return supplier.get();
            } else {
                log.warn("Failed to acquire lock: {}", lockKey);
                throw new LockAcquisitionException("无法获取锁: " + lockKey);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockAcquisitionException("获取锁被中断: " + lockKey, e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
                log.debug("Released lock: {}", lockKey);
            }
        }
    }

    /**
     * 获取锁并执行任务（使用默认超时时间）
     */
    public <T> T executeWithLock(String lockKey, Supplier<T> supplier) {
        return executeWithLock(lockKey, 10, 30, TimeUnit.SECONDS, supplier);
    }

    /**
     * 获取锁并执行任务（无返回值）
     */
    public void executeWithLock(String lockKey, long waitTime, long leaseTime, 
            TimeUnit unit, Runnable runnable) {
        executeWithLock(lockKey, waitTime, leaseTime, unit, () -> {
            runnable.run();
            return null;
        });
    }

    /**
     * 获取锁并执行任务（无返回值，使用默认超时时间）
     */
    public void executeWithLock(String lockKey, Runnable runnable) {
        executeWithLock(lockKey, 10, 30, TimeUnit.SECONDS, runnable);
    }

    /**
     * 尝试获取锁
     */
    public boolean tryLock(String lockKey, long waitTime, long leaseTime, TimeUnit unit) {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + lockKey);
        try {
            return lock.tryLock(waitTime, leaseTime, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 释放锁
     */
    public void unlock(String lockKey) {
        RLock lock = redissonClient.getLock(LOCK_PREFIX + lockKey);
        if (lock.isHeldByCurrentThread()) {
            lock.unlock();
            log.debug("Released lock: {}", lockKey);
        }
    }

    /**
     * 获取读锁并执行任务
     */
    public <T> T executeWithReadLock(String lockKey, long waitTime, long leaseTime, 
            TimeUnit unit, Supplier<T> supplier) {
        RReadWriteLock rwLock = redissonClient.getReadWriteLock(LOCK_PREFIX + lockKey);
        RLock readLock = rwLock.readLock();
        boolean locked = false;
        
        try {
            locked = readLock.tryLock(waitTime, leaseTime, unit);
            if (locked) {
                log.debug("Acquired read lock: {}", lockKey);
                return supplier.get();
            } else {
                log.warn("Failed to acquire read lock: {}", lockKey);
                throw new LockAcquisitionException("无法获取读锁: " + lockKey);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockAcquisitionException("获取读锁被中断: " + lockKey, e);
        } finally {
            if (locked && readLock.isHeldByCurrentThread()) {
                readLock.unlock();
                log.debug("Released read lock: {}", lockKey);
            }
        }
    }

    /**
     * 获取写锁并执行任务
     */
    public <T> T executeWithWriteLock(String lockKey, long waitTime, long leaseTime, 
            TimeUnit unit, Supplier<T> supplier) {
        RReadWriteLock rwLock = redissonClient.getReadWriteLock(LOCK_PREFIX + lockKey);
        RLock writeLock = rwLock.writeLock();
        boolean locked = false;
        
        try {
            locked = writeLock.tryLock(waitTime, leaseTime, unit);
            if (locked) {
                log.debug("Acquired write lock: {}", lockKey);
                return supplier.get();
            } else {
                log.warn("Failed to acquire write lock: {}", lockKey);
                throw new LockAcquisitionException("无法获取写锁: " + lockKey);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockAcquisitionException("获取写锁被中断: " + lockKey, e);
        } finally {
            if (locked && writeLock.isHeldByCurrentThread()) {
                writeLock.unlock();
                log.debug("Released write lock: {}", lockKey);
            }
        }
    }

    /**
     * 锁获取异常
     */
    public static class LockAcquisitionException extends RuntimeException {
        public LockAcquisitionException(String message) {
            super(message);
        }

        public LockAcquisitionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
