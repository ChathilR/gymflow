package com.gymflow.repository;

import com.gymflow.model.Attendance;
import com.gymflow.model.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    @Query("""
            select a from Attendance a join fetch a.member
            where a.checkIn between :from and :to
            order by a.checkIn desc
            """)
    List<Attendance> findInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    long countByCheckInBetween(LocalDateTime from, LocalDateTime to);

    long countByCheckOutIsNullAndCheckInAfter(LocalDateTime since);

    Optional<Attendance> findFirstByMemberAndCheckOutIsNullOrderByCheckInDesc(Member member);

    List<Attendance> findTop15ByMemberOrderByCheckInDesc(Member member);

    long countByMemberAndCheckInAfter(Member member, LocalDateTime since);

    void deleteByMember(Member member);
}
