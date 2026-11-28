package com.gymflow.web;

import com.gymflow.model.Enums.PaymentMethod;
import com.gymflow.model.Member;
import com.gymflow.model.Subscription;
import com.gymflow.service.BusinessException;
import com.gymflow.service.CatalogService;
import com.gymflow.service.MemberService;
import com.gymflow.service.SubscriptionService;
import com.gymflow.web.form.SubscriptionForm;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;

@Controller
@RequestMapping("/subscriptions")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;
    private final MemberService memberService;
    private final CatalogService catalogService;

    public SubscriptionController(SubscriptionService subscriptionService,
                                  MemberService memberService,
                                  CatalogService catalogService) {
        this.subscriptionService = subscriptionService;
        this.memberService = memberService;
        this.catalogService = catalogService;
    }

    /** New plan or renewal. A renewal starts the day after the current plan ends. */
    @GetMapping("/new")
    public String newForm(@RequestParam Long memberId,
                          @RequestParam(required = false) Long planId,
                          Model model) {
        Member member = memberService.get(memberId);
        SubscriptionForm form = new SubscriptionForm();
        form.setMemberId(memberId);
        form.setPlanId(planId);

        LocalDate start = LocalDate.now();
        for (Subscription s : subscriptionService.forMember(member)) {
            if (!s.isCancelled() && !s.getEndDate().isBefore(start)) {
                start = s.getEndDate().plusDays(1);
            }
        }
        form.setStartDate(start);
        return showForm(model, form, member);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") SubscriptionForm form, BindingResult result,
                         Principal principal, Model model, RedirectAttributes redirect) {
        Member member = memberService.get(form.getMemberId());
        if (result.hasErrors()) {
            return showForm(model, form, member);
        }
        try {
            Subscription s = subscriptionService.create(form, principal.getName());
            redirect.addFlashAttribute("success", s.getPlan().getName() + " plan added for "
                    + member.getFullName() + " (until " + s.getEndDate() + ")");
            return "redirect:/members/" + member.getId();
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return showForm(model, form, member);
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirect) {
        Subscription s = subscriptionService.get(id);
        Long memberId = s.getMember().getId();
        try {
            subscriptionService.cancel(id);
            redirect.addFlashAttribute("success", "Subscription cancelled");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/members/" + memberId;
    }

    private String showForm(Model model, SubscriptionForm form, Member member) {
        model.addAttribute("form", form);
        model.addAttribute("member", member);
        model.addAttribute("plans", catalogService.activePlans());
        model.addAttribute("methods", PaymentMethod.values());
        return "subscriptions/form";
    }
}
