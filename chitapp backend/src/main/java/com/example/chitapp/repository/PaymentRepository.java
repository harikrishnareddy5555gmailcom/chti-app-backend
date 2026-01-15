package com.example.chitapp.repository; // Ensure this is exactly correct

import com.example.chitapp.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    // This method is needed for your ReportService
    List<Payment> findByUserEmail(String email);
    void deleteByPlanName(String planName);
    void deleteByUserEmail(String userEmail);
  //  void deleteByMembership_ChitPlan_Id(Long planId);
    //void deleteByInstallment_Membership_ChitPlan_Id(Long planId);


}