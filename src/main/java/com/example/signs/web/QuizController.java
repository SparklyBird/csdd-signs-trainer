package com.example.signs.web;

import com.example.signs.model.QuizAttempt;
import com.example.signs.service.QuizService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Locale;

@Controller
public class QuizController {

    private static final String SESSION_KEY = "attempt";

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    // --- random test config --------------------------------------------------

    @GetMapping("/quiz/random")
    public String random(Model model) {
        model.addAttribute("signCount", quizService.signCount());
        return "random";
    }

    @GetMapping("/quiz/custom")
    public String custom(Model model, Locale locale) {
        model.addAttribute("signs", quizService.summaries(locale.getLanguage()));
        model.addAttribute("categories", quizService.categoryKeys());
        model.addAttribute("signCount", quizService.signCount());
        return "custom";
    }

    // --- starting a test -----------------------------------------------------

    @PostMapping("/quiz/start/custom")
    public String startCustom(@RequestParam(name = "codes", required = false) List<String> codes,
                              HttpSession session) {
        session.setAttribute(SESSION_KEY, quizService.buildCustom(codes));
        return "redirect:/quiz/question";
    }

    @GetMapping("/quiz/start/random")
    public String startRandom(@RequestParam(name = "count", defaultValue = "10") int count,
                              HttpSession session) {
        session.setAttribute(SESSION_KEY, quizService.buildRandom(count));
        return "redirect:/quiz/question";
    }

    // --- running the test ----------------------------------------------------

    @GetMapping("/quiz/question")
    public String question(HttpSession session, Model model, Locale locale) {
        QuizAttempt attempt = attempt(session);
        if (attempt == null) {
            return "redirect:/";
        }
        if (attempt.isFinished()) {
            return "redirect:/quiz/result";
        }
        model.addAttribute("q", quizService.renderCurrent(attempt, locale.getLanguage()));
        model.addAttribute("number", attempt.questionNumber());
        model.addAttribute("total", attempt.total());
        model.addAttribute("answered", attempt.isCurrentAnswered());
        model.addAttribute("chosen", attempt.currentAnswer());
        model.addAttribute("correct", attempt.isCurrentCorrect());
        model.addAttribute("lastQuestion", attempt.getIndex() == attempt.total() - 1);
        return "question";
    }

    @PostMapping("/quiz/answer")
    public String answer(@RequestParam("choice") int choice, HttpSession session) {
        QuizAttempt attempt = attempt(session);
        if (attempt == null || attempt.isFinished()) {
            return "redirect:/";
        }
        attempt.answerCurrent(choice);
        return "redirect:/quiz/question"; // PRG -> renders in answered state
    }

    @GetMapping("/quiz/next")
    public String next(HttpSession session) {
        QuizAttempt attempt = attempt(session);
        if (attempt == null) {
            return "redirect:/";
        }
        attempt.next();
        return attempt.isFinished() ? "redirect:/quiz/result" : "redirect:/quiz/question";
    }

    @GetMapping("/quiz/result")
    public String result(HttpSession session, Model model, Locale locale) {
        QuizAttempt attempt = attempt(session);
        if (attempt == null) {
            return "redirect:/";
        }
        int correct = attempt.correctCount();
        int total = attempt.total();
        model.addAttribute("questions", quizService.renderAll(attempt, locale.getLanguage()));
        model.addAttribute("answers", attempt.getAnswers());
        model.addAttribute("correct", correct);
        model.addAttribute("total", total);
        model.addAttribute("percent", total == 0 ? 0 : Math.round(correct * 100.0 / total));
        return "result";
    }

    @GetMapping("/quiz/restart")
    public String restart(HttpSession session) {
        session.removeAttribute(SESSION_KEY);
        return "redirect:/";
    }

    private QuizAttempt attempt(HttpSession session) {
        Object a = session.getAttribute(SESSION_KEY);
        return a instanceof QuizAttempt qa ? qa : null;
    }
}
