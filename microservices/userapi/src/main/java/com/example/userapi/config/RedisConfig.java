package com.example.userapi.config;

import com.example.api.UserResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;

import java.time.Duration;

@Configuration
@EnableCaching
public class RedisConfig {

        /**
         * Redis ObjectMapper for proper Java 8 date/time support
         */
        @Bean
        public ObjectMapper redisObjectMapper() {
                ObjectMapper objectMapper = new ObjectMapper();
                objectMapper.registerModule(new JavaTimeModule()); // support LocalDateTime
                objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS); // ISO format
                return objectMapper;
        }

        /**
         * Reactive Redis Template for custom serialization
         */
        @Bean
        public ReactiveRedisTemplate<String, UserResponse> reactiveRedisTemplate(
                        ReactiveRedisConnectionFactory factory,
                        ObjectMapper objectMapper) {

                Jackson2JsonRedisSerializer<UserResponse> serializer = new Jackson2JsonRedisSerializer<>(
                                UserResponse.class);
                serializer.setObjectMapper(objectMapper);

                RedisSerializationContext<String, UserResponse> context = RedisSerializationContext
                                .<String, UserResponse>newSerializationContext()
                                .key(new StringRedisSerializer())
                                .value(RedisSerializationContext.SerializationPair.fromSerializer(serializer))
                                .hashKey(new StringRedisSerializer())
                                .hashValue(RedisSerializationContext.SerializationPair.fromSerializer(serializer))
                                .build();

                return new ReactiveRedisTemplate<>(factory, context);
        }

        /**
         * RedisCacheManager for @Cacheable support
         */
        @Bean
        public RedisCacheManager cacheManager(
                        RedisConnectionFactory connectionFactory,
                        ObjectMapper redisObjectMapper) {

                GenericJackson2JsonRedisSerializer serializer = new GenericJackson2JsonRedisSerializer(
                                redisObjectMapper);

                RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                                .entryTtl(Duration.ofMinutes(10))
                                .serializeValuesWith(
                                                RedisSerializationContext.SerializationPair.fromSerializer(serializer));

                return RedisCacheManager.builder(connectionFactory)
                                .cacheDefaults(config)
                                .build();
        }
}
