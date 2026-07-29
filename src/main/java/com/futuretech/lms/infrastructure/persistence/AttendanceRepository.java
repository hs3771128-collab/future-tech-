package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {

    Optional<Attendance> findByLectureIdAndStudentId(UUID lectureId, UUID studentId);

    List<Attendance> findByLectureId(UUID lectureId);

    List<Attendance> findByStudentId(UUID studentId);

    List<Attendance> findByLectureIdIn(List<UUID> lectureIds);

    List<Attendance> findByMarkedBy(UUID lecturerId);

    long countByLectureIdInAndStudentIdAndStatusIn(List<UUID> lectureIds, UUID studentId, List<String> statuses);

    long countByLectureIdIn(List<UUID> lectureIds);
}
