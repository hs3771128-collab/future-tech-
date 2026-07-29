package com.futuretech.shared.api.controller;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.application.FeatureService;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.canteen.application.CanteenService;
import com.futuretech.canteen.domain.MenuItem;
import com.futuretech.canteen.domain.Order;
import com.futuretech.finance.application.FinanceService;
import com.futuretech.finance.domain.FeeInvoice;
import com.futuretech.finance.domain.PaymentStatus;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Subject;
import com.futuretech.auth.application.AuthService;
import com.futuretech.lms.application.LmsService;
import com.futuretech.lms.application.TranscriptService;
import com.futuretech.generator.application.LeadService;
import com.futuretech.generator.domain.Lead;
import com.futuretech.generator.domain.LeadStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

@Controller
@RequestMapping("/admin")
public class AdminViewController {

    private final StudentService studentService;
    private final FinanceService financeService;
    private final CanteenService canteenService;
    private final AcademicsService academicsService;
    private final AuthService authService;
    private final LmsService lmsService;
    private final TranscriptService transcriptService;
    private final FeatureService featureService;
    private final LeadService leadService;
    private static final Logger log = LoggerFactory.getLogger(AdminViewController.class);
    public AdminViewController(StudentService studentService,
                             FinanceService financeService,
                             CanteenService canteenService,
                             AcademicsService academicsService,
                             AuthService authService,
                             LmsService lmsService,
                             TranscriptService transcriptService,
                             FeatureService featureService,
                             LeadService leadService) {
        this.studentService = studentService;
        this.financeService = financeService;
        this.canteenService = canteenService;
        this.academicsService = academicsService;
        this.authService = authService;
        this.lmsService = lmsService;
        this.transcriptService = transcriptService;
        this.featureService = featureService;
        this.leadService = leadService;
    }

    private Map<String, Object> createEmptyMetrics(String... keys) {
        Map<String, Object> metrics = new HashMap<>();
        for (String key : keys) {
            if (key.contains("Revenue") || key.contains("Payments") || key.contains("Invoices")) {
                metrics.put(key, BigDecimal.ZERO);
            } else {
                metrics.put(key, 0);
            }
        }
        return metrics;
    }

