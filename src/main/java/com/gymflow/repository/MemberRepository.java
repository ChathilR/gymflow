package com.gymflow.repository;

import com.gymflow.model.Enums.MemberStatus;
import com.gymflow.model.Member;
import com.gymflow.model.Trainer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    /**
     * Free-text search over name, code, phone and email. Pass an empty string to match all,
     * and a null status to ignore the status filter.
     */
    @Query("""
            select m from Member m
            where (lower(m.firstName) like lower(concat('%', :q, '%'))
                or lower(m.lastName) like lower(concat('%', :q, '%'))
                or lower(m.memberCode) like lower(concat('%', :q, '%'))
                or lower(m.phone) like lower(concat('%', :q, '%'))
                or lower(m.email) like lower(concat('%', :q, '%')))
              and (:status is null or m.status = :status)
            """)
    Page<Member> search(@Param("q") String q, @Param("status") MemberStatus status, Pageable pageable);

    long countByStatus(MemberStatus status);

    long countByTrainer(Trainer trainer);

    Optional<Member> findByMemberCodeIgnoreCase(String memberCode);

    Optional<Member> findFirstByPhone(String phone);

    @Modifying
    @Query("update Member m set m.trainer = null where m.trainer = :trainer")
    void clearTrainer(@Param("trainer") Trainer trainer);
}
