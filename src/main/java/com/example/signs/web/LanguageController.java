package com.example.signs.web;

import com.example.signs.config.WebConfig;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

@Controller
public class LanguageController {

    private final LocaleResolver localeResolver;

    public LanguageController(LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    /** Set the UI language and bounce back to wherever the user came from. */
    @GetMapping("/lang/{code}")
    public String change(@PathVariable String code,
                         HttpServletRequest request,
                         HttpServletResponse response) {
        if (WebConfig.SUPPORTED.contains(code)) {
            localeResolver.setLocale(request, response, new Locale(code));
        }
        String referer = request.getHeader("Referer");
        return "redirect:" + (StringUtils.hasText(referer) ? referer : "/");
    }
}
