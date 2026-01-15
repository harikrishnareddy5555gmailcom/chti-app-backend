package com.example.chitapp.repository;

import com.example.chitapp.entity.ChitMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChitMembershipRepository extends JpaRepository<ChitMembership, Long> {

    @Query("""
        SELECT m FROM ChitMembership m 
        LEFT JOIN FETCH m.user u 
        WHERE m.chitPlan.id = :planId 
        AND (m.status IS NULL OR m.status != 'REMOVED')
    """)
    List<ChitMembership> findActiveMembers(@Param("planId") Long planId);

    @Query("""
        SELECT m FROM ChitMembership m 
        LEFT JOIN FETCH m.user u 
        LEFT JOIN FETCH m.chitPlan p 
        WHERE p.id = :planId 
        AND (m.status IS NULL OR m.status != 'REMOVED')
    """)
    List<ChitMembership> findMembersByPlanId(@Param("planId") Long planId);

    // List all memberships for a plan
    List<ChitMembership> findByChitPlanId(Long planId);

    // List memberships for a plan with given status (e.g., ACTIVE)
    List<ChitMembership> findByChitPlanIdAndStatus(Long planId, String status);

    // List all memberships for a user with given status
    List<ChitMembership> findAllByUserIdAndStatus(Long userId, String status);

    // List all memberships for a user
    List<ChitMembership> findByUserId(Long userId);

    // Check if user already joined a plan
    boolean existsByChitPlanIdAndUserId(Long chitPlanId, Long userId);

    // ✅ NEW: Find specific membership for a user in a plan (used when user wins bid)
    Optional<ChitMembership> findByChitPlanIdAndUserId(Long planId, Long userId);
    void deleteByChitPlanId(Long planId);
    void deleteByUserId(Long userId);
    long countByUser_IdAndStatus(Long userId, String status);
    long countByUser_IdAndChitPlan_Status(Long userId, String status);
    List<ChitMembership> findByUserIdAndStatus(Long userId, String status);
    boolean existsByUserIdAndStatus(Long userId, String status);
    long countByChitPlanIdAndStatus(Long chitPlanId, String status);






}
