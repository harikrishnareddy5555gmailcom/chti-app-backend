package com.example.chitapp.service;

import com.example.chitapp.entity.User;
import com.example.chitapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberDeletionService {

    private final UserRepository userRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final BidRepository bidRepository;
    private final ChitAuctionRepository auctionRepository;
    private final PaymentRepository paymentRepository;
    private final PayoutRepository payoutRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void hardDeleteMember(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String email = user.getEmail();

        // 1️⃣ Installments
        installmentRepository.deleteByMembership_User_Id(userId);

        // 2️⃣ Bids
        bidRepository.deleteByMembership_User_Id(userId);

        // 3️⃣ Auctions (won or participated)
        auctionRepository.deleteByUser_Id(userId);

        // 4️⃣ Payouts
//        payoutRepository.deleteByMember_Id(userId);
        payoutRepository.deleteByMember_Id(userId);



        // 5️⃣ Memberships
        membershipRepository.deleteByUserId(userId);

        // 6️⃣ Payments (no relation → email based)
        paymentRepository.deleteByUserEmail(email);

        // 7️⃣ Audit logs (optional but clean)
        auditLogRepository.deleteByAction("DELETE_USER");


        // 8️⃣ Finally delete USER
        userRepository.delete(user);
    }
}
