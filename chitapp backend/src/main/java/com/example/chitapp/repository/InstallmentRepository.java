package com.example.chitapp.repository;

import com.example.chitapp.entity.Installment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InstallmentRepository extends JpaRepository<Installment, Long> {

    // 1. Basic lookup methods
    List<Installment> findByMembershipIdOrderByMonthNoAsc(Long membershipId);

    List<Installment> findByPaymentStatus(String paymentStatus);

    @Query("SELECT i FROM Installment i " +
            "LEFT JOIN FETCH i.membership m " +
            "LEFT JOIN FETCH m.chitPlan p " +
            "WHERE m.user.id = :userId")
    List<Installment> findByMembershipUserId(@Param("userId") Long userId);

    /**
     * Find specific installment for a given membership and month.
     * Used for dividend updates and single-month operations.
     */
    Optional<Installment> findByMembershipIdAndMonthNo(Long membershipId, Integer monthNo);

    /**
     * ✅ NEW: All future installments for a member
     * Used when someone lifts the chit and their installment
     * must change from baseInstallment to postLiftInstallment.
     */
    List<Installment> findByMembershipIdAndMonthNoGreaterThan(Long membershipId, Integer monthNo);

    /**
     * Fetches a single installment with User and Plan details for PDF generation.
     */
    @Query("""
        SELECT i FROM Installment i
        JOIN FETCH i.membership m
        JOIN FETCH m.user u
        JOIN FETCH m.chitPlan p
        WHERE i.id = :id
    """)
    Optional<Installment> findByIdWithDetails(@Param("id") Long id);

    /**
     * Fetches installments for a specific membership with plan details eagerly for the Dashboard.
     */
    @Query("""
        SELECT i
        FROM Installment i
        JOIN FETCH i.membership m
        JOIN FETCH m.chitPlan p
        WHERE m.id = :membershipId
        ORDER BY i.monthNo ASC
    """)
    List<Installment> findByMembershipIdWithPlan(@Param("membershipId") Long membershipId);

    /**
     * Fetches all installments with a given status (e.g., REQUESTED) with full context.
     */
    @Query("""
        SELECT i
        FROM Installment i
        JOIN FETCH i.membership m
        JOIN FETCH m.user u
        JOIN FETCH m.chitPlan p
        WHERE i.paymentStatus = :status
    """)
    List<Installment> findByPaymentStatusWithDetails(@Param("status") String status);

    /**
     * ✅ NEW: Admin pending installments but only for ACTIVE memberships.
     * Includes PARTIAL so admins can complete remaining payments.
     */
    @Query("""
        SELECT i
        FROM Installment i
        JOIN i.membership m
        WHERE m.status = 'ACTIVE'
        AND i.paymentStatus IN ('PENDING','REQUESTED','PARTIAL')
    """)
    List<Installment> findAdminPendingActiveInstallments();

    /**
     * REQUIRED FOR AUCTION FINALIZATION (fallback / legacy usage).
     * All installments for a given user + plan with specific status.
     */
    List<Installment> findByMembershipUserIdAndMembershipChitPlanIdAndPaymentStatus(
            Long userId,
            Long planId,
            String paymentStatus
    );

    // Date-range queries
    List<Installment> findByDueDateBetweenAndPaymentStatus(LocalDate start, LocalDate end, String paymentStatus);

    List<Installment> findByDueDateBetween(LocalDate start, LocalDate end);

    List<Installment> findByPaidAtBetween(LocalDate from, LocalDate to);

    @Query("SELECT i FROM Installment i WHERE i.membership.chitPlan.id = :planId AND i.monthNo = :monthNo")
    List<Installment> findByPlanIdAndMonthNo(@Param("planId") Long planId, @Param("monthNo") int monthNo);

    /**
     * All PENDING installments with user and plan details (for admin dashboard).
     */
    @Query("""
        SELECT i
        FROM Installment i
        JOIN FETCH i.membership m
        JOIN FETCH m.user u
        JOIN FETCH m.chitPlan p
        WHERE i.paymentStatus = 'PENDING'
    """)
    List<Installment> findAllPendingWithDetails();

    // ✅ FIXED: Keep only ONE method + correct field amountPaid
    @Query("SELECT COALESCE(SUM(i.amountPaid),0) FROM Installment i WHERE i.paymentStatus = 'PAID'")
    Double sumAllPaidInstallments();

    @Query("SELECT COALESCE(SUM(i.amountDue),0) FROM Installment i WHERE i.membership.user.id = :userId AND i.isWinner = true")
    Double sumWinningAmountByUserId(@Param("userId") Long userId);

    // For Member History (All installments: Paid, Pending, etc.)
    @Query("""
        SELECT i FROM Installment i
        JOIN FETCH i.membership m
        JOIN FETCH m.chitPlan p
        WHERE m.user.id = :userId
        ORDER BY i.monthNo ASC
    """)
    List<Installment> findAllByUserId(@Param("userId") Long userId);

    // For Pending Payments Screen (Only PENDING or REQUESTED)
    @Query("""
        SELECT i FROM Installment i
        JOIN FETCH i.membership m
        JOIN FETCH m.chitPlan p
        WHERE m.user.id = :userId
        AND i.paymentStatus != 'PAID'
    """)
    List<Installment> findPendingByUserId(@Param("userId") Long userId);

    List<Installment> findByDueDateBeforeAndPaymentStatus(LocalDate dueDate, String paymentStatus);

    List<Installment> findByMembership_ChitPlanIdAndPaymentStatus(Long planId, String status);

    // Add this to your InstallmentRepository interface
    List<Installment> findByMembership_UserIdAndPaymentStatus(Long userId, String paymentStatus);

    List<Installment> findByMembership_ChitPlan_Id(Long planId);

    void deleteByMembership_ChitPlan_Id(Long planId);

    void deleteByMembership_User_Id(Long userId);

    long countByMembership_User_IdAndPaymentStatus(Long userId, String paymentStatus);

    long countByMembership_User_IdAndPaymentStatusNot(Long userId, String status);

    @Query("""
        SELECT COUNT(i)
        FROM Installment i
        JOIN i.membership m
        WHERE m.user.id = :userId
          AND m.status = 'ACTIVE'
          AND i.paymentStatus != 'PAID'
    """)
    long countPendingForActiveMemberships(@Param("userId") Long userId);

    @Query("""
        SELECT i FROM Installment i
        JOIN FETCH i.membership m
        JOIN FETCH m.chitPlan p
        WHERE m.user.id = :userId
        AND m.status = 'ACTIVE'
        AND i.paymentStatus != 'CANCELLED'
        ORDER BY i.monthNo ASC
    """)
    List<Installment> findActiveInstallmentsForMember(@Param("userId") Long userId);

    long countByMembership_ChitPlan_IdAndPaymentStatusNot(Long planId, String paymentStatus);

    // ✅ Dashboard extra stats
    @Query("SELECT COALESCE(SUM(i.amountDue),0) FROM Installment i WHERE i.paymentStatus='PENDING'")
    Double sumAllPendingInstallments();

    long countByPaymentStatus(String status);

    // overdue = dueDate < today AND still PENDING
    @Query("SELECT COUNT(i) FROM Installment i WHERE i.paymentStatus='PENDING' AND i.dueDate < CURRENT_DATE")
    long countOverdueInstallments();

    // ✅ NEW: Total collected (PAID + PARTIAL) for a given plan
    // ✅ NEW: Total collected (PAID + PARTIAL) for a given plan
    @Query("""
        SELECT COALESCE(SUM(i.amountPaid),0)
        FROM Installment i
        JOIN i.membership m
        WHERE m.chitPlan.id = :planId
    """)
    Double sumTotalCollectedByPlan(@Param("planId") Long planId);


}
