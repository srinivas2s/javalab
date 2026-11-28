package com.javalab.controller.api;

import com.javalab.domain.enums.BookmarkTargetType;
import com.javalab.dto.ApiResponse;
import com.javalab.dto.request.CreateBookmarkRequest;
import com.javalab.dto.response.BookmarkDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.BookmarkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookmarks")
@Tag(name = "Bookmarks", description = "Save and organize bookmarked topics, lessons, and exercises")
public class BookmarkApiController {

    private final BookmarkService bookmarkService;
    private final CurrentUserService currentUserService;

    public BookmarkApiController(BookmarkService bookmarkService, CurrentUserService currentUserService) {
        this.bookmarkService = bookmarkService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Operation(summary = "List the learner's saved bookmarks")
    public ApiResponse<List<BookmarkDto>> listBookmarks(@RequestParam(required = false) BookmarkTargetType type) {
        Long userId = currentUserService.requireCurrentUserId();
        return ApiResponse.ok(bookmarkService.listBookmarks(userId, type));
    }

    @PostMapping
    @Operation(summary = "Bookmark a topic, lesson, or exercise")
    public ResponseEntity<ApiResponse<BookmarkDto>> createBookmark(@Valid @RequestBody CreateBookmarkRequest request) {
        Long userId = currentUserService.requireCurrentUserId();
        BookmarkDto dto = bookmarkService.createBookmark(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Bookmark saved", dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete one of the learner's bookmarks")
    public ResponseEntity<Void> deleteBookmark(@PathVariable Long id) {
        Long userId = currentUserService.requireCurrentUserId();
        bookmarkService.deleteBookmark(userId, id);
        return ResponseEntity.noContent().build();
    }
}
