package com.blogforge.post.dto;

import com.blogforge.post.model.Post;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Set;

public class PostDto {

    @Data
    public static class CreateRequest {
        @NotBlank(message = "Title is required")
        @Size(max = 255, message = "Title must be under 255 characters")
        private String title;

        @NotBlank(message = "Content is required")
        private String content;

        @Size(max = 500)
        private String excerpt;

        @NotNull(message = "Author ID is required")
        private Long authorId;

        private Set<String> tags;

        private Post.Status status = Post.Status.DRAFT;
    }

    @Data
    public static class UpdateRequest {
        @Size(max = 255)
        private String title;

        private String content;
        private String excerpt;
        private Set<String> tags;
        private Post.Status status;
    }

    @Data @Builder
    public static class Response {
        private Long id;
        private String title;
        private String slug;
        private String content;
        private String excerpt;
        private Long authorId;
        private Post.Status status;
        private Set<String> tags;
        private Integer viewCount;
        private Instant createdAt;
        private Instant updatedAt;
        private Instant publishedAt;

        public static Response from(Post post) {
            return Response.builder()
                    .id(post.getId())
                    .title(post.getTitle())
                    .slug(post.getSlug())
                    .content(post.getContent())
                    .excerpt(post.getExcerpt())
                    .authorId(post.getAuthorId())
                    .status(post.getStatus())
                    .tags(post.getTags())
                    .viewCount(post.getViewCount())
                    .createdAt(post.getCreatedAt())
                    .updatedAt(post.getUpdatedAt())
                    .publishedAt(post.getPublishedAt())
                    .build();
        }
    }

    @Data @Builder
    public static class Summary {
        private Long id;
        private String title;
        private String slug;
        private String excerpt;
        private Long authorId;
        private Post.Status status;
        private Set<String> tags;
        private Integer viewCount;
        private Instant publishedAt;

        public static Summary from(Post post) {
            return Summary.builder()
                    .id(post.getId())
                    .title(post.getTitle())
                    .slug(post.getSlug())
                    .excerpt(post.getExcerpt())
                    .authorId(post.getAuthorId())
                    .status(post.getStatus())
                    .tags(post.getTags())
                    .viewCount(post.getViewCount())
                    .publishedAt(post.getPublishedAt())
                    .build();
        }
    }
}
