package com.futuretech.counselor.application.mapper;

import com.futuretech.counselor.api.dto.FollowUpDTO;
import com.futuretech.counselor.api.dto.LeadDTO;
import com.futuretech.counselor.api.dto.TargetDTO;
import com.futuretech.counselor.domain.FollowUp;
import com.futuretech.counselor.domain.Target;
import com.futuretech.generator.domain.Lead;

public final class CounselorMapper {

    private CounselorMapper() {}

    public static LeadDTO toLeadDTO(Lead lead) {
        return new LeadDTO(
                lead.getId().toString(),
                lead.getStudentName(),
                lead.getPhone(),
                lead.getEmail(),
                lead.getCity(),
                lead.getInterestedProgram(),
                lead.getSource() != null ? lead.getSource().name() : null,
                lead.getStatus() != null ? lead.getStatus().name() : null,
                lead.getAssignedTo() != null ? lead.getAssignedTo().getUsername() : null,
                lead.getRegion() != null ? lead.getRegion().getRegionName() : null,
                lead.getCreatedAt() != null ? lead.getCreatedAt().toString() : null
        );
    }

    public static FollowUpDTO toFollowUpDTO(FollowUp f) {
        return new FollowUpDTO(
                f.getId().toString(),
                f.getLead().getId().toString(),
                f.getLead().getStudentName(),
                f.getFollowUpType().name(),
                f.getNotes(),
                f.getOutcome(),
                f.getNextFollowUpDate() != null ? f.getNextFollowUpDate().toString() : null,
                f.getCreatedAt() != null ? f.getCreatedAt().toString() : null
        );
    }

    public static TargetDTO toTargetDTO(Target t) {
        return new TargetDTO(
                t.getId().toString(),
                t.getTargetType().name(),
                t.getTargetCount(),
                t.getAchievedCount(),
                t.getMonth()
        );
    }
}
