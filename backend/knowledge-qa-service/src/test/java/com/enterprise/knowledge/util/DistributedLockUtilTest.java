package com.enterprise.knowledge.util;

import com.enterprise.knowledge.config.RedissonConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for DistributedLockUtil
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DistributedLockUtil Unit Tests")
class DistributedLockUtilTest {

    @Mock
    private RedissonClient redissonClient;

    @Mock
    private RLock rLock;

    private DistributedLockUtil lockUtil;

    @BeforeEach
    void setUp() {
        lockUtil = new DistributedLockUtil(redissonClient);
    }

    @Test
    @DisplayName("Should execute action when lock acquired")
    void executeWithLock_WhenLockAcquired_ExecutesAction() throws InterruptedException {
        // Given
        String lockKey = "test-lock";
        AtomicBoolean executed = new AtomicBoolean(false);

        when(redissonClient.getLock(lockKey)).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);

        // When
        String result = lockUtil.executeWithLock(lockKey, 10, 30, () -> {
            executed.set(true);
            return "success";
        });

        // Then
        assertThat(result).isEqualTo("success");
        assertThat(executed.get()).isTrue();
        verify(rLock).unlock();
    }

    @Test
    @DisplayName("Should throw exception when lock not acquired")
    void executeWithLock_WhenLockNotAcquired_ThrowsException() throws InterruptedException {
        // Given
        String lockKey = "test-lock";

        when(redissonClient.getLock(lockKey)).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(false);

        // When & Then
        assertThatThrownBy(() -> lockUtil.executeWithLock(lockKey, 10, 30, () -> "success"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Failed to acquire lock");

        verify(rLock, never()).unlock();
    }

    @Test
    @DisplayName("Should call fallback when lock not acquired")
    void tryLockWithFallback_WhenLockNotAcquired_CallsFallback() throws InterruptedException {
        // Given
        String lockKey = "test-lock";

        when(redissonClient.getLock(lockKey)).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(false);

        // When
        String result = lockUtil.tryLockWithFallback(lockKey, 10, 30,
                () -> "success",
                () -> "fallback");

        // Then
        assertThat(result).isEqualTo("fallback");
        verify(rLock, never()).unlock();
    }

    @Test
    @DisplayName("Should execute main action when lock acquired with fallback")
    void tryLockWithFallback_WhenLockAcquired_ExecutesMainAction() throws InterruptedException {
        // Given
        String lockKey = "test-lock";

        when(redissonClient.getLock(lockKey)).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);

        // When
        String result = lockUtil.tryLockWithFallback(lockKey, 10, 30,
                () -> "success",
                () -> "fallback");

        // Then
        assertThat(result).isEqualTo("success");
        verify(rLock).unlock();
    }

    @Test
    @DisplayName("Should unlock even when action throws exception")
    void executeWithLock_WhenActionThrows_StillUnlocks() throws InterruptedException {
        // Given
        String lockKey = "test-lock";

        when(redissonClient.getLock(lockKey)).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class))).thenReturn(true);

        // When & Then
        assertThatThrownBy(() -> lockUtil.executeWithLock(lockKey, 10, 30, () -> {
            throw new RuntimeException("Action failed");
        })).isInstanceOf(RuntimeException.class)
           .hasMessageContaining("Action failed");

        verify(rLock).unlock();
    }

    @Test
    @DisplayName("Should handle lock interrupted exception")
    void executeWithLock_WhenInterrupted_ThrowsException() throws InterruptedException {
        // Given
        String lockKey = "test-lock";

        when(redissonClient.getLock(lockKey)).thenReturn(rLock);
        when(rLock.tryLock(anyLong(), anyLong(), any(TimeUnit.class)))
                .thenThrow(new InterruptedException("Interrupted"));

        // When & Then
        assertThatThrownBy(() -> lockUtil.executeWithLock(lockKey, 10, 30, () -> "success"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("interrupted");
    }
}
