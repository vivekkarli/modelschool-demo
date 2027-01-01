package com.demo.modelschool.student.internal.dto;

import com.demo.modelschool.student.internal.entity.Guardian;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Linked guardian response.")
public record GuardianResponse(
        Integer guardianId,
        String name,
        String email,
        String phoneNumber,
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
                guardian.getEmail(),
                guardian.getPhoneNumber(),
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
