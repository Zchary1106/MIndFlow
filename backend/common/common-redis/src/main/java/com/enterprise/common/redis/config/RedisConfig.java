package com.enterprise.common.redis.config;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONReader;
import com.alibaba.fastjson2.JSONWriter;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

/**
 * Redis Configuration
 * 
 * @author Enterprise AI Team
 */
@Configuration
@EnableCaching
public class RedisConfig {

    /**
     * Configure RedisTemplate with custom serializers
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        
        // Key serializer - String
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        
        // Value serializer - JSON
        FastJson2RedisSerializer<Object> jsonSerializer = new FastJson2RedisSerializer<>(Object.class);
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);
        
        template.afterPropertiesSet();
        return template;
    }

    /**
     * Configure StringRedisTemplate
     */
    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        StringRedisTemplate template = new StringRedisTemplate();
        template.setConnectionFactory(connectionFactory);
        return template;
    }

    /**
     * Configure Cache Manager
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                // Default TTL: 30 minutes
                .entryTtl(Duration.ofMinutes(30))
                // Disable caching null values
                .disableCachingNullValues()
                // Key prefix
                .prefixCacheNameWith("enterprise:cache:")
                // Key serializer
                .serializeKeysWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new StringRedisSerializer()))
                // Value serializer
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(config)
                // ==================== Custom cache configurations ====================
                // User related - longer TTL for stable data
                .withCacheConfiguration("user", config.entryTtl(Duration.ofHours(1)))
                .withCacheConfiguration("user:profile", config.entryTtl(Duration.ofHours(2)))
                .withCacheConfiguration("user:permissions", config.entryTtl(Duration.ofMinutes(30)))
                
                // Authentication - token caching
                .withCacheConfiguration("token", config.entryTtl(Duration.ofHours(24)))
                .withCacheConfiguration("token:blacklist", config.entryTtl(Duration.ofDays(7)))
                
                // Q&A related - shorter TTL for dynamic data
                .withCacheConfiguration("qa:cache", config.entryTtl(Duration.ofMinutes(10)))
                .withCacheConfiguration("qa:history", config.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration("qa:hot", config.entryTtl(Duration.ofMinutes(15)))
                
                // Document related
                .withCacheConfiguration("document", config.entryTtl(Duration.ofMinutes(30)))
                .withCacheConfiguration("document:list", config.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration("document:stats", config.entryTtl(Duration.ofMinutes(10)))
                
                // Task related
                .withCacheConfiguration("task", config.entryTtl(Duration.ofMinutes(15)))
                .withCacheConfiguration("task:list", config.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration("task:stats", config.entryTtl(Duration.ofMinutes(10)))
                
                // Hot data - very short TTL, high frequency access
                .withCacheConfiguration("hotdata", config.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration("hotdata:ranking", config.entryTtl(Duration.ofMinutes(1)))
                
                // Config data - longer TTL
                .withCacheConfiguration("config", config.entryTtl(Duration.ofHours(6)))
                .withCacheConfiguration("dictionary", config.entryTtl(Duration.ofHours(12)))
                
                .build();
    }

    /**
     * FastJson2 Redis Serializer
     */
    public static class FastJson2RedisSerializer<T> implements RedisSerializer<T> {
        
        private final Class<T> clazz;

        public FastJson2RedisSerializer(Class<T> clazz) {
            this.clazz = clazz;
        }

        @Override
        public byte[] serialize(T t) {
            if (t == null) {
                return new byte[0];
            }
            return JSON.toJSONBytes(t, JSONWriter.Feature.WriteClassName);
        }

        @Override
        public T deserialize(byte[] bytes) {
            if (bytes == null || bytes.length == 0) {
                return null;
            }
            return JSON.parseObject(bytes, clazz, JSONReader.Feature.SupportAutoType);
        }
    }
}
