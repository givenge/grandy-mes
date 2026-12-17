package com.grandy.web.service;

import com.grandy.framework.aspect.RateLimitAspect;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RateLimitAspectTest {

    @SuppressWarnings("unchecked")
    @Test
    void localFallbackCounterIncrementsWithinWindow() throws Exception {
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("Redis down"));

        RateLimitAspect aspect = new RateLimitAspect(redisTemplate);
        Method method = RateLimitAspect.class.getDeclaredMethod("incrementCounter", String.class, int.class);
        method.setAccessible(true);

        long c1 = (long) method.invoke(aspect, "test:key:1", 60);
        long c2 = (long) method.invoke(aspect, "test:key:1", 60);
        long c3 = (long) method.invoke(aspect, "test:key:1", 60);

        assertEquals(1L, c1);
        assertEquals(2L, c2);
        assertEquals(3L, c3);
    }
}
