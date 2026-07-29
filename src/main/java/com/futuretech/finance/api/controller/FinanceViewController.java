package com.futuretech.finance.api.controller;

import com.futuretech.finance.application.FinanceService;
import com.futuretech.finance.domain.FeeInvoice;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/finance")
public class FinanceViewController {

    private final FinanceService financeService;

    public FinanceViewController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @GetMapping("/dashboard")
    public String financeDashboard(Model model) {
        List<FeeInvoice> allInvoices = financeService.getAllInvoices();

        BigDecimal totalRevenue = allInvoices.stream()
                .filter(i -> "PAID".equals(i.getPaymentStatus()))
                .map(FeeInvoice::getPaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long pendingCount = allInvoices.stream()
                .filter(i -> "PENDING".equals(i.getPaymentStatus()))
                .count();
        BigDecimal pendingAmount = allInvoices.stream()
                .filter(i -> "PENDING".equals(i.getPaymentStatus()))
                .map(i -> i.getTotalAmount().subtract(i.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long overdueCount = allInvoices.stream()
                .filter(i -> "PENDING".equals(i.getPaymentStatus()) && i.getDueDate() != null && i.getDueDate().isBefore(LocalDate.now()))
                .count();
        long totalInvoices = allInvoices.size();
        long paidCount = allInvoices.stream()
                .filter(i -> "PAID".equals(i.getPaymentStatus()))
                .count();

        List<FeeInvoice> recentInvoices = allInvoices.stream()
                .sorted(Comparator.comparing(FeeInvoice::getCreatedAt).reversed())
                .limit(20)
                .collect(Collectors.toList());

        Map<String, Object> metrics = Map.of(
            "totalRevenue", totalRevenue,
            "pendingCount", pendingCount,
            "pendingAmount", pendingAmount,
            "overdueCount", overdueCount,
            "totalInvoices", totalInvoices,
            "paidCount", paidCount
        );

        model.addAttribute("metrics", metrics);
        model.addAttribute("recentInvoices", recentInvoices);
        return "finance/dashboard";
    }
}
