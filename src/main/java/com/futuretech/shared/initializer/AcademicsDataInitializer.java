package com.futuretech.shared.initializer;

import com.futuretech.academics.domain.AcademicProgram;
import com.futuretech.academics.domain.Subject;
import com.futuretech.academics.infrastructure.persistence.AcademicProgramRepository;
import com.futuretech.academics.infrastructure.persistence.SubjectRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@Order(2)
public class AcademicsDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AcademicsDataInitializer.class);

    private final AcademicProgramRepository programRepository;
    private final SubjectRepository subjectRepository;

    public AcademicsDataInitializer(AcademicProgramRepository programRepository,
                                     SubjectRepository subjectRepository) {
        this.programRepository = programRepository;
        this.subjectRepository = subjectRepository;
    }

    @Override
    public void run(String... args) {
        correctProgramSpellingErrors();
        initializeSubjectsForPrograms();
    }

    private void correctProgramSpellingErrors() {
        log.info("Checking and correcting academic program spelling errors...");
        List<AcademicProgram> programs = programRepository.findAll();
        for (AcademicProgram program : programs) {
            String name = program.getProgramName();
            if (name != null) {
                String corrected = name
                    .replaceAll("(?i)BACHEALORS", "BACHELORS")
                    .replaceAll("(?i)BUISNESS", "BUSINESS")
                    .replaceAll("(?i)ADMINSTRATION", "ADMINISTRATION");
                if (!corrected.equals(name)) {
                    program.setProgramName(corrected);
                    programRepository.save(program);
                    log.info("Corrected spelling in program name for {}: {} -> {}", program.getProgramCode(), name, corrected);
                }
            }
        }
    }

    private void initializeSubjectsForPrograms() {
        log.info("Checking program subjects initialization...");
        List<AcademicProgram> programs;
        try {
            programs = programRepository.findByActiveTrue();
        } catch (Exception e) {
            log.warn("Failed to load programs", e);
            return;
        }
        for (AcademicProgram program : programs) {
            String code = program.getProgramCode().toUpperCase();
            try {
                List<Subject> existing = subjectRepository.findByProgramId(program.getId());
                if (!existing.isEmpty()) {
                    log.info("Program {} already has {} subjects, skipping.", program.getProgramCode(), existing.size());
                    continue;
                }
            } catch (Exception e) {
                log.warn("Skipping program {} (id={})", program.getProgramCode(), program.getId(), e);
                continue;
            }
            log.info("Seeding subjects for program: {} - {}", program.getProgramCode(), program.getProgramName());
            int totalSubjects = 0;
            if (code.contains("ADP")) {
                totalSubjects += seedSemesterSubjects(program, 1, new String[][]{
                    {"ADP101", "English Composition & Communication", "3"},
                    {"ADP102", "Fundamentals of IT", "3"},
                    {"ADP103", "Mathematics for Computing", "3"},
                    {"ADP104", "Islamic Studies / Ethics", "2"},
                    {"ADP105", "Introduction to Business", "3"},
                    {"ADP106", "Computer Applications", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 2, new String[][]{
                    {"ADP201", "Technical Writing", "3"},
                    {"ADP202", "Database Management Systems", "3"},
                    {"ADP203", "Web Development Fundamentals", "3"},
                    {"ADP204", "Financial Accounting", "3"},
                    {"ADP205", "Statistics & Probability", "3"},
                    {"ADP206", "Object Oriented Programming", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 3, new String[][]{
                    {"ADP301", "E-Commerce & Digital Marketing", "3"},
                    {"ADP302", "Software Engineering Practices", "3"},
                    {"ADP303", "Data Analytics", "3"},
                    {"ADP304", "Human Resource Management", "3"},
                    {"ADP305", "Entrepreneurship", "3"},
                    {"ADP306", "Digital Literacy & Emerging Tech", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 4, new String[][]{
                    {"ADP401", "Final Year Project", "3"},
                    {"ADP402", "Professional Practices & Ethics", "3"},
                    {"ADP403", "Management Information Systems", "3"},
                    {"ADP404", "Business Communication", "3"},
                    {"ADP405", "Elective: Advanced IT Skills", "3"},
                    {"ADP406", "Capstone Seminar", "2"}
                });
            } else if (code.contains("CS") || code.contains("SE") || code.contains("AI") || code.contains("DS") || code.contains("IT")) {
                totalSubjects += seedSemesterSubjects(program, 1, new String[][]{
                    {"CS101", "Programming Fundamentals", "3"},
                    {"CS102", "Discrete Structures", "3"},
                    {"MTH101", "Calculus & Analytical Geometry", "3"},
                    {"ENG101", "English Composition", "3"},
                    {"ISL101", "Islamic Studies", "2"},
                    {"PHY101", "Applied Physics", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 2, new String[][]{
                    {"CS201", "Object Oriented Programming", "3"},
                    {"CS202", "Data Structures", "3"},
                    {"MTH201", "Linear Algebra", "3"},
                    {"ENG201", "Technical Writing", "3"},
                    {"CS203", "Digital Logic Design", "3"},
                    {"MTH202", "Probability & Statistics", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 3, new String[][]{
                    {"CS301", "Database Systems", "3"},
                    {"CS302", "Operating Systems", "3"},
                    {"CS303", "Computer Networks", "3"},
                    {"CS304", "Software Engineering", "3"},
                    {"MTH301", "Differential Equations", "3"},
                    {"CS305", "Web Technologies", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 4, new String[][]{
                    {"CS401", "Design & Analysis of Algorithms", "3"},
                    {"CS402", "Artificial Intelligence", "3"},
                    {"CS403", "Compiler Construction", "3"},
                    {"CS404", "Human Computer Interaction", "3"},
                    {"CS405", "Information Security", "3"},
                    {"MGT401", "Entrepreneurship", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 5, new String[][]{
                    {"CS501", "Machine Learning", "3"},
                    {"CS502", "Parallel & Distributed Computing", "3"},
                    {"CS503", "Mobile Application Development", "3"},
                    {"XXXX1", "Elective I", "3"},
                    {"XXXX2", "Elective II", "3"},
                    {"CS504", "Final Year Project I", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 6, new String[][]{
                    {"CS601", "Big Data Analytics", "3"},
                    {"CS602", "Cloud Computing", "3"},
                    {"CS603", "Computer Vision", "3"},
                    {"XXXX3", "Elective III", "3"},
                    {"XXXX4", "Elective IV", "3"},
                    {"CS604", "Final Year Project II", "3"}
                });
            } else if (code.contains("BA") || code.contains("BBA") || code.contains("AF") || code.contains("ACC")) {
                totalSubjects += seedSemesterSubjects(program, 1, new String[][]{
                    {"MGT101", "Principles of Management", "3"},
                    {"ACC101", "Financial Accounting", "3"},
                    {"ECO101", "Microeconomics", "3"},
                    {"ENG101", "English Composition", "3"},
                    {"ISL101", "Islamic Studies", "2"},
                    {"MTH101", "Business Mathematics", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 2, new String[][]{
                    {"MGT201", "Organizational Behavior", "3"},
                    {"ACC201", "Managerial Accounting", "3"},
                    {"ECO201", "Macroeconomics", "3"},
                    {"ENG201", "Business Communication", "3"},
                    {"MKT201", "Principles of Marketing", "3"},
                    {"MTH201", "Business Statistics", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 3, new String[][]{
                    {"FIN301", "Financial Management", "3"},
                    {"MGT301", "Human Resource Management", "3"},
                    {"MKT301", "Consumer Behavior", "3"},
                    {"ACC301", "Cost Accounting", "3"},
                    {"LAW301", "Business Law", "3"},
                    {"MGT302", "Operations Management", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 4, new String[][]{
                    {"FIN401", "Investment Analysis", "3"},
                    {"MGT401", "Strategic Management", "3"},
                    {"MKT401", "Digital Marketing", "3"},
                    {"ACC401", "Taxation", "3"},
                    {"MGT402", "Supply Chain Management", "3"},
                    {"ECO401", "Econometrics", "3"}
                });
            } else {
                totalSubjects += seedSemesterSubjects(program, 1, new String[][]{
                    {"GEN101", "Introduction to " + program.getProgramName(), "3"},
                    {"ENG101", "English Composition", "3"},
                    {"ISL101", "Islamic Studies", "2"},
                    {"MTH101", "Basic Mathematics", "3"},
                    {"COM101", "Computer Fundamentals", "3"},
                    {"GEN102", "Foundations of the Field", "3"}
                });
                totalSubjects += seedSemesterSubjects(program, 2, new String[][]{
                    {"ENG201", "Academic Writing", "3"},
                    {"GEN201", "Intermediate " + program.getProgramName(), "3"},
                    {"MTH201", "Statistics", "3"},
                    {"GEN202", "Practical Lab I", "3"},
                    {"GEN203", "Elective Foundation", "3"},
                    {"GEN204", "Professional Ethics", "3"}
                });
            }
            log.info("Seeded {} subjects for {}", totalSubjects, program.getProgramCode());
        }
        log.info("Program subjects initialization completed!");
    }

    private int seedSemesterSubjects(AcademicProgram program, int semester, String[][] subjects) {
        int count = 0;
        for (String[] subj : subjects) {
            String code = subj[0];
            boolean exists = subjectRepository.findByProgramId(program.getId()).stream()
                .anyMatch(s -> s.getSubjectCode().equals(code));
            if (exists) {
                continue;
            }
            Subject subject = Subject.builder()
                    .id(UUID.randomUUID())
                    .programId(program.getId())
                    .subjectCode(code)
                    .subjectName(subj[1])
                    .creditHours(Integer.parseInt(subj[2]))
                    .semesterNumber(semester)
                    .active(true)
                    .build();
            try {
                subjectRepository.save(subject);
                count++;
            } catch (Exception e) {
                log.warn("Failed to seed subject {} for program {}: {}", code, program.getProgramCode(), e.getMessage());
            }
        }
        return count;
    }
}
