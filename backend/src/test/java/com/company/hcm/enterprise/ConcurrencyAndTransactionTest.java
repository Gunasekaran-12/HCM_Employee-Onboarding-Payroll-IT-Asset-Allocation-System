package com.company.hcm.enterprise;

import com.company.hcm.assets.dto.AssetDto;
import com.company.hcm.assets.entity.Asset;
import com.company.hcm.assets.repository.AssetAllocationRepository;
import com.company.hcm.assets.service.AssetService;
import com.company.hcm.common.exception.ConflictException;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.payroll.dto.PayrollDto;
import com.company.hcm.payroll.entity.PayrollRun;
import com.company.hcm.payroll.repository.PayrollRunRepository;
import com.company.hcm.payroll.service.PayrollService;
import com.company.hcm.security.principal.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:enterprise_isolation_db;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
class ConcurrencyAndTransactionTest {

    @Autowired private AssetService assetService;
    @Autowired private AssetAllocationRepository allocationRepository;
    @Autowired private EmployeeRepository employeeRepository;
    @Autowired private PayrollService payrollService;
    @Autowired private PayrollRunRepository payrollRunRepository;

    private UserPrincipal mockActor(String email, String role) {
        return new UserPrincipal(
                "actor-" + role,
                email,
                "N/A",
                "Test",
                "Actor",
                Set.of(role),
                true,
                false,
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );
    }

    @Test
    void concurrentAssetAllocationPermitsOnlyOneWinner() throws Exception {
        UserPrincipal itAdmin = mockActor("it.admin@company.com", "IT_ADMIN");
        String tag = "RACE-" + (System.nanoTime() % 100000);

        AssetDto.AssetResponse asset = assetService.createAsset(
                AssetDto.CreateAssetRequest.builder()
                        .assetTag(tag)
                        .serialNumber("SN-" + tag)
                        .name("Race Test MacBook")
                        .type("LAPTOP")
                        .manufacturer("Apple")
                        .model("M3")
                        .specifications("16GB")
                        .location("Lab")
                        .purchaseCost(new BigDecimal("140000.00"))
                        .condition("NEW")
                        .build(),
                itAdmin
        );

        List<Employee> employees = employeeRepository.findAll();
        assertThat(employees.size()).isGreaterThanOrEqualTo(2);
        String emp1 = employees.get(0).getId();
        String emp2 = employees.get(1).getId();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger conflicts = new AtomicInteger(0);

        Callable<Void> task1 = () -> {
            startGate.await(5, TimeUnit.SECONDS);
            try {
                assetService.allocateAsset(asset.getId(), new AssetDto.AllocateAssetRequest(asset.getId(), emp1, null, "Thread 1"), itAdmin);
                successes.incrementAndGet();
            } catch (Exception ex) {
                conflicts.incrementAndGet();
            }
            return null;
        };
        Callable<Void> task2 = () -> {
            startGate.await(5, TimeUnit.SECONDS);
            try {
                assetService.allocateAsset(asset.getId(), new AssetDto.AllocateAssetRequest(asset.getId(), emp2, null, "Thread 2"), itAdmin);
                successes.incrementAndGet();
            } catch (Exception ex) {
                conflicts.incrementAndGet();
            }
            return null;
        };

        Future<Void> f1 = pool.submit(task1);
        Future<Void> f2 = pool.submit(task2);
        startGate.countDown();
        f1.get(15, TimeUnit.SECONDS);
        f2.get(15, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(successes.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(1);

        long activeAllocations = allocationRepository.findByAssetIdOrderByCreatedAtDesc(asset.getId())
                .stream().filter(a -> "ACTIVE".equals(a.getStatus())).count();
        assertThat(activeAllocations).isEqualTo(1);
    }

    @Test
    void duplicatePayrollRunPeriodPreventedCleanly() {
        UserPrincipal financeAdmin = mockActor("finance.admin@company.com", "FINANCE_ADMIN");
        String uniquePeriod = "2029-0" + ((System.nanoTime() % 8) + 1);

        PayrollRun run = payrollService.createRun(
                new PayrollDto.CreatePayrollRunRequest(uniquePeriod, "Concurrency test period"),
                financeAdmin
        );
        assertThat(run.getId()).isNotBlank();

        // Attempting duplicate run for the exact same period must fail cleanly
        assertThatThrownBy(() -> payrollService.createRun(
                new PayrollDto.CreatePayrollRunRequest(uniquePeriod, "Duplicate period attempt"),
                financeAdmin
        )).isInstanceOf(ConflictException.class);

        PayrollRun processed = payrollService.processRun(run.getId(), financeAdmin);
        assertThat(processed.getStatus()).isEqualTo("PROCESSING");
        assertThat(payrollRunRepository.findAll().stream().filter(r -> uniquePeriod.equals(r.getPeriod())).count())
                .isEqualTo(1);
    }
}
