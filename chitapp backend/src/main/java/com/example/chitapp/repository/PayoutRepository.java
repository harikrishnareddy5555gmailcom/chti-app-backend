package com.example.chitapp.repository;

import com.example.chitapp.entity.Payout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PayoutRepository extends JpaRepository<Payout, Long> {

    List<Payout> findByMemberId(Long memberId);

    List<Payout> findByChitPlanId(Long planId);

    Optional<Payout> findByChitPlanIdAndMemberId(Long planId, Long memberId);
    //void deleteByChitPlanId(Long planId);
//    void deleteByUser_Id(Long userId);
    void deleteByMember_Id(Long memberId);
    long countByMember_Id(Long userId);


    // When ADMIN deletes a PLAN
    void deleteByChitPlan_Id(Long planId);
    long countByMember_IdAndPayoutDateAfter(Long userId, LocalDate date);
    long countByChitPlan_Id(Long planId);


    // ✅ NEW: Total distributed payout amount for a plan
    @Query("SELECT COALESCE(SUM(p.amount),0) FROM Payout p WHERE p.chitPlan.id = :planId")
    Double sumDistributedByPlan(@Param("planId") Long planId);







}
