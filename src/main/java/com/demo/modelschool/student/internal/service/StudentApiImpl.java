package com.demo.modelschool.student.internal.service;

import com.demo.modelschool.academic.AcademicApi;
import com.demo.modelschool.common.ApiException;
import com.demo.modelschool.student.CreateGuardianCommand;
import com.demo.modelschool.student.GuardianInfo;
import com.demo.modelschool.student.LinkGuardianCommand;
import com.demo.modelschool.student.StudentApi;
import com.demo.modelschool.student.StudentInfo;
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

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
class StudentApiImpl implements StudentApi {

    private final StudentRepository studentRepository;
    private final GuardianRepository guardianRepository;
    private final StudentGuardianRepository studentGuardianRepository;
    private final AcademicApi academicApi;

    @Override
    @Transactional(readOnly = true)
    public StudentInfo getStudent(Integer studentId) {
        Student s = studentRepository.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND",
                        "Student id=" + studentId + " does not exist."));
        return toStudentInfo(s);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, StudentInfo> findStudentsByIds(Collection<Integer> studentIds) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        return studentRepository.findAllById(studentIds).stream()
                .collect(Collectors.toMap(Student::getId, this::toStudentInfo));
    }

    @Override
    @Transactional
    public StudentInfo createStudent(String firstName, String middleName, String lastName) {
        Student student = new Student();
        student.setFirstName(firstName.trim());
        student.setMiddleName(trimToNull(middleName));
        student.setLastName(trimToNull(lastName));
        student = studentRepository.save(student);
        return toStudentInfo(student);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GuardianInfo> getGuardiansForStudent(Integer studentId) {
        return studentGuardianRepository.findByStudentIdWithDetails(studentId).stream()
                .map(sg -> new GuardianInfo(
                        sg.getGuardian().getId(),
                        sg.getGuardian().getName(),
                        sg.getGuardian().getContactNumber(),
                        sg.getRelationshipName()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Integer> findStudentIdsWithGuardian(Collection<Integer> studentIds) {
        if (studentIds.isEmpty()) {
            return Set.of();
        }
        return studentGuardianRepository.findStudentIdsWithGuardian(studentIds);
    }

    @Override
    @Transactional(readOnly = true)
    public void validateGuardianCommands(List<LinkGuardianCommand> commands) {
        resolveGuardians(commands);
    }

    @Override
    @Transactional
    public List<GuardianInfo> validateAndLinkGuardians(Integer studentId, List<LinkGuardianCommand> commands) {
        if (commands == null || commands.isEmpty()) {
            return List.of();
        }
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND",
                        "Student id=" + studentId + " does not exist."));

        List<ResolvedGuardian> resolved = resolveGuardians(commands);
        List<GuardianInfo> linked = new ArrayList<>(resolved.size());
        Set<Integer> linkedIds = new LinkedHashSet<>();

        for (ResolvedGuardian rg : resolved) {
            Guardian guardian = rg.guardian();
            if (guardian.getId() == null) {
                guardian = guardianRepository.save(guardian);
            }
            if (!linkedIds.add(guardian.getId())) {
                throw ApiException.conflict("DUPLICATE_GUARDIAN_LINK",
                        "Guardian id=" + guardian.getId() + " is specified more than once for this student.");
            }
            StudentGuardian link = new StudentGuardian();
            link.setId(new StudentGuardianId(student.getId(), guardian.getId()));
            link.setStudent(student);
            link.setGuardian(guardian);
            link.setRelationshipName(rg.relationshipName());
            studentGuardianRepository.save(link);

            linked.add(new GuardianInfo(
                    guardian.getId(),
                    guardian.getName(),
                    guardian.getContactNumber(),
                    rg.relationshipName()
            ));
        }
        return linked;
    }

    private List<ResolvedGuardian> resolveGuardians(List<LinkGuardianCommand> commands) {
        if (commands == null || commands.isEmpty()) {
            return List.of();
        }
        List<ResolvedGuardian> resolved = new ArrayList<>(commands.size());
        Set<String> newKeys = new LinkedHashSet<>();

        for (LinkGuardianCommand cmd : commands) {
            String relName = academicApi.requireRelationshipExists(cmd.relationshipName());
            Guardian guardian;
            if (cmd.guardianId() != null) {
                guardian = guardianRepository.findById(cmd.guardianId())
                        .orElseThrow(() -> ApiException.notFound("GUARDIAN_NOT_FOUND",
                                "Guardian id=" + cmd.guardianId() + " does not exist."));
            } else {
                CreateGuardianCommand ng = cmd.newGuardian();
                String name = ng.name().trim();
                String contact = ng.contactNumber().trim();
                String key = name.toLowerCase(Locale.ROOT) + "|" + contact;
                if (!newKeys.add(key)) {
                    throw ApiException.conflict("DUPLICATE_GUARDIAN_IN_REQUEST",
                            "Guardian '" + name + "' (" + contact + ") is listed more than once in the request.");
                }
                Optional<Guardian> existing = guardianRepository.findByNameAndContactNumber(name, contact);
                if (existing.isPresent()) {
                    throw ApiException.conflict("GUARDIAN_ALREADY_EXISTS",
                            "Guardian '" + name + "' (" + contact + ") already exists with id="
                                    + existing.get().getId() + ". Pass guardianId to link the existing record.");
                }
                guardian = new Guardian();
                guardian.setName(name);
                guardian.setContactNumber(contact);
                guardian.setAddressLine1(ng.addressLine1().trim());
                guardian.setAddressLine2(trimToNull(ng.addressLine2()));
                guardian.setAddressLine3(trimToNull(ng.addressLine3()));
                guardian.setDistrict(ng.district().trim());
                guardian.setState(ng.state().trim());
                guardian.setPinCode(ng.pinCode().trim());
            }
            resolved.add(new ResolvedGuardian(guardian, relName));
        }
        return resolved;
    }

    private StudentInfo toStudentInfo(Student s) {
        return new StudentInfo(s.getId(), s.getFirstName(), s.getMiddleName(), s.getLastName());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record ResolvedGuardian(Guardian guardian, String relationshipName) {}
}
