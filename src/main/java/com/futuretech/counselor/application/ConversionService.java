package com.futuretech.counselor.application;

import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Enrollment;
import com.futuretech.academics.domain.enums.AdmissionType;
import com.futuretech.academics.infrastructure.persistence.AcademicProgramRepository;
import com.futuretech.academics.infrastructure.persistence.EnrollmentRepository;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.RoleRepository;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.counselor.api.dto.ConversionResult;
import com.futuretech.counselor.domain.Conversion;
import com.futuretech.counselor.infrastructure.persistence.ConversionRepository;
import com.futuretech.generator.domain.Lead;
import com.futuretech.generator.infrastructure.persistence.LeadRepository;
import com.futuretech.notification.application.EmailService;
import com.futuretech.notification.application.NotificationService;
import com.futuretech.notification.domain.NotificationType;
import com.futuretech.shared.domain.exception.BusinessException;
import com.futuretech.student.domain.Student;
import com.futuretech.student.infrastructure.persistence.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class ConversionService {

    private static final Logger log = LoggerFactory.getLogger(ConversionService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789@#!$%";

    private final LeadRepository leadRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final StudentRepository studentRepository;
    private final AcademicProgramRepository programRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ConversionRepository conversionRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public ConversionService(LeadRepository leadRepository,
                             UserRepository userRepository,
                             RoleRepository roleRepository,
                             PasswordEncoder passwordEncoder,
                             StudentRepository studentRepository,
                             AcademicProgramRepository programRepository,
                             EnrollmentRepository enrollmentRepository,
                             ConversionRepository conversionRepository,
                             NotificationService notificationService,
                             EmailService emailService) {
        this.leadRepository = leadRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.studentRepository = studentRepository;
        this.programRepository = programRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.conversionRepository = conversionRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    public ConversionResult convertLead(UUID leadId, UUID counselorId, UUID programId,
                                         AdmissionType admissionType, LocalDate admissionDate,
                                         String remarks) {
        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() -> new BusinessException("Lead not found: " + leadId));

        lead.setStatus(com.futuretech.generator.domain.LeadStatus.CONVERTED);
        lead = leadRepository.save(lead);

        if (lead.getEmail() == null || lead.getEmail().isBlank()) {
            throw new BusinessException("Lead must have an email address to create a user account.");
        }

        if (conversionRepository.findByLead(lead).isPresent()) {
            throw new BusinessException("Lead has already been converted.");
        }

        AcademicProgram program = programRepository.findById(programId)
                .orElseThrow(() -> new BusinessException("Program not found: " + programId));

        String username = generateUsername(lead.getStudentName());
        String rawPassword = generatePassword();

        Role studentRole = roleRepository.findByName("STUDENT")
                .orElseThrow(() -> new BusinessException("STUDENT role not found in system"));

        User user = User.builder()
                .username(username)
                .email(lead.getEmail())
                .password(passwordEncoder.encode(rawPassword))
                .enabled(true)
                .roles(Set.of(studentRole))
                .build();
        user = userRepository.save(user);

        Student student = Student.builder()
                .userId(user.getId())
                .name(lead.getStudentName())
                .email(lead.getEmail())
                .phone(lead.getPhone() != null ? lead.getPhone() : "")
                .admissionType(admissionType)
                .entrySemester(1)
                .currentSemester(1)
                .admittedProgramId(programId)
                .build();
        student = studentRepository.save(student);

        BigDecimal feeAmount = program.getSemesterFee() != null
                ? program.getSemesterFee()
                : program.getProgramFee();

        Enrollment enrollment = Enrollment.builder()
                .studentId(student.getId())
                .programId(programId)
                .entrySemester(1)
                .entrySemester(1)
                .admissionType(admissionType)
                .feeAmount(feeAmount)
                .build();
        enrollment = enrollmentRepository.save(enrollment);

        Conversion conversion = Conversion.builder()
                .lead(lead)
                .counselor(userRepository.getReferenceById(counselorId))
                .admissionDate(admissionDate)
                .remarks(remarks)
                .build();
        conversionRepository.save(conversion);

        try {
            notificationService.createNotification(
                    user.getId(),
                    "Welcome to Future Tech University!",
                    "Your student account has been created. Username: " + username + ". Please login and complete your enrollment.",
                    NotificationType.GENERAL,
                    "/student/my-enrollments",
                    "STUDENT",
                    student.getId()
            );
        } catch (Exception e) {
            log.warn("Failed to create welcome notification for user {}: {}", user.getId(), e.getMessage());
        }

        try {
            String emailBody = buildWelcomeEmail(student.getName(), username, rawPassword);
            emailService.sendTransactionalEmail(lead.getEmail(),
                    "Welcome to Future Tech University - Your Account Credentials", emailBody);
        } catch (Exception e) {
            log.warn("Failed to send welcome email to {}: {}", lead.getEmail(), e.getMessage());
        }

        log.info("Lead {} converted to student {} (roll: {}) by counselor {}", leadId, student.getId(), student.getRollNumber(), counselorId);

        return new ConversionResult(
                lead.getId(), student.getId(), user.getId(), enrollment.getId(),
                student.getName(), student.getRollNumber(), username, rawPassword
        );
    }

    private String generateUsername(String studentName) {
        String base = studentName.replaceAll("[^a-zA-Z0-9]", "").toLowerCase();
        if (base.length() > 15) {
            base = base.substring(0, 15);
        }
        String username;
        int attempts = 0;
        do {
            int suffix = 1000 + RANDOM.nextInt(9000);
            username = base + suffix;
            attempts++;
            if (attempts > 50) {
                username = "stu" + System.currentTimeMillis();
                break;
            }
        } while (userRepository.existsByUsernameIgnoreCase(username));
        return username;
    }

    private String generatePassword() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(PASSWORD_CHARS.charAt(RANDOM.nextInt(PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }

    private String buildWelcomeEmail(String name, String username, String password) {
        return """
            Dear %s,

            Welcome to Future Tech University!

            Your student account has been created successfully. Here are your login credentials:

            Username: %s
            Password: %s

            Please login at the university portal and complete your enrollment process.
            We recommend changing your password after your first login.

            Best regards,
            Future Tech University Admissions
            """.formatted(name, username, password);
    }
}
