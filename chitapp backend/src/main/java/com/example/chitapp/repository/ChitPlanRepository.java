package com.example.chitapp.repository;

import com.example.chitapp.entity.ChitPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ChitPlanRepository extends JpaRepository<ChitPlan, Long> {

    // ✅ Used for Dashboard: Counts plans based on status (e.g., "RUNNING", "DRAFT")
    long countByStatus(String status);

    // ✅ Used to list plans by status in the UI
    List<ChitPlan> findByStatus(String status);

    // ✅ Used for searching plans by name
    List<ChitPlan> findByNameContainingIgnoreCase(String name);
    List<ChitPlan> findByDeletedFalse();

    List<ChitPlan> findByDeletedTrue();


    // ✅ Custom Query to find all Fixed Plans vs Auction Plans
    List<ChitPlan> findByPlanType(String planType);

    /**
     * Dashboard specific: Returns the count of all plans
     * that are not in 'CLOSED' or 'COMPLETED' status.
     */
    @Query("SELECT COUNT(p) FROM ChitPlan p WHERE p.status NOT IN ('CLOSED', 'COMPLETED')")
    long countAllActivePlans();
}