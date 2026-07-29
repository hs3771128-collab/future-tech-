package com.futuretech.lms.application;

import com.futuretech.lecturer.domain.CourseAssignment;
import com.futuretech.lecturer.infrastructure.persistence.CourseAssignmentRepository;
import com.futuretech.lms.domain.Lecture;
import com.futuretech.lms.infrastructure.persistence.LectureRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class LectureService {

    private static final Logger log = LoggerFactory.getLogger(LectureService.class);

    private final LectureRepository lectureRepository;
    private final CourseAssignmentRepository courseAssignmentRepository;

    public LectureService(LectureRepository lectureRepository,
                          CourseAssignmentRepository courseAssignmentRepository) {
        this.lectureRepository = lectureRepository;
        this.courseAssignmentRepository = courseAssignmentRepository;
    }

    public List<Lecture> getActiveLectures(UUID subjectId) {
        List<CourseAssignment> assignments = courseAssignmentRepository.findBySubjectId(subjectId);
        List<Lecture> allLectures = new ArrayList<>();
        for (CourseAssignment ca : assignments) {
            if (ca.isActive()) {
                allLectures.addAll(
                    lectureRepository.findByCourseAssignmentIdAndActiveTrueOrderByWeekNumberAscLectureOrderAsc(ca.getId())
                );
            }
        }
        allLectures.sort(Comparator.comparingInt(Lecture::getWeekNumber).thenComparingInt(Lecture::getLectureOrder));
        return allLectures;
    }

    public Lecture createLecture(UUID courseAssignmentId, String title, String description,
                                  String videoUrl, String attachmentUrl, int weekNumber, int lectureOrder) {
        log.info("Adding lecture '{}' to courseAssignment {} week {}", title, courseAssignmentId, weekNumber);
        Lecture lecture = Lecture.builder()
                .courseAssignmentId(courseAssignmentId)
                .title(title)
                .description(description)
                .videoUrl(videoUrl)
                .attachmentUrl(attachmentUrl)
                .weekNumber(weekNumber)
                .lectureOrder(lectureOrder)
                .active(true)
                .build();
        return lectureRepository.save(lecture);
    }

    public void deactivateLecture(UUID lectureId) {
        log.info("Deactivating lecture {}", lectureId);
        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new IllegalArgumentException("Lecture not found: " + lectureId));
        lecture.setActive(false);
        lectureRepository.save(lecture);
    }

    public void updateLecture(UUID lectureId, String title, String description,
                               String videoUrl, String attachmentUrl, int weekNumber, int lectureOrder) {
        log.info("Updating lecture {} with title '{}'", lectureId, title);
        Lecture lecture = lectureRepository.findById(lectureId)
                .orElseThrow(() -> new IllegalArgumentException("Lecture not found: " + lectureId));
        lecture.setTitle(title);
        lecture.setDescription(description);
        if (videoUrl != null) lecture.setVideoUrl(videoUrl);
        if (attachmentUrl != null) lecture.setAttachmentUrl(attachmentUrl);
        lecture.setWeekNumber(weekNumber);
        lecture.setLectureOrder(lectureOrder);
        lectureRepository.save(lecture);
    }

    public List<Lecture> getLecturesByCourseAssignment(UUID courseAssignmentId) {
        return lectureRepository.findByCourseAssignmentIdAndActiveTrueOrderByWeekNumberAscLectureOrderAsc(courseAssignmentId);
    }
}
