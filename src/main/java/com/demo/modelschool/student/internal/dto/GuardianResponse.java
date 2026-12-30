package com.demo.modelschool.student.internal.dto;

import com.demo.modelschool.student.internal.entity.*;
import com.demo.modelschool.student.internal.repository.*;
import com.demo.modelschool.student.internal.dto.*;
import com.demo.modelschool.student.internal.service.*;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Linked guardian response.")
public record GuardianResponse(
        Integer guardianId,
        String name,
        String contactNumber,
        String relationshipName,
        String addressLine1,
        String addressLine2,
        String addressLine3,
        String district,
        String state,
        String pinCode
) {
    public static GuardianResponse from(Guardian guardian, String relationshipName) {
        return new GuardianResponse(
                guardian.getId(),
                guardian.getName(),
                guardian.getContactNumber(),
                relationshipName,
                guardian.getAddressLine1(),
                guardian.getAddressLine2(),
                guardian.getAddressLine3(),
                guardian.getDistrict(),
                guardian.getState(),
                guardian.getPinCode()
        );
    }
}
