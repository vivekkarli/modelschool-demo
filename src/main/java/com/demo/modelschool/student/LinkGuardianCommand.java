package com.demo.modelschool.student;

public record LinkGuardianCommand(
        Integer guardianId,
        CreateGuardianCommand newGuardian,
        String relationshipName
) {}
