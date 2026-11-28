package com.gymflow.web;

import com.gymflow.model.Attendance;
import com.gymflow.model.Member;
import com.gymflow.service.AttendanceService;
import com.gymflow.service.BusinessException;
import com.gymflow.service.MemberService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final MemberService memberService;

    public AttendanceController(AttendanceService attendanceService, MemberService memberService) {
        this.attendanceService = attendanceService;
        this.memberService = memberService;
    }

    @GetMapping
    public String index(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                        Model model) {
        LocalDate day = date == null ? LocalDate.now() : date;
        List<Attendance> records = attendanceService.forDay(day);
        model.addAttribute("day", day);
        model.addAttribute("isToday", day.equals(LocalDate.now()));
        model.addAttribute("records", records);
        model.addAttribute("inGym", records.stream().filter(Attendance::isOpen).count());
        return "attendance/index";
    }

    /**
     * Check a member in either from the desk search box (query = code or phone)
     * or from the member's profile page (memberId).
     */
    @PostMapping("/check-in")
    public String checkIn(@RequestParam(required = false) Long memberId,
                          @RequestParam(required = false) String query,
                          @RequestParam(defaultValue = "attendance") String returnTo,
                          RedirectAttributes redirect) {
        Long targetId = memberId;
        try {
            Member member = memberId != null ? memberService.get(memberId) : attendanceService.findMember(query);
            targetId = member.getId();
            attendanceService.checkIn(member);
            redirect.addFlashAttribute("success", member.getFullName() + " checked in");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return redirectFor(returnTo, targetId);
    }

    @PostMapping("/{id}/check-out")
    public String checkOut(@PathVariable Long id,
                           @RequestParam(defaultValue = "attendance") String returnTo,
                           RedirectAttributes redirect) {
        Long memberId = null;
        try {
            Attendance a = attendanceService.checkOut(id);
            memberId = a.getMember().getId();
            redirect.addFlashAttribute("success", a.getMember().getFullName() + " checked out");
        } catch (BusinessException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return redirectFor(returnTo, memberId);
    }

    /** Only fixed destinations, so the parameter cannot be abused as an open redirect. */
    private String redirectFor(String returnTo, Long memberId) {
        if ("member".equals(returnTo) && memberId != null) {
            return "redirect:/members/" + memberId;
        }
        if ("dashboard".equals(returnTo)) {
            return "redirect:/";
        }
        return "redirect:/attendance";
    }
}
