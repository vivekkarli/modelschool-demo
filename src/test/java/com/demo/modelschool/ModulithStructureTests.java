package com.demo.modelschool;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModulithStructureTests {

    @Test
    void verifiesStrictModularStructure() {
        ApplicationModules.of(ModelschoolDemoApplication.class).verify();
    }
}
