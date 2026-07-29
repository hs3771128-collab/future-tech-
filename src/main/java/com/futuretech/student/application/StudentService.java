package com.futuretech.student.application;

import com.futuretech.student.domain.Student;
import com.futuretech.student.infrastructure.persistence.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }
    
    /**
     * Helper method to convert String ID to UUID with validation
     */
    private UUID convertToUUID(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("ID cannot be null or empty");
        }
        try {
            return UUID.fromString(id.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid UUID format: " + id);
        }
    }

    public Student createStudent(Student student) {
        return studentRepository.save(student);
    }

    public Student getStudentById(UUID id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + id));
    }

    public Optional<Student> findStudentById(UUID id) {
        return studentRepository.findById(id);
    }

    public java.util.Optional<Student> getStudentByUserId(UUID userId) {
        return studentRepository.findByUserId(userId);
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    public Student updateStudent(UUID id, Student studentDetails) {
        Student student = getStudentById(id);
        
        student.setName(studentDetails.getName());
        student.setEmail(studentDetails.getEmail());
        student.setIntermediateMarks(studentDetails.getIntermediateMarks());
        student.setPriorQualification(studentDetails.getPriorQualification());
        student.setAge(studentDetails.getAge());
        student.setDateOfBirth(studentDetails.getDateOfBirth());
        student.setAdmissionType(studentDetails.getAdmissionType());
        student.setEntrySemester(studentDetails.getEntrySemester());
        student.setTransferCredits(studentDetails.getTransferCredits());
        student.setAdmittedProgramId(studentDetails.getAdmittedProgramId());
        
        return studentRepository.save(student);
    }

    public void deleteStudent(UUID id) {
        Student student = getStudentById(id);
        studentRepository.delete(student);
    }

    public Student updateGpa(UUID studentId, Double gpa) {
        Student student = getStudentById(studentId);
        student.setGpa(gpa);
        return studentRepository.save(student);
    }

    public Student updateCompletedCredits(UUID studentId, Integer credits) {
        Student student = getStudentById(studentId);
        student.setCompletedCredits(credits);
        return studentRepository.save(student);
    }

    public Student markProfileCompleted(UUID studentId) {
        Student student = getStudentById(studentId);
        student.setProfileCompleted(true);
        return studentRepository.save(student);
    }

    public Student updateGpa(UUID id, BigDecimal gpaValue) {
        Student student = getStudentById(id);
        student.setGpa(gpaValue.doubleValue());
        return studentRepository.save(student);
    }
}
