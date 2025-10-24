package com.example.userapi.service;

import com.example.api.UserRequest;
import com.example.api.UserResponse;
import com.example.userapi.entity.User;
import com.example.userapi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict; 
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final UserRepository userRepository;
    private final ReactiveRedisTemplate<String, UserResponse> redisTemplate;

    public Mono<UserResponse> createUser(UserRequest request) {
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        return userRepository.save(user)
                .doOnSuccess(u -> log.info("User created: {}", u.getId()))
                .map(this::toResponse);
    }

    public Mono<UserResponse> getUserById(Long id) {
    String key = "users::" + id;

    return redisTemplate.opsForValue().get(key)
            .cast(UserResponse.class)
            .doOnNext(cached -> log.info("Redis cache hit for key {}: {}", key, cached))
            .switchIfEmpty(
                    userRepository.findById(id)
                            .map(this::toResponse)
                            .flatMap(u -> redisTemplate.opsForValue()
                                    .set(key, u, Duration.ofMinutes(10))
                                    .doOnSuccess(ok -> log.info("Saved key {} to Redis: {}", key, u))
                                    .thenReturn(u)
                            )
                            .doOnNext(u -> log.info("DB cache miss for key {}: {}", key, u))
            );
}


    public Flux<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .map(this::toResponse);
    }

    @CacheEvict(value = "users", key = "#id")
    public Mono<Void> deleteUser(Long id) {
        return userRepository.deleteById(id);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt());
    }

}