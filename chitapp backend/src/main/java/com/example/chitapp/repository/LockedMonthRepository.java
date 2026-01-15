package com.example.chitapp.repository;

import com.example.chitapp.entity.LockedMonth;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LockedMonthRepository extends JpaRepository<LockedMonth, Long> {

    List<LockedMonth> findByPlanIdAndIsLockedTrue(Long planId);

    Optional<LockedMonth> findByPlanIdAndMonthNo(Long planId, Integer monthNo);

    void deleteByPlanId(Long planId);


}
