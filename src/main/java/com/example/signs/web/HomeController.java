package com.example.signs.web;

import com.example.signs.service.QuizService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Locale;

@Controller
public class HomeController {

    private final QuizService quizService;

    public HomeController(QuizService quizService) {
        this.quizService = quizService;
    }

    /** Home page: browse-only sign catalog with category filter + search (no selection). */
    @GetMapping("/")
    public String catalog(Model model, Locale locale) {
        model.addAttribute("signs", quizService.summaries(locale.getLanguage()));
        model.addAttribute("categories", quizService.categoryKeys());
        model.addAttribute("signCount", quizService.signCount());
        return "catalog";
    }
}
