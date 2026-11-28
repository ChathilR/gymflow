package com.gymflow.web;

import com.gymflow.model.MembershipPlan;
import com.gymflow.model.Trainer;
import com.gymflow.service.BusinessException;
import com.gymflow.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Membership plans and trainers. Everyone can view; only admins can change them. */
@Controller
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    // ---------------- Plans ----------------

    @GetMapping("/plans")
    public String plans(Model model) {
        model.addAttribute("plans", catalogService.allPlans());
        return "plans/list";
    }

    @GetMapping("/plans/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String newPlan(Model model) {
        model.addAttribute("plan", new MembershipPlan());
        return "plans/form";
    }

    @GetMapping("/plans/{id}/edit")
    @PreAuthorize("hasRole('ADMIN')")
    public String editPlan(@PathVariable Long id, Model model) {
        model.addAttribute("plan", catalogService.getPlan(id));
        return "plans/form";
    }

    @PostMapping("/plans")
    @PreAuthorize("hasRole('ADMIN')")
    public String savePlan(@Valid @ModelAttribute("plan") MembershipPlan plan, BindingResult result,
                           RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "plans/form";
        }
        if (plan.getId() != null) {
            // Keep the current active flag when editing; it is changed with the toggle button.
            plan.setActive(catalogService.getPlan(plan.getId()).isActive());
        }
        catalogService.savePlan(plan);
        redirect.addFlashAttribute("success", "Plan \"" + plan.getName() + "\" saved");
        return "redirect:/plans";
    }

    @PostMapping("/plans/{id}/toggle")
    @PreAuthorize("hasRole('ADMIN')")
    public String togglePlan(@PathVariable Long id, RedirectAttributes redirect) {
        catalogService.togglePlan(id);
        redirect.addFlashAttribute("success", "Plan updated");
        return "redirect:/plans";
    }

    @PostMapping("/plans/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String deletePlan(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            catalogService.deletePlan(id);
            redirect.addFlashAttribute("success", "Plan deleted");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/plans";
    }

    // ---------------- Trainers ----------------

    @GetMapping("/trainers")
    public String trainers(Model model) {
        List<Trainer> trainers = catalogService.allTrainers();
        model.addAttribute("trainers", trainers);
        model.addAttribute("memberCounts", catalogService.memberCountsByTrainer(trainers));
        return "trainers/list";
    }

    @GetMapping("/trainers/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String newTrainer(Model model) {
        model.addAttribute("trainer", new Trainer());
        return "trainers/form";
    }

    @GetMapping("/trainers/{id}/edit")
    @PreAuthorize("hasRole('ADMIN')")
    public String editTrainer(@PathVariable Long id, Model model) {
        model.addAttribute("trainer", catalogService.getTrainer(id));
        return "trainers/form";
    }

    @PostMapping("/trainers")
    @PreAuthorize("hasRole('ADMIN')")
    public String saveTrainer(@Valid @ModelAttribute("trainer") Trainer trainer, BindingResult result,
                              RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "trainers/form";
        }
        catalogService.saveTrainer(trainer);
        redirect.addFlashAttribute("success", "Trainer \"" + trainer.getFullName() + "\" saved");
        return "redirect:/trainers";
    }

    @PostMapping("/trainers/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String deleteTrainer(@PathVariable Long id, RedirectAttributes redirect) {
        catalogService.deleteTrainer(id);
        redirect.addFlashAttribute("success", "Trainer removed; their members are now unassigned");
        return "redirect:/trainers";
    }
}
