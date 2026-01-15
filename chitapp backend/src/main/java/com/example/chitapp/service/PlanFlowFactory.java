package com.example.chitapp.service;

import com.example.chitapp.entity.ChitPlan;
import com.example.chitapp.service.impl.FixedPlanFlowService;
import com.example.chitapp.service.impl.AuctionPlanFlowService;
import org.springframework.stereotype.Component;

@Component
public class PlanFlowFactory {

    private final FixedPlanFlowService fixedService;
    private final AuctionPlanFlowService auctionService;

    public PlanFlowFactory(FixedPlanFlowService fixedService,
                           AuctionPlanFlowService auctionService) {
        this.fixedService = fixedService;
        this.auctionService = auctionService;
    }

    public PlanFlowService getFlow(ChitPlan plan) {
        if ("AUCTION".equalsIgnoreCase(plan.getPlanType())) {
            return auctionService;
        }
        return fixedService;
    }
}
