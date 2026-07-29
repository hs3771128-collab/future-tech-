package com.futuretech.lms.application;

import com.futuretech.academics.application.AcademicsService;
import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lms.domain.Attendance;
import com.futuretech.lms.domain.Lecture;
import com.futuretech.lms.infrastructure.persistence.AttendanceRepository;
import com.futuretech.lms.infrastructure.persistence.LectureRepository;
import com.futuretech.student.domain.Student;
import com.futuretech.student.infrastructure.persistence.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class AttendanceService {

    private static final double ELIGIBILITY_THRESHOLD = 75.0;

    private final AttendanceRepository attendanceRepository;
    private final LectureRepository lectureRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;
    private final AcademicsService academicsService;
    private final StudentRepository studentRepository;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             LectureRepository lectureRepository,
                             CourseAssignmentRepository courseAssignmentRepository,
                             AcademicsService academicsService,
                             StudentRepository studentRepository) {
        this.attendanceRepository = attendanceRepository;
        this.lectureRepository = lectureRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
        this.academicsService = academicsService;
        this.studentRepository = studentRepository;
    }

    public Attendance markAttendance(UUID lectureId, UUID studentId, UUID markedBy, String status, String notes) {
        Attendance record = attendanceRepository.findByLectureIdAndStudentId(lectureId, studentId)
                .orElse(Attendance.builder()
                        .lectureId(lectureId)
                        .studentId(studentId)
                        .build());

        record.setStatus(status);
        record.setMarkedBy(markedBy);
        record.setMarkedAt(LocalDateTime.now());
        if (notes != null) {
            record.setNotes(notes);
        }

        return attendanceRepository.save(record);
    }

    public void markBulkAttendance(UUID lectureId, UUID markedBy, Map<UUID, String> studentStatuses) {
        studentStatuses.forEach((studentId, status) ->
                markAttendance(lectureId, studentId, markedBy, status, null));
    }

    public List<Attendance> getAttendanceForLecture(UUID lectureId) {
        return attendanceRepository.findByLectureId(lectureId);
    }

    public List<Attendance> getAttendanceForStudent(UUID studentId) {
        return attendanceRepository.findByStudentId(studentId);
    }

    public Map<String, Object> getStudentAttendanceSummary(UUID studentId, UUID courseAssignmentId) {
        List<Lecture> lectures = lectureRepository.findByCourseAssignmentIdAndActiveTrueOrderByWeekNumberAscLectureOrderAsc(courseAssignmentId);
        if (lectures.isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("percentage", 100.0);
            result.put("present", 0);
            result.put("total", 0);
            result.put("eligible", true);
            return result;
        }

        List<UUID> lectureIds = lectures.stream().map(Lecture::getId).collect(Collectors.toList());
        long total = lectureIds.size();
        List<String> countedStatuses = Arrays.asList("PRESENT", "LATE", "EXCUSED");
        long present = attendanceRepository.countByLectureIdInAndStudentIdAndStatusIn(lectureIds, studentId, countedStatuses);
        double percentage = (total > 0) ? (present * 100.0 / total) : 100.0;

        Map<String, Object> result = new HashMap<>();
        result.put("percentage", Math.round(percentage * 100.0) / 100.0);
        result.put("present", present);
        result.put("total", total);
        result.put("eligible", percentage >= ELIGIBILITY_THRESHOLD);
        return result;
    }

    public double getAttendancePercentage(UUID studentId, UUID courseAssignmentId) {
        Map<String, Object> summary = getStudentAttendanceSummary(studentId, courseAssignmentId);
        return (double) summary.get("percentage");
    }

    public boolean isEligibleForExam(UUID studentId, UUID courseAssignmentId) {
        return getAttendancePercentage(studentId, courseAssignmentId) >= ELIGIBILITY_THRESHOLD;
    }

    public UUID resolveCourseAssignmentIdFromExam(UUID examId) {
        return null;
    }

    public Map<String, Object> processHeartbeat(UUID lectureId, UUID studentId, Void unused) {
        Attendance attendance = markAttendance(lectureId, studentId, studentId, "PRESENT", null);
        Map<String, Object> result = new HashMap<>();
        result.put("recorded", true);
        result.put("attendanceId", attendance.getId());
        return result;
    }

    public boolean isAttendanceRecorded(UUID lectureId, UUID studentId) {
        return attendanceRepository.findByLectureIdAndStudentId(lectureId, studentId).isPresent();
    }

    public Map<String, Object> getLecturerAttendanceGrid(UUID courseAssignmentId) {
        List<Lecture> lectures = lectureRepository.findByCourseAssignmentIdAndActiveTrueOrderByWeekNumberAscLectureOrderAsc(courseAssignmentId);
        CourseAssignment ca = courseAssignmentRepository.findById(courseAssignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Course assignment not found"));

        List<UUID> studentIds = academicsService.getEnrolledStudentIdsBySubjectId(ca.getSubjectId());
        List<Student> students = studentRepository.findAllById(studentIds);

        List<UUID> lectureIds = lectures.stream().map(Lecture::getId).collect(Collectors.toList());
        List<Attendance> allAttendance = lectureIds.isEmpty()
                ? Collections.emptyList()
                : attendanceRepository.findByLectureIdIn(lectureIds);

        Map<String, Attendance> attendanceMap = new HashMap<>();
        for (Attendance a : allAttendance) {
            attendanceMap.put(a.getLectureId() + "-" + a.getStudentId(), a);
        }

        List<Map<String, Object>> studentRows = new ArrayList<>();
        for (Student student : students) {
            Map<String, Object> row = new HashMap<>();
            row.put("studentId", student.getId());
            row.put("studentName", student.getName());

            List<Map<String, Object>> lectureStatuses = new ArrayList<>();
            for (Lecture lecture : lectures) {
                Map<String, Object> cell = new HashMap<>();
                cell.put("lectureId", lecture.getId());
                cell.put("lectureTitle", lecture.getTitle());
                cell.put("weekNumber", lecture.getWeekNumber());
                Attendance att = attendanceMap.get(lecture.getId() + "-" + student.getId());
                cell.put("status", att != null ? att.getStatus() : "UNMARKED");
                cell.put("attendanceId", att != null ? att.getId() : null);
                lectureStatuses.add(cell);
            }
            row.put("lectures", lectureStatuses);

            long present = allAttendance.stream()
                    .filter(a -> a.getStudentId().equals(student.getId())
                            && ( "PRESENT".equals(a.getStatus()) || "LATE".equals(a.getStatus()) || "EXCUSED".equals(a.getStatus()) ))
                    .count();
            long total = lectures.size();
            double pct = total > 0 ? (present * 100.0 / total) : 100.0;
            row.put("presentCount", present);
            row.put("totalCount", total);
            row.put("percentage", Math.round(pct * 100.0) / 100.0);
            row.put("eligible", pct >= ELIGIBILITY_THRESHOLD);

            studentRows.add(row);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("lectures", lectures);
        result.put("students", studentRows);
        result.put("lectureCount", lectures.size());
        result.put("studentCount", students.size());
        return result;
    }
}
