package com.gymflow.web;

import com.gymflow.model.Enums.PaymentMethod;
import com.gymflow.model.Member;
import com.gymflow.model.Payment;
import com.gymflow.model.Subscription;
import com.gymflow.service.*;
import com.gymflow.web.form.PaymentForm;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payment records. Staff log money received at the desk; nothing is charged online.
 */
@Controller
@RequestMapping("/payments")
public class PaymentController {

    private static final int PAGE_SIZE = 15;

    private final PaymentService paymentService;
    private final MemberService memberService;
    private final SubscriptionService subscriptionService;

    public PaymentController(PaymentService paymentService,
                             MemberService memberService,
                             SubscriptionService subscriptionService) {
        this.paymentService = paymentService;
        this.memberService = memberService;
        this.subscriptionService = subscriptionService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(required = false) PaymentMethod method,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        LocalDate today = LocalDate.now();
        if (from == null) {
            from = today.withDayOfMonth(1);
        }
        if (to == null) {
            to = today;
        }
        if (to.isBefore(from)) {
            LocalDate tmp = from;
            from = to;
            to = tmp;
        }
        Page<Payment> payments = paymentService.search(from, to, method, page, PAGE_SIZE);
        model.addAttribute("payments", payments);
        model.addAttribute("total", paymentService.total(from, to, method));
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("method", method);
        model.addAttribute("methods", PaymentMethod.values());
        return "payments/list";
    }

    /**
     * Step 1 (no memberId): search for the member who is paying.
     * Step 2 (memberId given): enter the amount received.
     */
    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) Long memberId,
                          @RequestParam(required = false) Long subscriptionId,
                          @RequestParam(defaultValue = "") String q,
                          Model model) {
        if (memberId == null) {
            model.addAttribute("q", q);
            model.addAttribute("results", q.isBlank() ? List.of()
                    : memberService.search(q, null, 0, 10).getContent());
            return "payments/select-member";
        }
        Member member = memberService.get(memberId);
        PaymentForm form = new PaymentForm();
        form.setMemberId(memberId);

        List<Subscription> open = openSubscriptions(member);
        Subscription target = null;
        if (subscriptionId != null) {
            target = open.stream().filter(s -> s.getId().equals(subscriptionId)).findFirst().orElse(null);
        } else if (!open.isEmpty()) {
            target = open.get(0);
        }
        if (target != null) {
            form.setSubscriptionId(target.getId());
            form.setAmount(target.getBalance());
        }
        return showForm(model, form, member);
    }

    @PostMapping
    public String record(@Valid @ModelAttribute("form") PaymentForm form, BindingResult result,
                         Principal principal, Model model, RedirectAttributes redirect) {
        Member member = memberService.get(form.getMemberId());
        if (result.hasErrors()) {
            return showForm(model, form, member);
        }
        try {
            Payment payment = paymentService.record(form, principal.getName());
            redirect.addFlashAttribute("success", "Payment of " + payment.getAmount() + " recorded for "
                    + member.getFullName());
            redirect.addFlashAttribute("receiptId", payment.getId());
            return "redirect:/members/" + member.getId();
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return showForm(model, form, member);
        }
    }

    @GetMapping("/{id}/receipt")
    public String receipt(@PathVariable Long id, Model model) {
        model.addAttribute("payment", paymentService.get(id));
        return "payments/receipt";
    }

    @PostMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        paymentService.delete(id);
        redirect.addFlashAttribute("success", "Payment record deleted");
        return "redirect:/payments";
    }

    private String showForm(Model model, PaymentForm form, Member member) {
        model.addAttribute("form", form);
        model.addAttribute("member", member);
        model.addAttribute("subscriptions", openSubscriptions(member));
        model.addAttribute("methods", PaymentMethod.values());
        return "payments/form";
    }

    /** Subscriptions that still have money owing, oldest first. */
    private List<Subscription> openSubscriptions(Member member) {
        return subscriptionService.forMember(member).stream()
                .filter(s -> !s.isCancelled() && s.getBalance().signum() > 0)
                .sorted((a, b) -> a.getStartDate().compareTo(b.getStartDate()))
                .toList();
    }
}
