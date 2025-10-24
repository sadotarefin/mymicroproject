package com.example.userapi.service;

import com.example.api.UserRequest;
import com.example.api.UserResponse;
import com.example.userapi.entity.User;
import com.example.userapi.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {
    private final UserRepository userRepository;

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

    @Cacheable(value = "users", key = "#id")
    public Mono<UserResponse> getUserById(Long id) {
        return userRepository.findById(id)
                .map(this::toResponse)
                .cache(); // ensures result caching inside Mono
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