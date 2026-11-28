package com.gymflow.service;

import com.gymflow.model.Enums.MemberStatus;
import com.gymflow.model.Member;
import com.gymflow.model.Trainer;
import com.gymflow.repository.*;
import com.gymflow.web.form.MemberForm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@Transactional
public class MemberService {

    private final MemberRepository memberRepository;
    private final TrainerRepository trainerRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final AttendanceRepository attendanceRepository;

    public MemberService(MemberRepository memberRepository,
                         TrainerRepository trainerRepository,
                         SubscriptionRepository subscriptionRepository,
                         PaymentRepository paymentRepository,
                         AttendanceRepository attendanceRepository) {
        this.memberRepository = memberRepository;
        this.trainerRepository = trainerRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
        this.attendanceRepository = attendanceRepository;
    }

    @Transactional(readOnly = true)
    public Page<Member> search(String query, MemberStatus status, int page, int size) {
        String q = query == null ? "" : query.trim();
        PageRequest pageable = PageRequest.of(Math.max(page, 0), size, Sort.by(Sort.Direction.DESC, "id"));
        return memberRepository.search(q, status, pageable);
    }

    @Transactional(readOnly = true)
    public Member get(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Member #" + id + " was not found"));
    }

    public Member create(MemberForm form) {
        Member member = new Member();
        apply(form, member);
        member = memberRepository.save(member);
        member.setMemberCode(formatCode(member.getId()));
        return member;
    }

    public Member update(Long id, MemberForm form) {
        Member member = get(id);
        apply(form, member);
        return member;
    }

    /** Permanently removes a member together with their history. */
    public void delete(Long id) {
        Member member = get(id);
        paymentRepository.deleteByMember(member);
        attendanceRepository.deleteByMember(member);
        subscriptionRepository.deleteByMember(member);
        memberRepository.delete(member);
    }

    public MemberForm toForm(Member member) {
        MemberForm form = new MemberForm();
        form.setFirstName(member.getFirstName());
        form.setLastName(member.getLastName());
        form.setEmail(member.getEmail());
        form.setPhone(member.getPhone());
        form.setGender(member.getGender());
        form.setDateOfBirth(member.getDateOfBirth());
        form.setAddress(member.getAddress());
        form.setEmergencyContact(member.getEmergencyContact());
        form.setJoinDate(member.getJoinDate());
        form.setStatus(member.getStatus());
        form.setTrainerId(member.getTrainer() == null ? null : member.getTrainer().getId());
        form.setNotes(member.getNotes());
        return form;
    }

    static String formatCode(Long id) {
        return String.format("GF-%05d", id);
    }

    private void apply(MemberForm form, Member member) {
        member.setFirstName(form.getFirstName().trim());
        member.setLastName(form.getLastName().trim());
        member.setEmail(blankToNull(form.getEmail()));
        member.setPhone(form.getPhone().trim());
        member.setGender(form.getGender());
        member.setDateOfBirth(form.getDateOfBirth());
        member.setAddress(blankToNull(form.getAddress()));
        member.setEmergencyContact(blankToNull(form.getEmergencyContact()));
        member.setJoinDate(form.getJoinDate() == null ? LocalDate.now() : form.getJoinDate());
        member.setStatus(form.getStatus() == null ? MemberStatus.ACTIVE : form.getStatus());
        member.setNotes(blankToNull(form.getNotes()));

        Trainer trainer = null;
        if (form.getTrainerId() != null) {
            trainer = trainerRepository.findById(form.getTrainerId())
                    .orElseThrow(() -> new NotFoundException("Selected trainer was not found"));
        }
        member.setTrainer(trainer);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
