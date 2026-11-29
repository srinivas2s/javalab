package com.javalab.controller.web;

import com.javalab.domain.enums.BookmarkTargetType;
import com.javalab.dto.response.BookmarkDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.BookmarkService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Locale;

@Controller
public class BookmarkPageController {

    private final BookmarkService bookmarkService;
    private final CurrentUserService currentUserService;

    public BookmarkPageController(BookmarkService bookmarkService, CurrentUserService currentUserService) {
        this.bookmarkService = bookmarkService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/bookmarks")
    public String bookmarks(
            @RequestParam(required = false) BookmarkTargetType type,
            @RequestParam(required = false) String q,
            Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        List<BookmarkDto> items = bookmarkService.listBookmarks(userId, type);

        String normalizedQ = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        if (!normalizedQ.isBlank()) {
            items = items.stream()
                    .filter(b -> b.title().toLowerCase(Locale.ROOT).contains(normalizedQ)
                            || b.subtitle().toLowerCase(Locale.ROOT).contains(normalizedQ)
                            || (b.note() != null && b.note().toLowerCase(Locale.ROOT).contains(normalizedQ)))
                    .toList();
        }

        model.addAttribute("bookmarks", items);
        model.addAttribute("selectedType", type == null ? "" : type.name());
        model.addAttribute("q", q == null ? "" : q);
        return "learner/bookmarks";
    }

    @PostMapping("/bookmarks/{id}/delete")
    public String deleteBookmark(@PathVariable Long id) {
        Long userId = currentUserService.requireCurrentUserId();
        bookmarkService.deleteBookmark(userId, id);
        return "redirect:/bookmarks";
    }
}
