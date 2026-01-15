package com.example.chitapp.repository;

import com.example.chitapp.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // Existing method to find user by email
    Optional<User> findByEmail(String email);

    // Added to check if email exists during member creation
    boolean existsByEmail(String email);

    /**
     * ✅ BUG FIX: Find all users with role 'MEMBER' who are NOT yet assigned to a specific plan.
     * We use a LOWER() check to prevent case-sensitivity issues (Member vs MEMBER).
     */
    @Query("""
        SELECT u FROM User u 
        WHERE LOWER(u.role) = 'member' 
        AND u.id NOT IN (
            SELECT m.user.id FROM ChitMembership m 
            WHERE m.chitPlan.id = :planId AND m.status = 'ACTIVE'
        )
    """)
    List<User> findAvailableMembersForPlan(@Param("planId") Long planId);
    Optional<User> findByResetToken(String resetToken);
    List<User> findByEnabledTrue();

//    List<User> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContaining(
//            String name, String email, String phone
//    );
    List<User> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContainingIgnoreCase(
            String name, String email, String phone
    );

    // ✅ ADD THESE 3 LINES (safe derived queries - ZERO risk)
    List<User> findByDeletedFalse();
    List<User> findByDeletedFalseAndFullNameContainingIgnoreCase(String keyword);
    List<User> findByDeletedFalseAndEmailContainingIgnoreCase(String keyword);
    // ✅ ADD THESE 2 SAFE METHODS
    List<User> findByDeletedTrue();
    List<User> findAll();  // If not already present
    List<User> findByRoleAndDeletedFalse(User.Role role);
    long countByRoleAndDeletedFalse(User.Role role);

    long countByRoleAndDeletedFalseAndEnabledTrueAndActiveTrue(User.Role role);







}
