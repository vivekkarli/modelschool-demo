package com.demo.modelschool.account.internal.service;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.account.internal.dto.LinkAccountRequest;
import com.demo.modelschool.account.internal.dto.VerifyAccountRequest;
import com.demo.modelschool.common.AccountContactInfo;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.student.StudentApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountLinkService {

    private final StudentApi studentApi;
    private final AcademicApi academicApi;

    public AccountContactInfo verify(VerifyAccountRequest request) {
        return switch (request.userType()) {
            case "STUDENT" -> studentApi.verifyStudentForSignup(request.email(), request.phoneNumber());
            case "GUARDIAN" -> studentApi.verifyGuardianForSignup(request.email(), request.phoneNumber());
            case "TEACHER" -> academicApi.verifyTeacherForSignup(request.email(), request.phoneNumber());
            default -> throw ApiException.unprocessable("INVALID_USER_TYPE",
                    "Unsupported userType '" + request.userType() + "'.");
        };
    }

    public void link(LinkAccountRequest request) {
        switch (request.userType()) {
            case "STUDENT" -> studentApi.linkStudentAccount(request.profileId(), request.userId());
            case "GUARDIAN" -> studentApi.linkGuardianAccount(request.profileId(), request.userId());
            case "TEACHER" -> academicApi.linkTeacherAccount(request.profileId(), request.userId());
            default -> throw ApiException.unprocessable("INVALID_USER_TYPE",
                    "Unsupported userType '" + request.userType() + "'.");
        }
    }
}
