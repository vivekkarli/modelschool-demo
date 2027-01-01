package com.demo.modelschool.student;

public record GuardianInfo(
        Integer id,
        String name,
        String email,
        String phoneNumber,
        String relationshipName
) {}
