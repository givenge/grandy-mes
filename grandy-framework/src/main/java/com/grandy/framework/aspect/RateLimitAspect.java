package com.grandy.framework.aspect;

import cn.dev33.satoken.stp.StpUtil;
import com.grandy.framework.annotation.RateLimit;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.framework.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 基于 Redis 固定窗口计数器（含本地内存降级）的接口限流切面
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RedisTemplate<String, Object> redisTemplate;

    private final ConcurrentHashMap<String, LocalWindow> localFallback = new ConcurrentHashMap<>();

    @Before("@annotation(rateLimit)")
    public void checkRateLimit(JoinPoint joinPoint, RateLimit rateLimit) {
        String subject = resolveSubject(rateLimit.byUser());
        String methodSig = joinPoint.getSignature().getDeclaringType().getSimpleName() + "." + joinPoint.getSignature().getName();
        String cacheKey = rateLimit.key() + methodSig + ":" + subject;

        long count = incrementCounter(cacheKey, rateLimit.windowSeconds());
        if (count > rateLimit.maxRequests()) {
            log.warn("触发接口限流: key={}, count={}, limit={}/{}s", cacheKey, count, rateLimit.maxRequests(), rateLimit.windowSeconds());
            throw new BusinessException(ResultCode.FAIL, rateLimit.message());
        }
    }

    long incrementCounter(String key, int windowSeconds) {
        try {
            Long val = redisTemplate.opsForValue().increment(key);
            if (val != null && val == 1L) {
                redisTemplate.expire(key, windowSeconds, TimeUnit.SECONDS);
            }
            if (val != null) {
                return val;
            }
        } catch (Exception e) {
            log.debug("Redis 限流降级为本地内存窗口: {}", e.getMessage());
        }
        return incrementLocal(key, windowSeconds);
    }

    long incrementLocal(String key, int windowSeconds) {
        long now = System.currentTimeMillis();
        long expireAt = now + windowSeconds * 1000L;
        LocalWindow window = localFallback.compute(key, (k, existing) -> {
            if (existing == null || now > existing.expireAt) {
                return new LocalWindow(expireAt, new AtomicInteger(1));
            }
            existing.counter.incrementAndGet();
            return existing;
        });
        return window.counter.get();
    }

    private String resolveSubject(boolean byUser) {
        if (byUser) {
            try {
                if (StpUtil.isLogin()) {
                    return "u:" + StpUtil.getLoginIdAsString();
                }
            } catch (Exception ignored) {
            }
        }
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            return "ip:" + IpUtils.getIpAddr(req);
        }
        return "global";
    }

    private record LocalWindow(long expireAt, AtomicInteger counter) {}
}
