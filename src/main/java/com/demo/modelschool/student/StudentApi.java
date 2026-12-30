package com.demo.modelschool.student;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface StudentApi {

    StudentInfo getStudent(Integer studentId);

    Map<Integer, StudentInfo> findStudentsByIds(Collection<Integer> studentIds);

    StudentInfo createStudent(String firstName, String middleName, String lastName);

    List<GuardianInfo> getGuardiansForStudent(Integer studentId);

    Set<Integer> findStudentIdsWithGuardian(Collection<Integer> studentIds);

    List<GuardianInfo> validateAndLinkGuardians(Integer studentId, List<LinkGuardianCommand> commands);

    void validateGuardianCommands(List<LinkGuardianCommand> commands);
}