    @GetMapping("/dashboard")
    public String adminDashboard(Model model) {
        try {
            Map<String, Object> metrics = new HashMap<>();
            
            // Get real data from database
            List<Student> allStudents = studentService.getAllStudents();
            metrics.put("totalStudents", allStudents.size());
            
            long activeStudents = allStudents.stream()
                    .filter(s -> s.getAdmittedProgramId() != null)
                    .count();
            metrics.put("activeStudents", activeStudents);
            
            long pendingVerification = allStudents.stream()
                    .filter(s -> !s.isProfileCompleted())
                    .count();
            metrics.put("pendingVerification", pendingVerification);
            
            // Calculate total revenue from invoices
            List<FeeInvoice> allInvoices = financeService.getAllInvoices();
            BigDecimal totalRevenue = allInvoices.stream()
                    .map(FeeInvoice::getPaidAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            metrics.put("totalRevenue", totalRevenue);
            // Get recent enrollments (applications)
            List<Enrollment> recentEnrollments = academicsService.getEnrollmentsByStatus(
                    com.futuretech.academics.domain.enums.EnrollmentStatus.INITIATED
            );
            List<Map<String, Object>> recentAppsMapped = new ArrayList<>();
            for (Enrollment enrollment : recentEnrollments) {
                Map<String, Object> appMap = new HashMap<>();
                appMap.put("id", enrollment.getId());
                appMap.put("studentId", enrollment.getStudentId());
                appMap.put("programId", enrollment.getProgramId());
                appMap.put("createdAt", enrollment.getCreatedAt());
                appMap.put("status", enrollment.getStatus());

                // Fetch Student Name
                String studentName = "Unknown";
                try {
                    Student student = studentService.getStudentById(enrollment.getStudentId());
                    if (student != null) {
                        studentName = student.getName();
                    }
                } catch (Exception ignored) {
                    log.warn("Failed to fetch student name for enrollment {}", enrollment.getId(), ignored);
                }
                appMap.put("studentName", studentName);

                // Fetch Program Name
                String programName = "Selected Program";
                try {
                    AcademicProgram program = academicsService.getProgramById(enrollment.getProgramId());
                    if (program != null) {
                        programName = program.getProgramName();
                    }
                } catch (Exception ignored) {
                    log.warn("Failed to fetch program name for enrollment {}", enrollment.getId(), ignored);
                }
                appMap.put("programName", programName);

                recentAppsMapped.add(appMap);
            }
            model.addAttribute("recentApplications", recentAppsMapped);
            
            model.addAttribute("metrics", metrics);
            return "admin/dashboard";
        } catch (Exception e) {
            // On error, return empty data instead of mock
            Map<String, Object> emptyMetrics = createEmptyMetrics("totalStudents", "activeStudents", 
                    "pendingVerification", "totalRevenue", "activeOrders");
            model.addAttribute("metrics", emptyMetrics);
            model.addAttribute("recentApplications", List.of());
            return "admin/dashboard";
        }
    }

    @GetMapping("/students")
    @PreAuthorize("hasAuthority('student:read')")
    public String adminStudents(Model model) {
        try {
            Map<String, Object> stats = new HashMap<>();
            
            List<Student> allStudents = studentService.getAllStudents();
            stats.put("totalStudents", allStudents.size());
            
            long activeStudents = allStudents.stream()
                    .filter(s -> s.getAdmittedProgramId() != null)
                    .count();
            stats.put("activeStudents", activeStudents);
            
            long completedProfiles = allStudents.stream()
                    .filter(Student::isProfileCompleted)
                    .count();
            stats.put("completedProfiles", completedProfiles);
            
            // Students enrolled this month - using profile completion as proxy since createdAt not available
            stats.put("newThisMonth", 0);
            
            model.addAttribute("stats", stats);
            return "admin/students";
        } catch (Exception e) {
            // On error, return empty stats instead of mock
            Map<String, Object> emptyStats = createEmptyMetrics("totalStudents", "activeStudents", 
                    "completedProfiles", "newThisMonth");
            model.addAttribute("stats", emptyStats);
            return "admin/students";
        }
    }

    @GetMapping("/programs")
    @PreAuthorize("hasAuthority('academics:read')")
    public String adminPrograms(Model model) {
        try {
            Map<String, Object> metrics = new HashMap<>();
            
            List<com.futuretech.academics.domain.AcademicProgram> allPrograms = academicsService.getAllPrograms();
            metrics.put("totalPrograms", allPrograms.size());
            
            List<com.futuretech.academics.domain.AcademicProgram> activePrograms = academicsService.getActivePrograms();
            metrics.put("activePrograms", activePrograms.size());
            
            int totalCredits = allPrograms.stream()
                    .mapToInt(com.futuretech.academics.domain.AcademicProgram::getTotalCredits)
                    .sum();
            metrics.put("totalCredits", totalCredits);
            
            // Programs created this year - not available without createdAt field
            metrics.put("newThisYear", 0);
            
            model.addAttribute("metrics", metrics);
            return "admin/programs";
        } catch (Exception e) {
            // On error, return empty metrics instead of mock
            Map<String, Object> emptyMetrics = createEmptyMetrics("totalPrograms", "activePrograms", 
                    "totalCredits", "newThisYear");
            model.addAttribute("metrics", emptyMetrics);
            return "admin/programs";
        }
    }
    
    @GetMapping("/subjects")
    @PreAuthorize("hasAuthority('academics:read')")
    public String adminSubjects() {
        return "admin/subjects";
    }
    
    @GetMapping("/enrollments")
    @PreAuthorize("hasAuthority('enrollment:read')")
    public String adminEnrollments() {
        return "admin/enrollments";
    }

    @GetMapping("/verify-payments")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('enrollment:approve')")
    public String verifyPayments() {
        return "admin/verify-payments";
    }

    @GetMapping("/fee-receipt/{id}")
    @PreAuthorize("hasAuthority('finance:read')")
    public String feeReceipt(@PathVariable UUID id, Model model) {
        try {
            FeeInvoice invoice = financeService.getInvoiceById(id);
            model.addAttribute("invoice", invoice);

            Student student = studentService.getStudentById(invoice.getStudentId());
            model.addAttribute("studentName", student != null ? student.getName() : "N/A");
            model.addAttribute("studentRoll", student != null ? student.getRollNumber() : "N/A");

            String programName = "";
            if (invoice.getEnrollmentId() != null) {
                try {
                    Enrollment enrollment = academicsService.getEnrollmentById(invoice.getEnrollmentId());
                    AcademicProgram program = academicsService.getProgramById(enrollment.getProgramId());
                    programName = program != null ? program.getProgramName() : "";
                } catch (Exception ignored) {
                    log.warn("Failed to fetch program name for enrollment on invoice {}", id, ignored);
                }
            } else if (student != null && student.getAdmittedProgramId() != null) {
                try {
                    AcademicProgram program = academicsService.getProgramById(student.getAdmittedProgramId());
                    programName = program != null ? program.getProgramName() : "";
                } catch (Exception ignored) {
                    log.warn("Failed to fetch program name for admitted student on invoice {}", id, ignored);
                }
            }
            model.addAttribute("programName", programName);
        } catch (Exception e) {
            model.addAttribute("error", "Invoice not found: " + e.getMessage());
        }
        return "admin/fee-receipt";
    }

    @GetMapping("/fees")
    @PreAuthorize("hasAuthority('finance:read')")
    public String adminFees(Model model,
                             @RequestParam(defaultValue = "invoices") String tab) {
        try {
            model.addAttribute("activeTab", tab);
            Map<String, Object> metrics = new HashMap<>();
            List<FeeInvoice> allInvoices = financeService.getAllInvoices();
            LocalDate today = LocalDate.now();

            // Shared KPIs
            BigDecimal totalRevenue = allInvoices.stream()
                    .map(FeeInvoice::getPaidAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            metrics.put("totalRevenue", totalRevenue);

            List<FeeInvoice> pendingInvoices = financeService.getPendingInvoices();
            BigDecimal pendingPayments = pendingInvoices.stream()
                    .map(inv -> inv.getTotalAmount().subtract(inv.getPaidAmount()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            metrics.put("pendingPayments", pendingPayments);

            BigDecimal verifiedToday = allInvoices.stream()
                    .filter(inv -> inv.getPaymentDate() != null && inv.getPaymentDate().isEqual(today))
                    .map(FeeInvoice::getPaidAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            metrics.put("verifiedToday", verifiedToday);

            BigDecimal overdueInvoices = pendingInvoices.stream()
                    .filter(inv -> inv.getDueDate() != null && inv.getDueDate().isBefore(today))
                    .map(inv -> inv.getTotalAmount().subtract(inv.getPaidAmount()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            metrics.put("overdueInvoices", overdueInvoices);
            model.addAttribute("metrics", metrics);

            // Tab-specific data
            if ("payments".equals(tab)) {
                List<FeeInvoice> submitted = allInvoices.stream()
                        .filter(i -> PaymentStatus.PAYMENT_SUBMITTED.name().equals(i.getPaymentStatus()))
                        .toList();
                List<Map<String, Object>> paymentList = new ArrayList<>();
                for (FeeInvoice inv : submitted) {
                    Map<String, Object> item = new HashMap<>();
                    item.put("invoice", inv);
                    try {
                        Student s = studentService.getStudentById(inv.getStudentId());
                        item.put("studentName", s.getName());
                        item.put("studentRoll", s.getRollNumber());
                    } catch (Exception e) {
                        item.put("studentName", "Unknown");
                        item.put("studentRoll", "N/A");
                    }
                    paymentList.add(item);
                }
                model.addAttribute("paymentSubmissions", paymentList);
            }

            if ("revenue".equals(tab)) {
                // Monthly revenue breakdown for last 6 months
                List<Map<String, Object>> monthlyRevenue = new ArrayList<>();
                for (int i = 5; i >= 0; i--) {
                    LocalDate monthStart = today.minusMonths(i).withDayOfMonth(1);
                    LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);
                    LocalDate finalMonthStart = monthStart;
                    LocalDate finalMonthEnd = monthEnd;
                    BigDecimal monthRevenue = allInvoices.stream()
                            .filter(inv -> PaymentStatus.PAID.name().equals(inv.getPaymentStatus()))
                            .filter(inv -> inv.getPaymentDate() != null
                                    && !inv.getPaymentDate().isBefore(finalMonthStart)
                                    && !inv.getPaymentDate().isAfter(finalMonthEnd))
                            .map(FeeInvoice::getPaidAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    Map<String, Object> monthData = new HashMap<>();
                    monthData.put("label", monthStart.getMonth().toString().substring(0, 3) + " " + monthStart.getYear());
                    monthData.put("revenue", monthRevenue);
                    monthlyRevenue.add(monthData);
                }
                model.addAttribute("monthlyRevenue", monthlyRevenue);

                long totalInvoices = allInvoices.size();
                long paidCount = allInvoices.stream().filter(i -> PaymentStatus.PAID.name().equals(i.getPaymentStatus())).count();
                long pendingCount = allInvoices.stream().filter(i -> PaymentStatus.PENDING.name().equals(i.getPaymentStatus())).count();
                long submittedCount = allInvoices.stream().filter(i -> PaymentStatus.PAYMENT_SUBMITTED.name().equals(i.getPaymentStatus())).count();

                Map<String, Object> invoiceStats = new HashMap<>();
                invoiceStats.put("total", totalInvoices);
                invoiceStats.put("paid", paidCount);
                invoiceStats.put("pending", pendingCount);
                invoiceStats.put("submitted", submittedCount);
                model.addAttribute("invoiceStats", invoiceStats);
            }

            return "admin/fees";
        } catch (Exception e) {
            Map<String, Object> emptyMetrics = createEmptyMetrics("totalRevenue", "pendingPayments",
                    "verifiedToday", "overdueInvoices");
            model.addAttribute("metrics", emptyMetrics);
            model.addAttribute("activeTab", tab);
            return "admin/fees";
        }
    }

    @GetMapping("/canteen/menu")
    @PreAuthorize("hasAuthority('canteen:read')")
    public String adminCanteenMenu(Model model) {
        try {
            Map<String, Object> metrics = new HashMap<>();
            
            List<MenuItem> allItems = canteenService.getAllMenuItems();
            metrics.put("totalItems", allItems.size());
            
            List<MenuItem> availableItems = canteenService.getAvailableMenuItems();
            metrics.put("availableItems", availableItems.size());
            
            long outOfStock = allItems.stream()
                    .filter(item -> !item.isAvailable())
                    .count();
            metrics.put("outOfStock", outOfStock);
            
            // Today's orders
            LocalDate today = LocalDate.now();
            List<Order> allOrders = canteenService.getAllOrders();
            long todayOrders = allOrders.stream()
                    .filter(order -> order.getCreatedAt() != null && order.getCreatedAt().toLocalDate().isEqual(today))
                    .count();
            metrics.put("todayOrders", todayOrders);
            
            model.addAttribute("metrics", metrics);
            return "admin/canteen/menu";
        } catch (Exception e) {
            // On error, return empty metrics instead of mock
            Map<String, Object> emptyMetrics = createEmptyMetrics("totalItems", "availableItems", 
                    "outOfStock", "todayOrders");
            model.addAttribute("metrics", emptyMetrics);
            return "admin/canteen/menu";
        }
    }

    @GetMapping("/canteen/orders")
    @PreAuthorize("hasAuthority('canteen:read')")
    public String adminCanteenOrders(Model model) {
        try {
            Map<String, Object> metrics = new HashMap<>();
            List<Order> allOrders = canteenService.getAllOrders();
            
            LocalDate today = LocalDate.now();
            long todayOrders = allOrders.stream()
                    .filter(order -> order.getCreatedAt() != null && order.getCreatedAt().toLocalDate().isEqual(today))
                    .count();
            metrics.put("todayOrders", todayOrders);
            
            long pendingOrders = allOrders.stream()
                    .filter(order -> "PENDING".equals(order.getStatus()))
                    .count();
            metrics.put("pendingOrders", pendingOrders);
            
            long preparingOrders = allOrders.stream()
                    .filter(order -> "PREPARING".equals(order.getStatus()))
                    .count();
            metrics.put("preparingOrders", preparingOrders);
            
            long completedOrders = allOrders.stream()
                    .filter(order -> "COMPLETED".equals(order.getStatus()))
                    .count();
            metrics.put("completedOrders", completedOrders);
            
            model.addAttribute("metrics", metrics);

            return "admin/canteen/orders";
        } catch (Exception e) {
            Map<String, Object> emptyMetrics = createEmptyMetrics("todayOrders", "pendingOrders", 
                    "preparingOrders", "completedOrders");
            model.addAttribute("metrics", emptyMetrics);
            return "admin/canteen/orders";
        }
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAuthority('reports:read')")
    public String adminReports(Model model) {
        try {
            Map<String, Object> reportData = new HashMap<>();
            
            // Student Statistics
            List<Student> allStudents = studentService.getAllStudents();
            Map<String, Object> studentStats = new HashMap<>();
            studentStats.put("total", allStudents.size());
            studentStats.put("active", allStudents.stream().filter(s -> s.getAdmittedProgramId() != null).count());
            studentStats.put("profileCompleted", allStudents.stream().filter(Student::isProfileCompleted).count());
            studentStats.put("profilePending", allStudents.stream().filter(s -> !s.isProfileCompleted()).count());
            
            // Admission Type Distribution
            Map<String, Long> admissionTypes = new HashMap<>();
            allStudents.forEach(s -> {
                String type = s.getAdmissionType() != null ? s.getAdmissionType().name() : "UNKNOWN";
                admissionTypes.put(type, admissionTypes.getOrDefault(type, 0L) + 1);
            });
            studentStats.put("admissionTypes", admissionTypes);
            
            reportData.put("studentStats", studentStats);
            
            // Financial Statistics
            List<FeeInvoice> allInvoices = financeService.getAllInvoices();
            Map<String, Object> financeStats = new HashMap<>();
            
            double totalRevenue = allInvoices.stream()
                    .map(FeeInvoice::getPaidAmount)
                    .filter(Objects::nonNull)
                    .mapToDouble(BigDecimal::doubleValue)
                    .sum();
            financeStats.put("totalRevenue", totalRevenue);
            
            double totalOutstanding = allInvoices.stream()
                    .mapToDouble(inv -> {
                        BigDecimal total = inv.getTotalAmount();
                        BigDecimal paid = inv.getPaidAmount();
                        return total != null ? total.subtract(paid != null ? paid : BigDecimal.ZERO).doubleValue() : 0.0;
                    })
                    .sum();
            financeStats.put("totalOutstanding", totalOutstanding);
            
            long paidInvoices = allInvoices.stream()
                    .filter(inv -> PaymentStatus.PAID.name().equals(inv.getPaymentStatus()))
                    .count();
            financeStats.put("paidInvoices", paidInvoices);
            
            long pendingInvoices = allInvoices.stream()
                    .filter(inv -> !PaymentStatus.PAID.name().equals(inv.getPaymentStatus()))
                    .count();
            financeStats.put("pendingInvoices", pendingInvoices);
            
            // Overdue invoices
            LocalDate today = LocalDate.now();
            long overdueCount = allInvoices.stream()
                    .filter(inv -> !PaymentStatus.PAID.name().equals(inv.getPaymentStatus()))
                    .filter(inv -> inv.getDueDate() != null && inv.getDueDate().isBefore(today))
                    .count();
            financeStats.put("overdueInvoices", overdueCount);
            
            reportData.put("financeStats", financeStats);
            
            // Academic Statistics
            List<com.futuretech.academics.domain.AcademicProgram> allPrograms = academicsService.getAllPrograms();
            List<Enrollment> allEnrollments = academicsService.getEnrollmentsByStatus(
                    com.futuretech.academics.domain.enums.EnrollmentStatus.ACTIVE
            );
            
            Map<String, Object> academicStats = new HashMap<>();
            academicStats.put("totalPrograms", allPrograms.size());
            academicStats.put("activePrograms", academicsService.getActivePrograms().size());
            academicStats.put("totalEnrollments", allEnrollments.size());
            
            // Enrollment status distribution
            Map<String, Long> enrollmentStatus = new HashMap<>();
            allEnrollments.forEach(e -> {
                String status = e.getStatus() != null ? e.getStatus().name() : "UNKNOWN";
                enrollmentStatus.put(status, enrollmentStatus.getOrDefault(status, 0L) + 1);
            });
            academicStats.put("enrollmentStatus", enrollmentStatus);
            
            reportData.put("academicStats", academicStats);
            
            // Canteen Statistics
            List<MenuItem> allMenuItems = canteenService.getAllMenuItems();
            List<Order> allOrders = canteenService.getAllOrders();
            
            Map<String, Object> canteenStats = new HashMap<>();
            canteenStats.put("totalMenuItems", allMenuItems.size());
            canteenStats.put("availableItems", canteenService.getAvailableMenuItems().size());
            canteenStats.put("totalOrders", allOrders.size());
            
            double canteenRevenue = allOrders.stream()
                    .filter(o -> "COMPLETED".equals(o.getStatus()))
                    .map(Order::getTotalAmount)
                    .filter(Objects::nonNull)
                    .mapToDouble(BigDecimal::doubleValue)
                    .sum();
            canteenStats.put("canteenRevenue", canteenRevenue);
            
            // Order status distribution
            Map<String, Long> orderStatus = new HashMap<>();
            allOrders.forEach(o -> {
                String status = o.getStatus() != null ? o.getStatus() : "UNKNOWN";
                orderStatus.put(status, orderStatus.getOrDefault(status, 0L) + 1);
            });
            canteenStats.put("orderStatus", orderStatus);
            
            reportData.put("canteenStats", canteenStats);
            
            // Lead Management / CRM Statistics
            List<Lead> allLeads = leadService.getAllLeads();
            Map<String, Object> leadStats = new HashMap<>();
            leadStats.put("totalLeads", allLeads.size());

            Map<String, Long> pipeline = new LinkedHashMap<>();
            pipeline.put("new", leadService.getLeadCountByStatus(LeadStatus.NEW));
            pipeline.put("assigned", leadService.getLeadCountByStatus(LeadStatus.ASSIGNED));
            pipeline.put("contacted", leadService.getLeadCountByStatus(LeadStatus.CONTACTED));
            pipeline.put("followUpScheduled", leadService.getLeadCountByStatus(LeadStatus.FOLLOW_UP_SCHEDULED));
            pipeline.put("visitedCampus", leadService.getLeadCountByStatus(LeadStatus.VISITED_CAMPUS));
            pipeline.put("converted", leadService.getLeadCountByStatus(LeadStatus.CONVERTED));
            pipeline.put("lost", leadService.getLeadCountByStatus(LeadStatus.LOST));
            leadStats.put("pipeline", pipeline);

            List<Map<String, Object>> generatorPerf = new ArrayList<>();
            allLeads.stream().map(l -> l.getGeneratedBy()).filter(u -> u != null).distinct().forEach(g -> {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("id", g.getId().toString());
                entry.put("name", g.getUsername());
                entry.put("totalLeads", leadService.getLeadCountByGenerator(g.getId()));
                generatorPerf.add(entry);
            });
            leadStats.put("generatorPerformance", generatorPerf);

            List<Map<String, Object>> counselorPerf = new ArrayList<>();
            allLeads.stream().map(l -> l.getAssignedTo()).filter(u -> u != null).distinct().forEach(c -> {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("id", c.getId().toString());
                entry.put("name", c.getUsername());
                entry.put("assignedLeads", leadService.getLeadCountByCounselor(c.getId()));
                entry.put("conversions", leadService.getConversionCount(c.getId()));
                counselorPerf.add(entry);
            });
            leadStats.put("counselorPerformance", counselorPerf);

            reportData.put("leadStats", leadStats);
            
            // System Overview
            Map<String, Object> systemOverview = new HashMap<>();
            systemOverview.put("totalUsers", allStudents.size());
            systemOverview.put("totalTransactions", allInvoices.size() + allOrders.size());
            systemOverview.put("systemHealth", "Operational");
            systemOverview.put("lastUpdated", today.toString());
            
            reportData.put("systemOverview", systemOverview);
            
            model.addAttribute("reportData", reportData);
            return "admin/reports";
        } catch (Exception e) {
            model.addAttribute("reportData", new HashMap<>());
            model.addAttribute("error", "Unable to load reports: " + e.getMessage());
            return "admin/reports";
        }
    }

    @GetMapping("/reports-data")
    @ResponseBody
    @PreAuthorize("hasAuthority('reports:read')")
    public Map<String, Object> getReportDataJson() {
        Map<String, Object> data = new HashMap<>();
        try {
            List<Student> allStudents = studentService.getAllStudents();
            Map<String, Object> studentStats = new HashMap<>();
            studentStats.put("total", allStudents.size());
            studentStats.put("active", allStudents.stream().filter(s -> s.getAdmittedProgramId() != null).count());
            studentStats.put("profileCompleted", allStudents.stream().filter(Student::isProfileCompleted).count());
            studentStats.put("profilePending", allStudents.stream().filter(s -> !s.isProfileCompleted()).count());
            Map<String, Long> admissionTypes = new HashMap<>();
            allStudents.forEach(s -> {
                String type = s.getAdmissionType() != null ? s.getAdmissionType().name() : "UNKNOWN";
                admissionTypes.put(type, admissionTypes.getOrDefault(type, 0L) + 1);
            });
            studentStats.put("admissionTypes", admissionTypes);
            data.put("studentStats", studentStats);

            List<FeeInvoice> allInvoices = financeService.getAllInvoices();
            Map<String, Object> financeStats = new HashMap<>();
            financeStats.put("totalRevenue", allInvoices.stream().map(FeeInvoice::getPaidAmount).filter(Objects::nonNull).mapToDouble(BigDecimal::doubleValue).sum());
            financeStats.put("totalOutstanding", allInvoices.stream().mapToDouble(inv -> { BigDecimal t = inv.getTotalAmount(); BigDecimal p = inv.getPaidAmount(); return t != null ? t.subtract(p != null ? p : BigDecimal.ZERO).doubleValue() : 0.0; }).sum());
            financeStats.put("paidInvoices", allInvoices.stream().filter(inv -> PaymentStatus.PAID.name().equals(inv.getPaymentStatus())).count());
            financeStats.put("pendingInvoices", allInvoices.stream().filter(inv -> !PaymentStatus.PAID.name().equals(inv.getPaymentStatus())).count());
            financeStats.put("overdueInvoices", allInvoices.stream().filter(inv -> !PaymentStatus.PAID.name().equals(inv.getPaymentStatus())).filter(inv -> inv.getDueDate() != null && inv.getDueDate().isBefore(LocalDate.now())).count());
            data.put("financeStats", financeStats);

            List<Enrollment> enrollments = academicsService.getEnrollmentsByStatus(com.futuretech.academics.domain.enums.EnrollmentStatus.ACTIVE);
            Map<String, Object> academicStats = new HashMap<>();
            academicStats.put("totalPrograms", academicsService.getAllPrograms().size());
            academicStats.put("activePrograms", academicsService.getActivePrograms().size());
            academicStats.put("totalEnrollments", enrollments.size());
            Map<String, Long> enrollmentStatus = new HashMap<>();
            enrollments.forEach(e -> enrollmentStatus.merge(e.getStatus() != null ? e.getStatus().name() : "UNKNOWN", 1L, Long::sum));
            academicStats.put("enrollmentStatus", enrollmentStatus);
            data.put("academicStats", academicStats);

            List<com.futuretech.canteen.domain.Order> allOrders = canteenService.getAllOrders();
            Map<String, Object> canteenStats = new HashMap<>();
            canteenStats.put("totalMenuItems", canteenService.getAllMenuItems().size());
            canteenStats.put("availableItems", canteenService.getAvailableMenuItems().size());
            canteenStats.put("totalOrders", allOrders.size());
            canteenStats.put("canteenRevenue", allOrders.stream().filter(o -> "COMPLETED".equals(o.getStatus())).map(com.futuretech.canteen.domain.Order::getTotalAmount).filter(Objects::nonNull).mapToDouble(BigDecimal::doubleValue).sum());
            Map<String, Long> orderStatus = new HashMap<>();
            allOrders.forEach(o -> orderStatus.merge(o.getStatus() != null ? o.getStatus() : "UNKNOWN", 1L, Long::sum));
            canteenStats.put("orderStatus", orderStatus);
            data.put("canteenStats", canteenStats);

            // Lead / CRM Statistics
            List<Lead> allLeads = leadService.getAllLeads();
            Map<String, Object> leadStats = new HashMap<>();
            leadStats.put("totalLeads", allLeads.size());

            Map<String, Long> pipeline = new LinkedHashMap<>();
            pipeline.put("new", leadService.getLeadCountByStatus(LeadStatus.NEW));
            pipeline.put("assigned", leadService.getLeadCountByStatus(LeadStatus.ASSIGNED));
            pipeline.put("contacted", leadService.getLeadCountByStatus(LeadStatus.CONTACTED));
            pipeline.put("followUpScheduled", leadService.getLeadCountByStatus(LeadStatus.FOLLOW_UP_SCHEDULED));
            pipeline.put("visitedCampus", leadService.getLeadCountByStatus(LeadStatus.VISITED_CAMPUS));
            pipeline.put("converted", leadService.getLeadCountByStatus(LeadStatus.CONVERTED));
            pipeline.put("lost", leadService.getLeadCountByStatus(LeadStatus.LOST));
            leadStats.put("pipeline", pipeline);

            List<Map<String, Object>> generatorPerf = new ArrayList<>();
            allLeads.stream().map(l -> l.getGeneratedBy()).filter(u -> u != null).distinct().forEach(g -> {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("name", g.getUsername());
                entry.put("totalLeads", leadService.getLeadCountByGenerator(g.getId()));
                generatorPerf.add(entry);
            });
            leadStats.put("generatorPerformance", generatorPerf);

            List<Map<String, Object>> counselorPerf = new ArrayList<>();
            allLeads.stream().map(l -> l.getAssignedTo()).filter(u -> u != null).distinct().forEach(c -> {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("name", c.getUsername());
                entry.put("assignedLeads", leadService.getLeadCountByCounselor(c.getId()));
                entry.put("conversions", leadService.getConversionCount(c.getId()));
                counselorPerf.add(entry);
            });
            leadStats.put("counselorPerformance", counselorPerf);

            data.put("leadStats", leadStats);

            Map<String, Object> systemOverview = new HashMap<>();
            systemOverview.put("totalUsers", allStudents.size());
            systemOverview.put("totalTransactions", allInvoices.size() + allOrders.size());
            systemOverview.put("systemHealth", "Operational");
            systemOverview.put("lastUpdated", LocalDate.now().toString());
            data.put("systemOverview", systemOverview);
        } catch (Exception ignored) {
            log.warn("Failed to load report data JSON", ignored);
        }
        return data;
    }

    @GetMapping("/lecturers")
    @PreAuthorize("hasAuthority('academics:read')")
    public String adminLecturers(Model model) {
        try {
            List<Subject> allSubjects = academicsService.getAllSubjects();
            model.addAttribute("subjects", allSubjects);
            Map<Integer, List<Map<String, Object>>> groupedSubjects = new TreeMap<>();
            for (Subject s : allSubjects) {
                int sem = s.getSemesterNumber();
                Map<String, Object> item = new HashMap<>();
                item.put("id", s.getId());
                item.put("subjectName", s.getSubjectName());
                item.put("subjectCode", s.getSubjectCode());
                String progName = (s.getProgram() != null) ? s.getProgram().getProgramName() : "";
                item.put("programName", progName);
                groupedSubjects.computeIfAbsent(sem, k -> new ArrayList<>()).add(item);
            }
            model.addAttribute("groupedSubjects", groupedSubjects);
            model.addAttribute("programs", academicsService.getAllPrograms());
        } catch (Exception e) {
            model.addAttribute("subjects", List.of());
            model.addAttribute("groupedSubjects", new TreeMap<>());
            model.addAttribute("programs", List.of());
        }
        return "admin/lecturers";
    }

    @GetMapping("/notifications")
    @PreAuthorize("hasAuthority('notification:read')")
    public String adminNotifications() {
        return "admin/notifications";
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('user:read')")
    public String adminUsers(Model model) {
        try {
            model.addAttribute("roles", authService.getAllRoles());
        } catch (Exception e) {
            model.addAttribute("roles", List.of());
        }
        return "admin/users";
    }

    @GetMapping("/authorities")
    @PreAuthorize("hasAuthority('user:read')")
    public String adminAuthorities() {
        return "admin/authorities";
    }

    @GetMapping("/features")
    @PreAuthorize("hasAuthority('user:read')")
    public String adminFeatures(Model model) {
        try {
            model.addAttribute("features", featureService.getAllFeatures());
        } catch (Exception e) {
            model.addAttribute("features", List.of());
        }
        return "admin/features";
    }

    @GetMapping("/transcripts")
    public String adminTranscripts() {
        return "redirect:/admin/students";
    }

    @PostMapping("/students/{studentId}/promote")
    @PreAuthorize("hasAuthority('admin:write')")
    public String adminPromoteStudent(@PathVariable UUID studentId, RedirectAttributes ra) {
        try {
            boolean promoted = lmsService.evaluateAndPromoteStudent(studentId);
            if (promoted) {
                ra.addFlashAttribute("successMessage", "Student promoted to next semester successfully!");
            } else {
                ra.addFlashAttribute("errorMessage", "Promotion failed. Ensure all courses have graded final exams with ≥50% score.");
            }
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", "Error: " + e.getMessage());
        }
        return "redirect:/admin/students";
    }

    @GetMapping("/students/{studentId}/transcript")
    @PreAuthorize("hasAuthority('student:read')")
    public String adminTranscript(@PathVariable UUID studentId, Model model, RedirectAttributes ra) {
        try {
            Student student = studentService.getStudentById(studentId);
            Map<String, Object> transcript = transcriptService.getTranscript(studentId);
            model.addAttribute("targetStudent", student);
            model.addAttribute("semesterSubjects", transcript.get("semesterSubjects"));
            model.addAttribute("semesterGpas", transcript.get("semesterGpas"));
            model.addAttribute("cumulativeGpa", transcript.get("cumulativeGpa"));
            model.addAttribute("totalCreditsEarned", transcript.get("totalCreditsEarned"));
            model.addAttribute("totalCreditsAttempted", transcript.get("totalCreditsAttempted"));
            return "admin/transcript";
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/students";
        }
    }

    @GetMapping("/lockouts")
    @PreAuthorize("hasAuthority('user:read')")
    public String lockoutsPage(Model model) {
        return "admin/lockouts";
    }

}
