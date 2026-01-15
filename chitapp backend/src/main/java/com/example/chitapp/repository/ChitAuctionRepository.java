package com.example.chitapp.repository;

import com.example.chitapp.entity.ChitAuction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ChitAuctionRepository extends JpaRepository<ChitAuction, Long> {

    // Find all requests for a specific plan, newest first
    List<ChitAuction> findByChitPlanIdOrderByRequestedAtDesc(Long planId);
    // Add this line to ChitAuctionRepository.java
    List<ChitAuction> findByStatus(String status);

    // Find active requests for a specific plan and month
    List<ChitAuction> findByChitPlanIdAndMonthNoAndStatus(Long planId, Integer monthNo, String status);

    // Find all auctions (all statuses) for a specific plan and month
    List<ChitAuction> findByChitPlanIdAndMonthNo(Long planId, Integer monthNo);

    // ✅ CRITICAL: Find winners for a specific plan and month (supports multiple winners)
    @Query("SELECT a FROM ChitAuction a WHERE a.chitPlan.id = :planId AND a.monthNo = :monthNo AND a.status = 'WON'")
    List<ChitAuction> findWinnersByChitPlanIdAndMonthNo(@Param("planId") Long planId, @Param("monthNo") Integer monthNo);

    // ✅ Additional useful methods for chit fund auction management

    // Find all winners across all months for a plan
    @Query("SELECT a FROM ChitAuction a WHERE a.chitPlan.id = :planId AND a.status = 'WON'")
    List<ChitAuction> findAllWinnersByChitPlanId(@Param("planId") Long planId);

    // Count total bids for a plan and month
    @Query("SELECT COUNT(a) FROM ChitAuction a WHERE a.chitPlan.id = :planId AND a.monthNo = :monthNo")
    Long countByChitPlanIdAndMonthNo(@Param("planId") Long planId, @Param("monthNo") Integer monthNo);

    // Count winners for a plan and month (admin can check how many winners distributed)
    @Query("SELECT COUNT(a) FROM ChitAuction a WHERE a.chitPlan.id = :planId AND a.monthNo = :monthNo AND a.status = 'WON'")
    Long countWinnersByChitPlanIdAndMonthNo(@Param("planId") Long planId, @Param("monthNo") Integer monthNo);
    void deleteByChitPlanId(Long planId);
    void deleteByUser_Id(Long userId);
    long countByChitPlanId(Long chitPlanId);



}
