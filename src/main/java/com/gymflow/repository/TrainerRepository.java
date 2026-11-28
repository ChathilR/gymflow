package com.gymflow.repository;

import com.gymflow.model.Trainer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrainerRepository extends JpaRepository<Trainer, Long> {

    List<Trainer> findAllByOrderByFullNameAsc();

    List<Trainer> findByActiveTrueOrderByFullNameAsc();
}
