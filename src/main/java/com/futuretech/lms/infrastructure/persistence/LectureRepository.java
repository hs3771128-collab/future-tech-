package com.futuretech.lms.infrastructure.persistence;

import com.futuretech.lms.domain.Lecture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface LectureRepository extends JpaRepository<Lecture, UUID> {
    List<Lecture> findByCourseAssignmentId(UUID courseAssignmentId);
    List<Lecture> findByCourseAssignmentIdAndActiveTrueOrderByWeekNumberAscLectureOrderAsc(UUID courseAssignmentId);
}
