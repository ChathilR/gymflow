package com.gymflow.web;

import com.gymflow.service.BusinessException;
import com.gymflow.service.DashboardService;
import com.gymflow.service.UserService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Login page, dashboard and the signed-in user's profile. */
@Controller
public class HomeController {

    private final DashboardService dashboardService;
    private final UserService userService;

    public HomeController(DashboardService dashboardService, UserService userService) {
        this.dashboardService = dashboardService;
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            return "redirect:/";
        }
        return "login";
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("d", dashboardService.load());
        return "dashboard";
    }

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {
        model.addAttribute("user", userService.getByUsername(principal.getName()));
        return "profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(Principal principal,
                                 @RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 RedirectAttributes redirect) {
        try {
            if (!newPassword.equals(confirmPassword)) {
                throw new BusinessException("New passwords do not match");
            }
            userService.changeOwnPassword(principal.getName(), currentPassword, newPassword);
            redirect.addFlashAttribute("success", "Password changed");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/profile";
    }
}
