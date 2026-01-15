package com.example.chitapp.repository;

import com.example.chitapp.entity.Bid;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {

    // Member bid checks
    List<Bid> findByChitPlanIdAndMonthNo(Long planId, Integer monthNo);
    List<Bid> findByMembershipId(Long membershipId);

    // Winners by plan (ordered by month)
    List<Bid> findByChitPlanIdAndIsWinnerTrueOrderByMonthNoAsc(Long chitPlanId);

    // ✅ FIXED: Required by BidController.getPlanBiddingOverview()
    // Sorts bids by monthNo ASC, then bidDate ASC within each month
    List<Bid> findByChitPlanIdOrderByMonthNoAscBidDateAsc(Long planId);

    // Admin screens
    List<Bid> findByStatus(String status);           // PENDING bids for approval
    List<Bid> findByIsWinnerTrue();                  // All winners (global history)

    // Member's winning bids with full details
    @Query("""
        SELECT b FROM Bid b
        JOIN FETCH b.chitPlan p
        WHERE b.membership.user.id = :userId
          AND b.isWinner = true
          AND b.status = 'APPROVED'
        ORDER BY b.monthNo ASC
    """)
    List<Bid> findWinningBidsByUserId(@Param("userId") Long userId);

    List<Bid> findByChitPlanId(Long planId);
    void deleteByChitPlanId(Long planId);
    void deleteByMembership_User_Id(Long userId);



}
