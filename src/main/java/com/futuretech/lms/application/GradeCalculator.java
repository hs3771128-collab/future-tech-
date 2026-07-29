package com.futuretech.lms.application;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class GradeCalculator {

    public static final BigDecimal QUIZ_WEIGHT = new BigDecimal("0.10");
    public static final BigDecimal ASSIGNMENT_WEIGHT = new BigDecimal("0.20");
    public static final BigDecimal MID_WEIGHT = new BigDecimal("0.30");
    public static final BigDecimal FINAL_WEIGHT = new BigDecimal("0.40");

    private GradeCalculator() {}

    public static String computeLetterGrade(BigDecimal percentage) {
        double p = percentage.doubleValue();
        if (p >= 94) return "A";
        if (p >= 87) return "A-";
        if (p >= 80) return "B+";
        if (p >= 74) return "B";
        if (p >= 68) return "B-";
        if (p >= 62) return "C+";
        if (p >= 56) return "C";
        if (p >= 50) return "C-";
        return "F";
    }

    public static BigDecimal computeGpaPoints(BigDecimal percentage) {
        double p = percentage.doubleValue();
        if (p >= 94) return new BigDecimal("4.0");
        if (p >= 87) return new BigDecimal("3.7");
        if (p >= 80) return new BigDecimal("3.3");
        if (p >= 74) return new BigDecimal("3.0");
        if (p >= 68) return new BigDecimal("2.7");
        if (p >= 62) return new BigDecimal("2.3");
        if (p >= 56) return new BigDecimal("2.0");
        if (p >= 50) return new BigDecimal("1.7");
        return BigDecimal.ZERO;
    }

    public static BigDecimal computePercentage(BigDecimal obtained, BigDecimal max) {
        if (max == null || max.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return obtained.multiply(BigDecimal.valueOf(100))
                .divide(max, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal computeWeightedTotal(
            BigDecimal quizPct, BigDecimal assignPct, BigDecimal midPct, BigDecimal finalPct) {
        BigDecimal total = BigDecimal.ZERO;
        total = total.add(quizPct != null ? quizPct.multiply(QUIZ_WEIGHT) : BigDecimal.ZERO);
        total = total.add(assignPct != null ? assignPct.multiply(ASSIGNMENT_WEIGHT) : BigDecimal.ZERO);
        total = total.add(midPct != null ? midPct.multiply(MID_WEIGHT) : BigDecimal.ZERO);
        total = total.add(finalPct != null ? finalPct.multiply(FINAL_WEIGHT) : BigDecimal.ZERO);
        return total.setScale(2, RoundingMode.HALF_UP);
    }
}
