package com.blogforge.post.controller;

import com.blogforge.common.dto.ApiResponse;
import com.blogforge.post.dto.PostDto;
import com.blogforge.post.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/posts")
@RequiredArgsConstructor
@Tag(name = "Posts", description = "Blog post management endpoints")
public class PostController {

    private final PostService postService;

    @PostMapping
    @Operation(summary = "Create a new post")
    public ResponseEntity<ApiResponse<PostDto.Response>> createPost(
            @Valid @RequestBody PostDto.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Post created", postService.createPost(request)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get post by ID (increments view count)")
    public ResponseEntity<ApiResponse<PostDto.Response>> getPostById(@PathVariable Long id) {
        PostDto.Response post = postService.getPostById(id);
        // FIX: record view after fetching, separate from cache logic
        postService.recordView(id);
        return ResponseEntity.ok(ApiResponse.ok(post));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Get post by URL slug (increments view count)")
    public ResponseEntity<ApiResponse<PostDto.Response>> getPostBySlug(@PathVariable String slug) {
        PostDto.Response post = postService.getPostBySlug(slug);
        // FIX: record view after fetching
        postService.recordView(post.getId());
        return ResponseEntity.ok(ApiResponse.ok(post));
    }

    @GetMapping
    @Operation(summary = "List all published posts (paginated)")
    public ResponseEntity<ApiResponse<Page<PostDto.Summary>>> getPublishedPosts(
            @PageableDefault(size = 10, sort = "publishedAt") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(postService.getPublishedPosts(pageable)));
    }

    @GetMapping("/author/{authorId}")
    @Operation(summary = "List posts by author")
    public ResponseEntity<ApiResponse<Page<PostDto.Summary>>> getPostsByAuthor(
            @PathVariable Long authorId,
            @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(postService.getPostsByAuthor(authorId, pageable)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update a post")
    public ResponseEntity<ApiResponse<PostDto.Response>> updatePost(
            @PathVariable Long id,
            @Valid @RequestBody PostDto.UpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Post updated", postService.updatePost(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a post")
    public ResponseEntity<ApiResponse<Void>> deletePost(@PathVariable Long id) {
        postService.deletePost(id);
        return ResponseEntity.ok(ApiResponse.ok("Post deleted", null));
    }
}
