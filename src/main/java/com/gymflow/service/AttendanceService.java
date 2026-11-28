package com.gymflow.service;

import com.gymflow.model.Attendance;
import com.gymflow.model.Enums.MemberStatus;
import com.gymflow.model.Member;
import com.gymflow.repository.AttendanceRepository;
import com.gymflow.repository.MemberRepository;
import com.gymflow.repository.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final MemberRepository memberRepository;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             SubscriptionRepository subscriptionRepository,
                             MemberRepository memberRepository) {
        this.attendanceRepository = attendanceRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.memberRepository = memberRepository;
    }

    /** Finds a member by membership code (e.g. GF-00012) or exact phone number. */
    @Transactional(readOnly = true)
    public Member findMember(String query) {
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            throw new BusinessException("Enter a member code or phone number");
        }
        return memberRepository.findByMemberCodeIgnoreCase(q)
                .or(() -> memberRepository.findFirstByPhone(q))
                .orElseThrow(() -> new NotFoundException("No member found for \"" + q + "\""));
    }

    public Attendance checkIn(Member member) {
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessException(member.getFullName() + " is marked inactive");
        }
        LocalDate today = LocalDate.now();
        if (subscriptionRepository.findActiveForMember(member, today).isEmpty()) {
            throw new BusinessException(member.getFullName() + " has no active membership. Renew the plan first.");
        }
        boolean alreadyIn = attendanceRepository.findFirstByMemberAndCheckOutIsNullOrderByCheckInDesc(member)
                .filter(a -> a.getCheckIn().toLocalDate().equals(today))
                .isPresent();
        if (alreadyIn) {
            throw new BusinessException(member.getFullName() + " is already checked in");
        }
        return attendanceRepository.save(new Attendance(member, LocalDateTime.now()));
    }

    public Attendance checkOut(Long attendanceId) {
        Attendance attendance = attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new NotFoundException("Attendance record was not found"));
        if (attendance.getCheckOut() != null) {
            throw new BusinessException("Already checked out");
        }
        attendance.setCheckOut(LocalDateTime.now());
        return attendance;
    }

    @Transactional(readOnly = true)
    public List<Attendance> forDay(LocalDate day) {
        return attendanceRepository.findInRange(day.atStartOfDay(), day.plusDays(1).atStartOfDay().minusNanos(1));
    }

    @Transactional(readOnly = true)
    public List<Attendance> recentForMember(Member member) {
        return attendanceRepository.findTop15ByMemberOrderByCheckInDesc(member);
    }

    @Transactional(readOnly = true)
    public long visitsInLast30Days(Member member) {
        return attendanceRepository.countByMemberAndCheckInAfter(member, LocalDateTime.now().minusDays(30));
    }
}
