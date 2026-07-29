package com.futuretech.lms.api.dto;

import java.util.List;
import java.util.Map;

public record DateSheetResponse(
    List<Map<String, Object>> entries
) {}
