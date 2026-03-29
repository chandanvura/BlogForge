package com.blogforge.user.service;

import com.blogforge.common.exception.ResourceNotFoundException;
import com.blogforge.user.dto.UserDto;
import com.blogforge.user.model.User;
import com.blogforge.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserDto.Response createUser(UserDto.CreateRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already taken: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .bio(request.getBio())
                .build();

        User saved = userRepository.save(user);
        log.info("Created user: {} (id={})", saved.getUsername(), saved.getId());
        return UserDto.Response.from(saved);
    }

    // Cache user lookups in Redis — TTL configured in application.yaml
    @Cacheable(value = "users", key = "#id")
    @Transactional(readOnly = true)
    public UserDto.Response getUserById(Long id) {
        log.debug("Fetching user id={} (cache miss)", id);
        return userRepository.findById(id)
                .map(UserDto.Response::from)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    @Cacheable(value = "users", key = "#username")
    @Transactional(readOnly = true)
    public UserDto.Response getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(UserDto.Response::from)
                .orElseThrow(() -> new ResourceNotFoundException("User", username));
    }

    @Transactional(readOnly = true)
    public Page<UserDto.Response> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserDto.Response::from);
    }

    @CacheEvict(value = "users", key = "#id")
    @Transactional
    public UserDto.Response updateUser(Long id, UserDto.UpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));

        if (request.getFullName() != null) user.setFullName(request.getFullName());
        if (request.getBio() != null)      user.setBio(request.getBio());

        return UserDto.Response.from(userRepository.save(user));
    }

    @CacheEvict(value = "users", key = "#id")
    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User", id);
        }
        userRepository.deleteById(id);
        log.info("Deleted user id={}", id);
    }
}
