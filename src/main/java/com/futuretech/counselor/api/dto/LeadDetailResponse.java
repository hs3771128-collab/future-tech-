package com.futuretech.counselor.api.dto;

import java.util.List;

public record LeadDetailResponse(
    LeadDTO lead,
    List<FollowUpDTO> followUps
) {}
