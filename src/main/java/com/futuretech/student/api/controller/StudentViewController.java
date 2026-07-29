package com.futuretech.student.api.controller;

import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.academics.application.AcademicsService;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.finance.application.FinanceService;
import com.futuretech.finance.domain.FeeInvoice;
import com.futuretech.student.api.dto.StudentProfileUpdateDTO;
import com.futuretech.student.application.StudentService;
import com.futuretech.student.domain.Student;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.*;

@Controller
@RequestMapping("/student") // Parent Path
public class StudentViewController {

    private final StudentService studentService;
    private final FinanceService financeService;
    private final AcademicsService academicsService;
    private final UserRepository userRepository;

    public StudentViewController(StudentService studentService,
                                 FinanceService financeService,
                                 AcademicsService academicsService,
                                 UserRepository userRepository) {
        this.studentService = studentService;
        this.financeService = financeService;
        this.academicsService = academicsService;
        this.userRepository = userRepository;
    }

    private Optional<User> resolveCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(authentication.getName());
    }

    private Optional<Student> resolveCurrentStudent(Authentication authentication) {
        return resolveCurrentUser(authentication)
                .flatMap(user -> studentService.getStudentByUserId(user.getId()));
    }

    private int mapEnrollmentStatusToStep(String status) {
        if (status == null || "NOT_STARTED".equals(status)) {
            return 1;
        }

        return switch (status) {
            case "INITIATED" -> 2;
            case "ELIGIBILITY_VERIFIED" -> 3;
            case "SUBJECTS_CONFIRMED" -> 4;
            case "INVOICE_GENERATED" -> 5;
            case "PAYMENT_SUBMITTED" -> 6;
            case "PAYMENT_VERIFIED" -> 7;
            case "ACTIVE" -> 8;
            case "REJECTED" -> 5; // Back to payment step
            default -> 1;
        };
    }

    @GetMapping("/dashboard") // FIXED: Removed redundant /student
    @PreAuthorize("hasRole('STUDENT')")
    public String studentDashboard(Model model, Authentication authentication) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }

        Optional<Student> studentOpt = studentService.getStudentByUserId(userOpt.get().getId());

        if (studentOpt.isEmpty()) {
            return "redirect:/student/profile?new=true"; // Force profile creation
        }

        Student student = studentOpt.get();
        Map<String, Object> metrics = new HashMap<>();

        metrics.put("studentName", student.getName());
        metrics.put("gpa", student.getGpa() != null ? student.getGpa() : 0.0);
        metrics.put("credits", student.getCompletedCredits());
        metrics.put("currentSemester", student.getEntrySemester() != null ? student.getEntrySemester() : "N/A");

        int hour = java.time.LocalTime.now().getHour();
        String greeting;
        if (hour < 12) greeting = "morning";
        else if (hour < 17) greeting = "afternoon";
        else greeting = "evening";
        metrics.put("greeting", greeting);

        // Fetch Real Enrollment Data
        List<Enrollment> enrollments = academicsService.getEnrollmentsByStudent(student.getId());
        Enrollment latestEnrollment = enrollments.stream()
                .max(Comparator.comparing(Enrollment::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);

        String enrollmentStatus = latestEnrollment != null && latestEnrollment.getStatus() != null
                ? latestEnrollment.getStatus().name()
                : "NOT_STARTED";
        metrics.put("enrollmentStatus", enrollmentStatus);
        metrics.put("enrollmentStep", mapEnrollmentStatusToStep(enrollmentStatus));

        // Fetch Real Finance Data
        List<FeeInvoice> invoices = financeService.getInvoicesByStudent(student.getId());
        BigDecimal pending = invoices.stream()
                .filter(i -> !"PAID".equals(i.getPaymentStatus()))
                .map(i -> i.getTotalAmount().subtract(i.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        metrics.put("feesPending", pending);

        // Check if next semester registration is available
        Integer currentSem = student.getCurrentSemester();
        boolean hasNextSemPending = false;
        if (currentSem != null && currentSem > 0) {
            hasNextSemPending = enrollments.stream()
                .anyMatch(e -> e.getEntrySemester() != null && e.getEntrySemester().equals(currentSem)
                    && e.getStatus() == com.futuretech.academics.domain.enums.EnrollmentStatus.INITIATED);
        }
        metrics.put("nextSemesterAvailable", hasNextSemPending);

        model.addAttribute("student", student);
        model.addAttribute("metrics", metrics);
        return "student/dashboard";
    }

    @GetMapping("/profile")
    @PreAuthorize("hasRole('STUDENT')")
    public String studentProfile(Model model, Authentication authentication) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }

        User user = userOpt.get();
        Optional<Student> studentOpt = studentService.getStudentByUserId(user.getId());

        StudentProfileUpdateDTO profileDTO;
        if (studentOpt.isPresent()) {
            Student student = studentOpt.get();
            profileDTO = StudentProfileUpdateDTO.builder()
                    .id(student.getId())
                    .userId(student.getUserId())
                    .name(student.getName())
                    .email(student.getEmail())
                    .dateOfBirth(student.getDateOfBirth())
                    .age(student.getAge())
                    .intermediateMarks(student.getIntermediateMarks())
                    .priorQualification(student.getPriorQualification())
                    .admissionType(student.getAdmissionType())
                    .entrySemester(student.getEntrySemester())
                    .transferCredits(student.getTransferCredits())
                    .admittedProgramId(student.getAdmittedProgramId())
                    .phone(student.getPhone())
                    .address(student.getAddress())
                    .build();
        } else {
            profileDTO = StudentProfileUpdateDTO.builder()
                    .userId(user.getId())
                    .email(user.getEmail())
                    .name(user.getUsername() != null ? user.getUsername() : "")
                    .transferCredits(0)
                    .build();
        }

        model.addAttribute("student", profileDTO);
        model.addAttribute("userEmail", user.getEmail());

        return "student/profile";
    }

    @PostMapping("/profile/update")
    @PreAuthorize("hasRole('STUDENT')")
    public String updateProfile(@Valid @ModelAttribute("student") StudentProfileUpdateDTO profileDTO,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }

        User user = userOpt.get();

        // Check for validation errors
        if (bindingResult.hasErrors()) {
            model.addAttribute("student", profileDTO);
            model.addAttribute("userEmail", user.getEmail());
            return "student/profile";
        }

        try {
            // Enforce ownership
            profileDTO.setUserId(user.getId());
            if (profileDTO.getEmail() == null || profileDTO.getEmail().isBlank()) {
                profileDTO.setEmail(user.getEmail());
            }

            // Map DTO to Entity
            Student studentData = Student.builder()
                    .id(profileDTO.getId())
                    .userId(profileDTO.getUserId())
                    .name(profileDTO.getName())
                    .email(profileDTO.getEmail())
                    .dateOfBirth(profileDTO.getDateOfBirth())
                    .age(profileDTO.getAge())
                    .intermediateMarks(profileDTO.getIntermediateMarks())
                    .priorQualification(profileDTO.getPriorQualification())
                    .admissionType(profileDTO.getAdmissionType())
                    .entrySemester(profileDTO.getEntrySemester())
                    .transferCredits(profileDTO.getTransferCredits() != null ? profileDTO.getTransferCredits() : 0)
                    .admittedProgramId(profileDTO.getAdmittedProgramId())
                    .phone(profileDTO.getPhone())
                    .address(profileDTO.getAddress())
                    .build();

            Student savedStudent;
            if (studentData.getId() == null) {
                savedStudent = studentService.createStudent(studentData);
            } else {
                savedStudent = studentService.updateStudent(studentData.getId(), studentData);
            }

            // Mark profile as completed if all required fields are filled
            if (savedStudent.getName() != null && savedStudent.getEmail() != null && 
                savedStudent.getAdmissionType() != null && savedStudent.getDateOfBirth() != null) {
                studentService.markProfileCompleted(savedStudent.getId());
            }

            redirectAttributes.addFlashAttribute("success", "Profile updated successfully!");
            return "redirect:/student/dashboard";
        } catch (Exception e) {
            model.addAttribute("error", "Error: " + e.getMessage());
            model.addAttribute("student", profileDTO);
            model.addAttribute("userEmail", user.getEmail());
            return "student/profile";
        }
    }

    @GetMapping("/enrollment")
    @PreAuthorize("hasRole('STUDENT')")
    public String studentEnrollment(Model model, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/profile?new=true";
        }

        model.addAttribute("student", studentOpt.get());
        return "student/enrollment";
    }
    
    @GetMapping("/my-enrollments")
    @PreAuthorize("hasRole('STUDENT')")
    public String studentMyEnrollments(Model model, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/profile?new=true";
        }

        model.addAttribute("student", studentOpt.get());
        return "student/my-enrollments";
    }

    @GetMapping("/payment-submission")
    @PreAuthorize("hasRole('STUDENT')")
    public String studentPaymentSubmission() {
        return "redirect:/student/my-enrollments";
    }

    @GetMapping("/fees")
    @PreAuthorize("hasRole('STUDENT')")
    public String studentFees(Model model, Authentication authentication) {
        Optional<Student> studentOpt = resolveCurrentStudent(authentication);
        if (studentOpt.isEmpty()) {
            return "redirect:/student/profile?new=true";
        }

        Student student = studentOpt.get();
        List<FeeInvoice> invoices = financeService.getInvoicesByStudent(student.getId());

        BigDecimal totalFee = invoices.stream()
                .map(FeeInvoice::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paidAmount = invoices.stream()
                .map(FeeInvoice::getPaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal pendingAmount = totalFee.subtract(paidAmount);

        LocalDate nextDueDate = invoices.stream()
                .filter(inv -> !"PAID".equalsIgnoreCase(inv.getPaymentStatus()))
                .map(FeeInvoice::getDueDate)
                .filter(Objects::nonNull)
                .min(LocalDate::compareTo)
                .orElse(LocalDate.now().plusDays(14));

        // Get program information
        String programName = "N/A";
        BigDecimal programFee = BigDecimal.ZERO;
        if (student.getAdmittedProgramId() != null) {
            try {
                var program = academicsService.getProgramById(student.getAdmittedProgramId());
                programName = program.getProgramName();
                programFee = program.getProgramFee();
            } catch (Exception e) {
                // Program not found, use defaults
                programName = "N/A";
                programFee = BigDecimal.ZERO;
            }
        }

        // Calculate fee breakdown
        BigDecimal tuitionFee = programFee;
        BigDecimal libraryFee = new BigDecimal("5000");
        BigDecimal labFee = new BigDecimal("10000");
        BigDecimal examFee = new BigDecimal("3000");
        BigDecimal activityFee = new BigDecimal("2000");
        BigDecimal calculatedTotal = tuitionFee.add(libraryFee).add(labFee).add(examFee).add(activityFee);

        // Determine current semester
        String currentSemester = getCurrentSemester();

        Map<String, Object> feeData = new HashMap<>();
        feeData.put("studentName", student.getName());
        feeData.put("studentId", student.getId());
        feeData.put("programName", programName);
        feeData.put("semester", currentSemester);
        feeData.put("totalFee", totalFee);
        feeData.put("paidAmount", paidAmount);
        feeData.put("pendingAmount", pendingAmount);
        feeData.put("dueDate", nextDueDate);
        
        // Fee breakdown
        feeData.put("tuitionFee", tuitionFee);
        feeData.put("libraryFee", libraryFee);
        feeData.put("labFee", labFee);
        feeData.put("examFee", examFee);
        feeData.put("activityFee", activityFee);
        feeData.put("calculatedTotal", calculatedTotal);

        model.addAttribute("feeData", feeData);
        return "student/fees";
    }

    private String getCurrentSemester() {
        int month = LocalDate.now().getMonthValue();
        int year = LocalDate.now().getYear();
        
        if (month >= 1 && month <= 5) {
            return "Spring " + year;
        } else if (month >= 6 && month <= 8) {
            return "Summer " + year;
        } else {
            return "Fall " + year;
        }
    }

    @GetMapping("/settings")
    @PreAuthorize("hasRole('STUDENT')")
    public String studentSettings(Model model, Authentication authentication) {
        Optional<User> userOpt = resolveCurrentUser(authentication);
        if (userOpt.isEmpty()) {
            return "redirect:/login";
        }

        Map<String, Object> settings = new HashMap<>();
        settings.put("email", userOpt.get().getEmail());
        settings.put("phone", "");
        settings.put("address", "");
        settings.put("emailNotifications", true);
        settings.put("smsNotifications", false);

        model.addAttribute("settings", settings);
        return "student/settings";
    }
}
