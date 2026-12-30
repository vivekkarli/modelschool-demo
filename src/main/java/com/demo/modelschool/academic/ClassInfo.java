package com.demo.modelschool.academic;

public record ClassInfo(
        Integer id,
        String academicYear,
        Integer standardId,
        String standardName,
        String section,
        int capacity
) {}
