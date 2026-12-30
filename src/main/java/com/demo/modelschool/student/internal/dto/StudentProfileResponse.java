package com.demo.modelschool.student.internal.dto;

import com.demo.modelschool.student.internal.entity.*;
import com.demo.modelschool.student.internal.repository.*;
import com.demo.modelschool.student.internal.dto.*;
import com.demo.modelschool.student.internal.service.*;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Basic student profile response.")
public record StudentProfileResponse(
        Integer id,
        String firstName,
        String middleName,
        String lastName,
        String createdBy,
        LocalDateTime createdOn,
        String updatedBy,
        LocalDateTime updatedOn
) {
    public static StudentProfileResponse from(Student student) {
        return new StudentProfileResponse(
                student.getId(),
                student.getFirstName(),
                student.getMiddleName(),
                student.getLastName(),
                student.getCreatedBy(),
                student.getCreatedOn(),
                student.getUpdatedBy(),
                student.getUpdatedOn()
        );
    }
}
