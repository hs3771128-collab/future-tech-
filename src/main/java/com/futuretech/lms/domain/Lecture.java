package com.futuretech.lms.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "lectures")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Lecture {
    
    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;
    
    @Column(name = "course_assignment_id", nullable = false)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID courseAssignmentId;
    
    @Column(nullable = false)
    private String title;
    
    @Lob
    private String description;
    
    @Column(name = "video_url")
    private String videoUrl;
    
    @Column(name = "attachment_url")
    private String attachmentUrl;
    
    @Column(name = "week_number", nullable = false)
    private int weekNumber;
    
    @Column(name = "lecture_order", nullable = false)
    private int lectureOrder;
    
    @Column(nullable = false)
    private boolean active = true;
    
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public String getEmbedUrl() {
        if (videoUrl == null || videoUrl.isEmpty()) return null;
        if (videoUrl.contains("youtube.com/embed/")) return videoUrl;
        if (videoUrl.contains("youtube.com/watch?v=")) {
            String id = videoUrl.substring(videoUrl.indexOf("v=") + 2);
            int amp = id.indexOf('&');
            if (amp != -1) id = id.substring(0, amp);
            return "https://www.youtube.com/embed/" + id;
        }
        if (videoUrl.contains("youtu.be/")) {
            String id = videoUrl.substring(videoUrl.indexOf("youtu.be/") + 9);
            int q = id.indexOf('?');
            if (q != -1) id = id.substring(0, q);
            return "https://www.youtube.com/embed/" + id;
        }
        return videoUrl;
    }
    
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
