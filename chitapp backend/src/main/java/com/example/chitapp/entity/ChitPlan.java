package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "chit_plans")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChitPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String planType; // "FIXED" or "AUCTION"
    private Integer totalMonths;
    private Double baseInstallment;
    private Double postLiftInstallment;

    private LocalDate startDate;
    private Integer dueDay;
    private Integer bidDay;

    @Column(length = 20)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String fixedBidChart;

    @ElementCollection
    @CollectionTable(
            name = "plan_allowed_months",
            joinColumns = @JoinColumn(name = "plan_id")
    )
    @Column(name = "month_number")
    private List<Integer> allowedBidMonths;

    /**
     * Helper to get total chit value (e.g., 5000 * 20 = 1,00,000)
     */
    public Double getChitAmount() {
        if (this.totalMonths != null && this.baseInstallment != null) {
            return (double) (this.totalMonths * this.baseInstallment);
        }
        return 0.0;
    }

    @PrePersist
    @PreUpdate
    public void ensureAllowedMonthsExist() {
        if (this.totalMonths != null &&
                (this.allowedBidMonths == null || this.allowedBidMonths.isEmpty())) {

            this.allowedBidMonths = new ArrayList<>();
            for (int i = 1; i <= this.totalMonths; i++) {
                this.allowedBidMonths.add(i);
            }
        }
    }

    public boolean isMonthAllowedForBid(Integer month) {
        return allowedBidMonths != null && allowedBidMonths.contains(month);
    }

    /* ================= DELETE FLAGS ================= */

    @Column(nullable = false)
    @Builder.Default
    private Boolean deleted = false;

    private LocalDateTime deletedAt;

    /* ================= ZIP AUDIT FLAG (NEW – ONLY ADDITION) ================= */

    /**
     * ✅ Set ONLY when admin downloads ZIP export
     * 🔐 Used to enforce hard-delete safety rule
     */
    private LocalDateTime zipDownloadedAt;
}
