package com.blogforge.user.dto;

import com.blogforge.user.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

public class UserDto {

    @Data
    public static class CreateRequest {
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 50, message = "Username must be 3–50 characters")
        private String username;

        @Email(message = "Valid email is required")
        @NotBlank
        private String email;

        @NotBlank
        @Size(min = 8, message = "Password must be at least 8 characters")
        private String password;

        private String fullName;
        private String bio;
    }

    @Data
    public static class UpdateRequest {
        @Size(max = 100)
        private String fullName;

        @Size(max = 500)
        private String bio;
    }

    @Data @Builder
    public static class Response {
        private Long id;
        private String username;
        private String email;
        private String fullName;
        private String bio;
        private User.Role role;
        private Instant createdAt;

        public static Response from(User user) {
            return Response.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .email(user.getEmail())
                    .fullName(user.getFullName())
                    .bio(user.getBio())
                    .role(user.getRole())
                    .createdAt(user.getCreatedAt())
                    .build();
        }
    }
}
