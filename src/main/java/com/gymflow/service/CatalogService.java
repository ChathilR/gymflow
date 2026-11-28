package com.gymflow.service;

import com.gymflow.model.MembershipPlan;
import com.gymflow.model.Trainer;
import com.gymflow.repository.MemberRepository;
import com.gymflow.repository.MembershipPlanRepository;
import com.gymflow.repository.SubscriptionRepository;
import com.gymflow.repository.TrainerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Membership plans and trainers: the gym's "catalogue". */
@Service
@Transactional
public class CatalogService {

    private final MembershipPlanRepository planRepository;
    private final TrainerRepository trainerRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final MemberRepository memberRepository;

    public CatalogService(MembershipPlanRepository planRepository,
                          TrainerRepository trainerRepository,
                          SubscriptionRepository subscriptionRepository,
                          MemberRepository memberRepository) {
        this.planRepository = planRepository;
        this.trainerRepository = trainerRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.memberRepository = memberRepository;
    }

    // ---- Plans ----

    @Transactional(readOnly = true)
    public List<MembershipPlan> allPlans() {
        return planRepository.findAllByOrderByPriceAsc();
    }

    @Transactional(readOnly = true)
    public List<MembershipPlan> activePlans() {
        return planRepository.findByActiveTrueOrderByPriceAsc();
    }

    @Transactional(readOnly = true)
    public MembershipPlan getPlan(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Plan #" + id + " was not found"));
    }

    public MembershipPlan savePlan(MembershipPlan plan) {
        plan.setName(plan.getName().trim());
        plan.setPrice(plan.getPrice().setScale(2, RoundingMode.HALF_UP));
        return planRepository.save(plan);
    }

    public void togglePlan(Long id) {
        MembershipPlan plan = getPlan(id);
        plan.setActive(!plan.isActive());
    }

    public void deletePlan(Long id) {
        MembershipPlan plan = getPlan(id);
        if (subscriptionRepository.existsByPlan(plan)) {
            throw new BusinessException("\"" + plan.getName()
                    + "\" is used by existing subscriptions. Deactivate it instead of deleting.");
        }
        planRepository.delete(plan);
    }

    // ---- Trainers ----

    @Transactional(readOnly = true)
    public List<Trainer> allTrainers() {
        return trainerRepository.findAllByOrderByFullNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Trainer> activeTrainers() {
        return trainerRepository.findByActiveTrueOrderByFullNameAsc();
    }

    /** Number of members assigned to each trainer, keyed by trainer id. */
    @Transactional(readOnly = true)
    public Map<Long, Long> memberCountsByTrainer(List<Trainer> trainers) {
        Map<Long, Long> counts = new LinkedHashMap<>();
        for (Trainer trainer : trainers) {
            counts.put(trainer.getId(), memberRepository.countByTrainer(trainer));
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public Trainer getTrainer(Long id) {
        return trainerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Trainer #" + id + " was not found"));
    }

    public Trainer saveTrainer(Trainer trainer) {
        trainer.setFullName(trainer.getFullName().trim());
        if (trainer.getEmail() != null && trainer.getEmail().isBlank()) {
            trainer.setEmail(null);
        }
        return trainerRepository.save(trainer);
    }

    /** Deletes a trainer; their members simply become unassigned. */
    public void deleteTrainer(Long id) {
        Trainer trainer = getTrainer(id);
        memberRepository.clearTrainer(trainer);
        trainerRepository.delete(trainer);
    }
}
