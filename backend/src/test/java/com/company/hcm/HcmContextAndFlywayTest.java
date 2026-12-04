package com.company.hcm;

import com.company.hcm.auth.repository.RoleRepository;
import com.company.hcm.auth.repository.UserRepository;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.payroll.repository.PayrollRunRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class HcmContextAndFlywayTest {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private PayrollRunRepository payrollRunRepository;

    @Test
    void contextLoadsAndFlywaySchemaValidates() {
        assertThat(roleRepository.count()).isEqualTo(8);
        assertThat(userRepository.count()).isEqualTo(8);
        assertThat(employeeRepository.count()).isEqualTo(9);
        assertThat(payrollRunRepository.count()).isEqualTo(5);
    }
}
