package com.javalab.controller.web;

import com.javalab.dto.response.DsaProblemDetailDto;
import com.javalab.dto.response.DsaProblemSummaryDto;
import com.javalab.security.CurrentUserService;
import com.javalab.service.DsaPlaygroundService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class PlaygroundPageController {

    private static final String DEFAULT_SCRATCHPAD = """
            import java.util.*;

            public class Main {
                public static void main(String[] args) {
                    var topics = List.of("Syntax", "OOP", "Collections", "Streams");
                    System.out.println("Hello from JavaLab 21 Playground!");
                    topics.stream()
                          .map(String::toUpperCase)
                          .forEach(System.out::println);
                }
            }
            """;

    private final DsaPlaygroundService playgroundService;
    private final CurrentUserService currentUserService;

    public PlaygroundPageController(DsaPlaygroundService playgroundService, CurrentUserService currentUserService) {
        this.playgroundService = playgroundService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/playground")
    public String playgroundHome(
            @RequestParam(defaultValue = "dsa") String mode,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String status,
            Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        List<DsaProblemSummaryDto> allProblems = playgroundService.listProblems(userId, null, null, null);
        List<DsaProblemSummaryDto> filtered = playgroundService.listProblems(userId, null, difficulty, status);

        DsaProblemDetailDto activeProblem = null;
        if (!"sandbox".equalsIgnoreCase(mode) && !allProblems.isEmpty()) {
            String targetSlug = filtered.isEmpty() ? allProblems.get(0).slug() : filtered.get(0).slug();
            activeProblem = playgroundService.getProblemDetail(userId, targetSlug);
        }

        long solvedCount = allProblems.stream().filter(p -> "SOLVED".equals(p.status())).count();

        model.addAttribute("mode", "sandbox".equalsIgnoreCase(mode) ? "sandbox" : "dsa");
        model.addAttribute("problems", filtered);
        model.addAttribute("totalProblems", allProblems.size());
        model.addAttribute("solvedProblems", solvedCount);
        model.addAttribute("activeProblem", activeProblem);
        model.addAttribute("selectedDifficulty", difficulty == null ? "" : difficulty);
        model.addAttribute("selectedStatus", status == null ? "" : status);
        model.addAttribute("defaultScratchpad", DEFAULT_SCRATCHPAD.stripTrailing());
        return "learner/playground";
    }

    @GetMapping("/playground/{slug}")
    public String playgroundProblem(@PathVariable String slug, Model model) {
        Long userId = currentUserService.requireCurrentUserId();
        List<DsaProblemSummaryDto> allProblems = playgroundService.listProblems(userId, null, null, null);
        DsaProblemDetailDto activeProblem = playgroundService.getProblemDetail(userId, slug);
        long solvedCount = allProblems.stream().filter(p -> "SOLVED".equals(p.status())).count();

        model.addAttribute("mode", "dsa");
        model.addAttribute("problems", allProblems);
        model.addAttribute("totalProblems", allProblems.size());
        model.addAttribute("solvedProblems", solvedCount);
        model.addAttribute("activeProblem", activeProblem);
        model.addAttribute("selectedDifficulty", "");
        model.addAttribute("selectedStatus", "");
        model.addAttribute("defaultScratchpad", DEFAULT_SCRATCHPAD.stripTrailing());
        return "learner/playground";
    }
}
