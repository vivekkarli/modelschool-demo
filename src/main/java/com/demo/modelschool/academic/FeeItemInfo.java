package com.demo.modelschool.academic;

import java.math.BigDecimal;

public record FeeItemInfo(
        Integer id,
        String name,
        String academicYear,
        BigDecimal amount
) {}
