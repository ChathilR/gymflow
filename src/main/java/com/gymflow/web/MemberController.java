package com.gymflow.web;

import com.gymflow.model.Enums.Gender;
import com.gymflow.model.Enums.MemberStatus;
import com.gymflow.model.Member;
import com.gymflow.model.Payment;
import com.gymflow.model.Subscription;
import com.gymflow.service.*;
import com.gymflow.web.form.MemberForm;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/members")
public class MemberController {

    private static final int PAGE_SIZE = 12;

    private final MemberService memberService;
    private final CatalogService catalogService;
    private final SubscriptionService subscriptionService;
    private final PaymentService paymentService;
    private final AttendanceService attendanceService;

    public MemberController(MemberService memberService,
                            CatalogService catalogService,
                            SubscriptionService subscriptionService,
                            PaymentService paymentService,
                            AttendanceService attendanceService) {
        this.memberService = memberService;
        this.catalogService = catalogService;
        this.subscriptionService = subscriptionService;
        this.paymentService = paymentService;
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(required = false) MemberStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        Page<Member> members = memberService.search(q, status, page, PAGE_SIZE);
        model.addAttribute("members", members);
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("statuses", MemberStatus.values());
        return "members/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        return showForm(model, new MemberForm(), null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") MemberForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return showForm(model, form, null);
        }
        Member member = memberService.create(form);
        redirect.addFlashAttribute("success", member.getFullName() + " was registered as " + member.getMemberCode()
                + ". Add a membership plan below.");
        return "redirect:/members/" + member.getId();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Member member = memberService.get(id);
        List<Subscription> subscriptions = subscriptionService.forMember(member);
        List<Payment> payments = paymentService.forMember(member);

        BigDecimal totalPaid = payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal balanceDue = subscriptions.stream()
                .filter(s -> !s.isCancelled())
                .map(Subscription::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("member", member);
        model.addAttribute("subscriptions", subscriptions);
        model.addAttribute("payments", payments);
        model.addAttribute("attendance", attendanceService.recentForMember(member));
        model.addAttribute("visits30", attendanceService.visitsInLast30Days(member));
        model.addAttribute("hasActivePlan", subscriptionService.hasActiveSubscription(member));
        model.addAttribute("totalPaid", totalPaid);
        model.addAttribute("balanceDue", balanceDue);
        return "members/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Member member = memberService.get(id);
        return showForm(model, memberService.toForm(member), member);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") MemberForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return showForm(model, form, memberService.get(id));
        }
        memberService.update(id, form);
        redirect.addFlashAttribute("success", "Member details updated");
        return "redirect:/members/" + id;
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        Member member = memberService.get(id);
        String name = member.getFullName();
        memberService.delete(id);
        redirect.addFlashAttribute("success", name + " and their history were deleted");
        return "redirect:/members";
    }

    private String showForm(Model model, MemberForm form, Member existing) {
        model.addAttribute("form", form);
        model.addAttribute("member", existing);
        model.addAttribute("trainers", catalogService.activeTrainers());
        model.addAttribute("genders", Gender.values());
        model.addAttribute("statuses", MemberStatus.values());
        return "members/form";
    }
}
