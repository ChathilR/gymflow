package com.gymflow.web;

import com.gymflow.service.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.time.LocalDate;

/** Values every page needs (gym name, currency) and friendly 404 handling. */
@ControllerAdvice
public class GlobalControllerAdvice {

    @Value("${gymflow.name:GymFlow}")
    private String gymName;

    @Value("${gymflow.currency:$}")
    private String currency;

    @ModelAttribute("gymName")
    public String gymName() {
        return gymName;
    }

    @ModelAttribute("currency")
    public String currency() {
        return currency;
    }

    @ModelAttribute("today")
    public LocalDate today() {
        return LocalDate.now();
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NotFoundException ex, Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("error", "Not found");
        model.addAttribute("message", ex.getMessage());
        return "error";
    }
}
