package com.demo.modelschool.student;

public record StudentInfo(
        Integer id,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phoneNumber
) {}
