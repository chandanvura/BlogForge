package com.blogforge.post.service;

import com.blogforge.common.exception.ResourceNotFoundException;
import com.blogforge.post.dto.PostDto;
import com.blogforge.post.model.Post;
import com.blogforge.post.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.text.Normalizer;
import java.util.HashSet;
import java.util.Locale;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;

    private static final Pattern NON_LATIN  = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern MULTI_DASH = Pattern.compile("-+");

    @Transactional
    public PostDto.Response createPost(PostDto.CreateRequest request) {
        String slug = generateUniqueSlug(request.getTitle());

        Post post = Post.builder()
                .title(request.getTitle())
                .slug(slug)
                .content(request.getContent())
                .excerpt(request.getExcerpt())
                .authorId(request.getAuthorId())
                .tags(request.getTags() != null ? request.getTags() : new HashSet<>())
                .status(request.getStatus())
                .build();

        if (request.getStatus() == Post.Status.PUBLISHED) {
            post.setPublishedAt(Instant.now());
        }

        Post saved = postRepository.save(post);
        log.info("Created post: '{}' (slug={}, author={})", saved.getTitle(), saved.getSlug(), saved.getAuthorId());
        return PostDto.Response.from(saved);
    }

    // FIX: Removed @Cacheable from getPostById and getPostBySlug.
    // @Cacheable blocks the method body from running on cache hits,
    // which means incrementViewCount would never fire after the first call.
    // View counting and caching are now separated: controller calls recordView() explicitly.
    @Transactional(readOnly = true)
    public PostDto.Response getPostById(Long id) {
        log.debug("Fetching post id={}", id);
        return postRepository.findById(id)
                .map(PostDto.Response::from)
                .orElseThrow(() -> new ResourceNotFoundException("Post", id));
    }

    @Transactional(readOnly = true)
    public PostDto.Response getPostBySlug(String slug) {
        log.debug("Fetching post slug={}", slug);
        return postRepository.findBySlug(slug)
                .map(PostDto.Response::from)
                .orElseThrow(() -> new ResourceNotFoundException("Post", slug));
    }

    // Dedicated view counter — called explicitly by controller AFTER response is built
    @Transactional
    public void recordView(Long id) {
        postRepository.incrementViewCount(id);
    }

    @Transactional(readOnly = true)
    public Page<PostDto.Summary> getPublishedPosts(Pageable pageable) {
        return postRepository.findByStatus(Post.Status.PUBLISHED, pageable)
                .map(PostDto.Summary::from);
    }

    @Transactional(readOnly = true)
    public Page<PostDto.Summary> getPostsByAuthor(Long authorId, Pageable pageable) {
        return postRepository.findByAuthorId(authorId, pageable)
                .map(PostDto.Summary::from);
    }

    // FIX: allEntries=true — evicts ALL keys in the "posts" cache region.
    // Previously key="#id" only removed "posts::1" but left "posts::my-slug" stale.
    // Since we cache by both id and slug, we must wipe the whole region on any write.
    @CacheEvict(value = "posts", allEntries = true)
    @Transactional
    public PostDto.Response updatePost(Long id, PostDto.UpdateRequest request) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post", id));

        if (request.getTitle()   != null) post.setTitle(request.getTitle());
        if (request.getContent() != null) post.setContent(request.getContent());
        if (request.getExcerpt() != null) post.setExcerpt(request.getExcerpt());
        if (request.getTags()    != null) post.setTags(request.getTags());

        if (request.getStatus() != null && request.getStatus() != post.getStatus()) {
            post.setStatus(request.getStatus());
            if (request.getStatus() == Post.Status.PUBLISHED && post.getPublishedAt() == null) {
                post.setPublishedAt(Instant.now());
            }
        }

        return PostDto.Response.from(postRepository.save(post));
    }

    @CacheEvict(value = "posts", allEntries = true)
    @Transactional
    public void deletePost(Long id) {
        if (!postRepository.existsById(id)) {
            throw new ResourceNotFoundException("Post", id);
        }
        postRepository.deleteById(id);
        log.info("Deleted post id={}", id);
    }

    private String generateUniqueSlug(String title) {
        String normalized = Normalizer.normalize(title, Normalizer.Form.NFD);
        String slug = NON_LATIN.matcher(
                        WHITESPACE.matcher(normalized.toLowerCase(Locale.ENGLISH))
                                  .replaceAll("-"))
                               .replaceAll("");
        slug = MULTI_DASH.matcher(slug).replaceAll("-");
        // Strip leading/trailing dashes
        slug = slug.replaceAll("^-+|-+$", "");

        String candidate = slug;
        int suffix = 1;
        while (postRepository.existsBySlug(candidate)) {
            candidate = slug + "-" + suffix++;
        }
        return candidate;
    }
}
