package com.futuretech.shared.api.dto;

import java.util.List;

public record PromotionSummaryResponse(
    int total,
    int promoted,
    int failed,
    List<PromotionResultResponse> results
) {}
