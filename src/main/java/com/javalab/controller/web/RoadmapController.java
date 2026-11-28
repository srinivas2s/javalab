package com.javalab.controller.web;

import com.javalab.domain.enums.Difficulty;
import com.javalab.dto.response.TopicDetailDto;
import com.javalab.dto.response.TopicSummaryDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.CurriculumService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class RoadmapController {

    private final CurriculumService curriculumService;
    private final CurrentUserService currentUserService;

    public RoadmapController(CurriculumService curriculumService, CurrentUserService currentUserService) {
        this.curriculumService = curriculumService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/roadmap")
    public String roadmap(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean bookmarked,
            Model model) {

        Long userId = currentUserService.requireCurrentUserId();
        List<TopicSummaryDto> allTopics = curriculumService.listTopics(userId, null, null, null, null);
        List<TopicSummaryDto> filtered = curriculumService.listTopics(userId, q, difficulty, status, bookmarked);

        Map<String, List<TopicSummaryDto>> grouped = filtered.stream()
                .collect(Collectors.groupingBy(
                        TopicSummaryDto::moduleName,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        long completedCount = allTopics.stream().filter(t -> "COMPLETED".equals(t.status())).count();

        model.addAttribute("modules", grouped);
        model.addAttribute("totalTopics", allTopics.size());
        model.addAttribute("completedTopics", completedCount);
        model.addAttribute("filteredCount", filtered.size());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("selectedDifficulty", difficulty == null ? "" : difficulty.name());
        model.addAttribute("selectedStatus", status == null ? "" : status);
        model.addAttribute("bookmarkedOnly", Boolean.TRUE.equals(bookmarked));
        model.addAttribute("difficulties", Difficulty.values());
        return "learner/roadmap";
    }

    @GetMapping("/topics/{slug}")
    public String topicDetail(@PathVariable String slug, Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        TopicDetailDto detail = curriculumService.getTopicDetailBySlug(userId, slug);
        model.addAttribute("detail", detail);
        return "learner/topic-detail";
    }
}
