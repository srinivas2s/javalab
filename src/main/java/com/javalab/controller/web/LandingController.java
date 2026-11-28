package com.javalab.controller.web;

import com.javalab.domain.entity.Topic;
import com.javalab.repository.LessonRepository;
import com.javalab.repository.QuizRepository;
import com.javalab.repository.TopicRepository;
import com.javalab.security.CurrentUserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class LandingController {

    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final QuizRepository quizRepository;
    private final CurrentUserService currentUserService;

    public LandingController(
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            QuizRepository quizRepository,
            CurrentUserService currentUserService) {
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.quizRepository = quizRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/")
    public String landing(Model model) {
        List<Topic> allTopics = topicRepository.findAllWithPrerequisiteOrderByRoadmap();
        Map<String, List<Topic>> modules = allTopics.stream()
                .collect(Collectors.groupingBy(
                        Topic::getModuleName,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
        model.addAttribute("modules", modules);
        model.addAttribute("topicCount", allTopics.size());
        model.addAttribute("lessonCount", lessonRepository.count());
        model.addAttribute("quizCount", quizRepository.count());
        model.addAttribute("signedIn", currentUserService.findCurrentUserId().isPresent());
        return "public/landing";
    }
}
