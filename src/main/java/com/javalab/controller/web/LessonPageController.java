package com.javalab.controller.web;

import com.javalab.dto.response.LessonDetailDto;
import com.javalab.repository.LessonRepository;
import com.javalab.security.CurrentUserService;
import com.javalab.service.LessonService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LessonPageController {

    private final LessonService lessonService;
    private final LessonRepository lessonRepository;
    private final CurrentUserService currentUserService;

    public LessonPageController(
            LessonService lessonService,
            LessonRepository lessonRepository,
            CurrentUserService currentUserService) {
        this.lessonService = lessonService;
        this.lessonRepository = lessonRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/lessons/{id}")
    public String lessonPage(@PathVariable Long id, Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        LessonDetailDto lesson = lessonService.openLesson(userId, id);
        model.addAttribute("lesson", lesson);
        return "learner/lesson";
    }

    @GetMapping("/lessons/slug/{slug}")
    public String lessonBySlug(@PathVariable String slug) {
        return lessonRepository.findBySlug(slug)
                .map(lesson -> "redirect:/lessons/" + lesson.getId())
                .orElse("redirect:/roadmap");
    }

    @PostMapping("/lessons/{id}/complete")
    public String toggleComplete(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean completed) {
        Long userId = currentUserService.requireCurrentUserId();
        lessonService.setLessonCompletion(userId, id, completed);
        return "redirect:/lessons/" + id;
    }
}
