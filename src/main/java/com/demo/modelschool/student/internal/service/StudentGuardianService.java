package com.demo.modelschool.student.internal.service;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.common.ContactNormalizer;
import com.demo.modelschool.student.internal.dto.AddGuardianRequest;
import com.demo.modelschool.student.internal.dto.AddGuardianRequest.NewGuardianDetails;
import com.demo.modelschool.student.internal.dto.GuardianResponse;
import com.demo.modelschool.student.internal.dto.UpdateGuardianRelationshipRequest;
import com.demo.modelschool.student.internal.entity.Guardian;
import com.demo.modelschool.student.internal.entity.Student;
import com.demo.modelschool.student.internal.entity.StudentGuardian;
import com.demo.modelschool.student.internal.entity.StudentGuardianId;
import com.demo.modelschool.student.internal.repository.GuardianRepository;
import com.demo.modelschool.student.internal.repository.StudentGuardianRepository;
import com.demo.modelschool.student.internal.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class StudentGuardianService {

    private final StudentRepository studentRepository;
    private final GuardianRepository guardianRepository;
    private final StudentGuardianRepository studentGuardianRepository;
    private final AcademicApi academicApi;

    @Transactional
    public GuardianResponse addGuardian(Integer studentId, AddGuardianRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND",
                        "Student id=" + studentId + " does not exist."));

        String relationshipName = academicApi.requireRelationshipExists(request.relationshipName());

        Guardian guardian;
        if (request.guardianId() != null) {
            guardian = guardianRepository.findById(request.guardianId())
                    .orElseThrow(() -> ApiException.notFound("GUARDIAN_NOT_FOUND",
                            "Guardian id=" + request.guardianId() + " does not exist."));
        } else {
            NewGuardianDetails ng = request.newGuardian();
            String name = ng.name().trim();
            String phone = ContactNormalizer.normalizePhone(ng.phoneNumber());
            String email = ContactNormalizer.normalizeEmail(ng.email());

            Optional<Guardian> existingByPhone = guardianRepository.findByPhoneNumber(phone);
            if (existingByPhone.isPresent()) {
                throw ApiException.conflict("GUARDIAN_ALREADY_EXISTS",
                        "Guardian with phoneNumber '" + phone + "' already exists with id="
                                + existingByPhone.get().getId() + ". Pass guardianId to link the existing record.");
            }
            if (email != null) {
                Optional<Guardian> existingByEmail = guardianRepository.findByEmail(email);
                if (existingByEmail.isPresent()) {
                    throw ApiException.conflict("GUARDIAN_ALREADY_EXISTS",
                            "Guardian with email '" + email + "' already exists with id="
                                    + existingByEmail.get().getId() + ". Pass guardianId to link the existing record.");
                }
            }
            guardian = new Guardian();
            guardian.setName(name);
            guardian.setEmail(email);
            guardian.setPhoneNumber(phone);
            guardian.setAddressLine1(ng.addressLine1().trim());
            guardian.setAddressLine2(trimToNull(ng.addressLine2()));
            guardian.setAddressLine3(trimToNull(ng.addressLine3()));
            guardian.setDistrict(ng.district().trim());
            guardian.setState(ng.state().trim());
            guardian.setPinCode(ng.pinCode().trim());
            guardian = guardianRepository.save(guardian);
        }

        StudentGuardianId linkId = new StudentGuardianId(studentId, guardian.getId());
        if (studentGuardianRepository.existsById(linkId)) {
            throw ApiException.conflict("GUARDIAN_ALREADY_LINKED",
                    "Guardian id=" + guardian.getId() + " is already linked to student id=" + studentId + ".");
        }

        StudentGuardian link = new StudentGuardian();
        link.setId(linkId);
        link.setStudent(student);
        link.setGuardian(guardian);
        link.setRelationshipName(relationshipName);
        studentGuardianRepository.save(link);

        return GuardianResponse.from(guardian, relationshipName);
    }

    @Transactional
    public GuardianResponse updateRelationship(
            Integer studentId,
            Integer guardianId,
            UpdateGuardianRelationshipRequest request
    ) {
        StudentGuardianId linkId = new StudentGuardianId(studentId, guardianId);
        StudentGuardian link = studentGuardianRepository.findById(linkId)
                .orElseThrow(() -> ApiException.notFound("GUARDIAN_LINK_NOT_FOUND",
                        "Guardian id=" + guardianId + " is not linked to student id=" + studentId + "."));

        String relationshipName = academicApi.requireRelationshipExists(request.relationshipName());
        link.setRelationshipName(relationshipName);
        studentGuardianRepository.saveAndFlush(link);

        Guardian guardian = guardianRepository.findById(guardianId)
                .orElseThrow(() -> ApiException.notFound("GUARDIAN_NOT_FOUND",
                        "Guardian id=" + guardianId + " does not exist."));
        return GuardianResponse.from(guardian, relationshipName);
    }

    @Transactional
    public void unlinkGuardian(Integer studentId, Integer guardianId) {
        StudentGuardianId linkId = new StudentGuardianId(studentId, guardianId);
        if (!studentGuardianRepository.existsById(linkId)) {
            throw ApiException.notFound("GUARDIAN_LINK_NOT_FOUND",
                    "Guardian id=" + guardianId + " is not linked to student id=" + studentId + ".");
        }
        studentGuardianRepository.deleteById(linkId);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
