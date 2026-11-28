package com.gymflow.web;

import com.gymflow.model.Enums.Role;
import com.gymflow.service.BusinessException;
import com.gymflow.service.UserService;
import com.gymflow.web.form.UserForm;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Staff account management (admins only; also enforced in SecurityConfig). */
@Controller
@RequestMapping("/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("users", userService.all());
        return "users/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new UserForm());
        model.addAttribute("roles", Role.values());
        return "users/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") UserForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                userService.create(form);
                redirect.addFlashAttribute("success", "Account \"" + form.getUsername() + "\" created");
                return "redirect:/users";
            } catch (BusinessException ex) {
                result.rejectValue("username", "taken", ex.getMessage());
            }
        }
        model.addAttribute("roles", Role.values());
        return "users/form";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        try {
            userService.toggleEnabled(id, principal.getName());
            redirect.addFlashAttribute("success", "Account updated");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/users";
    }

    @PostMapping("/{id}/reset-password")
    public String resetPassword(@PathVariable Long id, @RequestParam String newPassword,
                                RedirectAttributes redirect) {
        try {
            userService.resetPassword(id, newPassword);
            redirect.addFlashAttribute("success", "Password reset");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/users";
    }
}
