package com.demo.modelschool.student;

public record CreateGuardianCommand(
        String name,
        String email,
        String phoneNumber,
        String addressLine1,
        String addressLine2,
        String addressLine3,
        String district,
        String state,
        String pinCode
) {}
