package com.company.hcm.init;

import com.company.hcm.approvals.entity.ApprovalHistory;
import com.company.hcm.approvals.entity.ApprovalRequest;
import com.company.hcm.approvals.repository.ApprovalHistoryRepository;
import com.company.hcm.approvals.repository.ApprovalRequestRepository;
import com.company.hcm.assets.entity.Asset;
import com.company.hcm.assets.entity.AssetAllocation;
import com.company.hcm.assets.entity.AssetCategory;
import com.company.hcm.assets.entity.AssetMaintenance;
import com.company.hcm.assets.repository.AssetAllocationRepository;
import com.company.hcm.assets.repository.AssetCategoryRepository;
import com.company.hcm.assets.repository.AssetMaintenanceRepository;
import com.company.hcm.assets.repository.AssetRepository;
import com.company.hcm.audit.entity.AuditLog;
import com.company.hcm.audit.repository.AuditLogRepository;
import com.company.hcm.audit.service.AuditService;
import com.company.hcm.auth.entity.Role;
import com.company.hcm.auth.entity.User;
import com.company.hcm.auth.repository.RoleRepository;
import com.company.hcm.auth.repository.UserRepository;
import com.company.hcm.department.entity.Department;
import com.company.hcm.department.entity.Designation;
import com.company.hcm.department.repository.DepartmentRepository;
import com.company.hcm.department.repository.DesignationRepository;
import com.company.hcm.employee.entity.Employee;
import com.company.hcm.employee.entity.EmployeeTransfer;
import com.company.hcm.employee.repository.EmployeeRepository;
import com.company.hcm.employee.repository.EmployeeTransferRepository;
import com.company.hcm.integration.service.DomainEventService;
import com.company.hcm.intelligence.entity.*;
import com.company.hcm.intelligence.repository.*;
import com.company.hcm.intelligence.service.AssetIntelligenceService;
import com.company.hcm.lifecycle.entity.LifecycleTaskDependency;
import com.company.hcm.lifecycle.repository.LifecycleTaskDependencyRepository;
import com.company.hcm.lifecycle.service.LifecycleControlTowerService;
import com.company.hcm.notifications.entity.Notification;
import com.company.hcm.notifications.repository.NotificationRepository;
import com.company.hcm.onboarding.entity.OnboardingRecord;
import com.company.hcm.onboarding.entity.OnboardingTask;
import com.company.hcm.onboarding.repository.OnboardingRecordRepository;
import com.company.hcm.onboarding.repository.OnboardingTaskRepository;
import com.company.hcm.payroll.dto.PayrollDto;
import com.company.hcm.payroll.entity.*;
import com.company.hcm.payroll.repository.*;
import com.company.hcm.payroll.service.PayrollCalculatorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Component
@Profile({"dev", "test"})
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final EmployeeRepository employeeRepository;
    private final AssetCategoryRepository assetCategoryRepository;
    private final AssetRepository assetRepository;
    private final AssetAllocationRepository assetAllocationRepository;
    private final AssetMaintenanceRepository assetMaintenanceRepository;
    private final OnboardingRecordRepository onboardingRecordRepository;
    private final SalaryStructureRepository salaryStructureRepository;
    private final EmployeeSalaryHistoryRepository salaryHistoryRepository;
    private final PayrollRunRepository payrollRunRepository;
    private final PayslipRepository payslipRepository;
    private final PayrollEarningRepository earningRepository;
    private final PayrollDeductionRepository deductionRepository;
    private final PayrollCalculatorService calculatorService;
    private final ApprovalRequestRepository approvalRequestRepository;
    private final ApprovalHistoryRepository approvalHistoryRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;
    private final OnboardingTaskRepository onboardingTaskRepository;
    private final LifecycleTaskDependencyRepository dependencyRepository;
    private final LifecycleControlTowerService lifecycleControlTowerService;
    private final EmployeeTransferRepository transferRepository;
    private final PayrollVarianceAlertRepository varianceAlertRepository;
    private final PayrollSimulationRepository simulationRepository;
    private final SkillCatalogRepository skillCatalogRepository;
    private final EmployeeSkillRepository employeeSkillRepository;
    private final EmployeeCertificationRepository certificationRepository;
    private final InternalOpportunityRepository opportunityRepository;
    private final OpportunityRequiredSkillRepository oppSkillRepository;
    private final AssetIntelligenceService assetIntelligenceService;
    private final DomainEventService domainEventService;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() == 0) {
            log.info("Seeding synthetic Enterprise HCM demonstration dataset (dev/test)...");
            seedUsers();
            seedEmployees();
            seedSalaryHistories();
            seedAssets();
            seedOnboarding();
            seedPayroll();
            seedApprovals();
            seedNotifications();
            seedAuditLogs();
            log.info("Base Enterprise HCM demonstration seeding completed.");
        }

        if (opportunityRepository.count() == 0) {
            seedEnterpriseIntelligenceData();
        }
    }

    private void seedUsers() {
        String encoded = passwordEncoder.encode("Password@123");

        createDemoUser("superadmin@company.com", encoded, "Arun", "Kumar", "+91 90000 00001", "SUPER_ADMIN");
        createDemoUser("hr.admin@company.com", encoded, "Priya", "Patel", "+91 90000 00002", "HR_ADMIN");
        createDemoUser("hr.manager@company.com", encoded, "Kavya", "Menon", "+91 90000 00003", "HR_MANAGER");
        createDemoUser("finance.admin@company.com", encoded, "Amit", "Verma", "+91 90000 00004", "FINANCE_ADMIN");
        createDemoUser("finance.manager@company.com", encoded, "Ritu", "Bhatia", "+91 90000 00005", "FINANCE_MANAGER");
        createDemoUser("it.admin@company.com", encoded, "Ananya", "Iyer", "+91 90000 00006", "IT_ADMIN");
        createDemoUser("it.support@company.com", encoded, "Karan", "Mehta", "+91 90000 00007", "IT_SUPPORT");
        createDemoUser("employee@company.com", encoded, "Vikram", "Malhotra", "+91 90000 00008", "EMPLOYEE");
    }

    private void createDemoUser(String email, String hash, String first, String last, String phone, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = User.builder()
                .email(email)
                .passwordHash(hash)
                .firstName(first)
                .lastName(last)
                .phone(phone)
                .active(true)
                .accountLocked(false)
                .roles(Set.of(role))
                .build();
        userRepository.save(user);
    }

    private void seedEmployees() {
        Department exec = departmentRepository.findByCodeIgnoreCase("EXEC").orElseThrow();
        Department eng = departmentRepository.findByCodeIgnoreCase("ENG").orElseThrow();
        Department prod = departmentRepository.findByCodeIgnoreCase("PROD").orElseThrow();
        Department hr = departmentRepository.findByCodeIgnoreCase("HR").orElseThrow();
        Department fin = departmentRepository.findByCodeIgnoreCase("FIN").orElseThrow();
        Department it = departmentRepository.findByCodeIgnoreCase("IT").orElseThrow();
        Department ops = departmentRepository.findByCodeIgnoreCase("OPS").orElseThrow();

        Designation vp = designationRepository.findByCodeIgnoreCase("VP-HCM").orElseThrow();
        Designation arch = designationRepository.findByCodeIgnoreCase("PRIN-ARCH").orElseThrow();
        Designation srSwe = designationRepository.findByCodeIgnoreCase("SR-SWE").orElseThrow();
        Designation fsSwe = designationRepository.findByCodeIgnoreCase("FS-SWE").orElseThrow();
        Designation pm = designationRepository.findByCodeIgnoreCase("LEAD-PM").orElseThrow();
        Designation headHr = designationRepository.findByCodeIgnoreCase("HEAD-HR").orElseThrow();
        Designation cfc = designationRepository.findByCodeIgnoreCase("CFC").orElseThrow();
        Designation itLead = designationRepository.findByCodeIgnoreCase("IT-LEAD").orElseThrow();
        Designation opsLead = designationRepository.findByCodeIgnoreCase("OPS-LEAD").orElseThrow();

        User adminUser = userRepository.findByEmail("superadmin@company.com").orElse(null);
        User hrUser = userRepository.findByEmail("hr.admin@company.com").orElse(null);
        User finUser = userRepository.findByEmail("finance.admin@company.com").orElse(null);
        User itUser = userRepository.findByEmail("it.admin@company.com").orElse(null);
        User empUser = userRepository.findByEmail("employee@company.com").orElse(null);

        Employee e1 = employeeRepository.save(Employee.builder()
                .userId(adminUser != null ? adminUser.getId() : null)
                .employeeCode("EMP-10001")
                .firstName("Arun").lastName("Kumar")
                .email("superadmin@company.com").phone("+91 90000 00001")
                .department(exec).designation(vp)
                .joiningDate(LocalDate.of(2021, 1, 10)).employmentType("FULL_TIME").status("ACTIVE")
                .panNumber("DEMO00001A").aadhaarNumber("0000-0000-0001").bankAccountNumber("DEMO00000001").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                .build());

        employeeRepository.saveAll(List.of(
                Employee.builder()
                        .userId(hrUser != null ? hrUser.getId() : null)
                        .employeeCode("EMP-10002").firstName("Priya").lastName("Patel")
                        .email("hr.admin@company.com").phone("+91 90000 00002")
                        .department(hr).designation(headHr).reportingManagerId(e1.getId())
                        .joiningDate(LocalDate.of(2022, 6, 1)).employmentType("FULL_TIME").status("ACTIVE")
                        .panNumber("DEMO00002B").aadhaarNumber("0000-0000-0002").bankAccountNumber("DEMO00000002").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                        .build(),
                Employee.builder()
                        .userId(finUser != null ? finUser.getId() : null)
                        .employeeCode("EMP-10003").firstName("Amit").lastName("Verma")
                        .email("finance.admin@company.com").phone("+91 90000 00004")
                        .department(fin).designation(cfc).reportingManagerId(e1.getId())
                        .joiningDate(LocalDate.of(2021, 3, 15)).employmentType("FULL_TIME").status("ACTIVE")
                        .panNumber("DEMO00003C").aadhaarNumber("0000-0000-0003").bankAccountNumber("DEMO00000003").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                        .build(),
                Employee.builder()
                        .userId(itUser != null ? itUser.getId() : null)
                        .employeeCode("EMP-10004").firstName("Ananya").lastName("Iyer")
                        .email("it.admin@company.com").phone("+91 90000 00006")
                        .department(it).designation(itLead).reportingManagerId(e1.getId())
                        .joiningDate(LocalDate.of(2023, 2, 20)).employmentType("FULL_TIME").status("ACTIVE")
                        .panNumber("DEMO00004D").aadhaarNumber("0000-0000-0004").bankAccountNumber("DEMO00000004").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                        .build(),
                Employee.builder()
                        .userId(empUser != null ? empUser.getId() : null)
                        .employeeCode("EMP-10005").firstName("Vikram").lastName("Malhotra")
                        .email("employee@company.com").phone("+91 90000 00008")
                        .department(eng).designation(srSwe).reportingManagerId(e1.getId())
                        .joiningDate(LocalDate.of(2024, 8, 1)).employmentType("FULL_TIME").status("ACTIVE")
                        .panNumber("DEMO00005E").aadhaarNumber("0000-0000-0005").bankAccountNumber("DEMO00000005").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                        .build(),
                Employee.builder()
                        .employeeCode("EMP-10006").firstName("Rahul").lastName("Sharma")
                        .email("rahul.sharma@company.com").phone("+91 90000 00009")
                        .department(eng).designation(arch).reportingManagerId(e1.getId())
                        .joiningDate(LocalDate.of(2022, 1, 10)).employmentType("FULL_TIME").status("ACTIVE")
                        .panNumber("DEMO00006F").aadhaarNumber("0000-0000-0006").bankAccountNumber("DEMO00000006").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                        .build(),
                Employee.builder()
                        .employeeCode("EMP-10007").firstName("Sneha").lastName("Kulkarni")
                        .email("sneha.kulkarni@company.com").phone("+91 90000 00010")
                        .department(prod).designation(pm).reportingManagerId(e1.getId())
                        .joiningDate(LocalDate.of(2025, 1, 15)).employmentType("FULL_TIME").status("ACTIVE")
                        .panNumber("DEMO00007G").aadhaarNumber("0000-0000-0007").bankAccountNumber("DEMO00000007").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                        .build(),
                Employee.builder()
                        .employeeCode("EMP-10008").firstName("Neha").lastName("Gupta")
                        .email("neha.gupta@company.com").phone("+91 90000 00011")
                        .department(ops).designation(opsLead).reportingManagerId(e1.getId())
                        .joiningDate(LocalDate.of(2025, 4, 1)).employmentType("FULL_TIME").status("ON_LEAVE")
                        .panNumber("DEMO00008H").aadhaarNumber("0000-0000-0008").bankAccountNumber("DEMO00000008").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                        .build(),
                Employee.builder()
                        .employeeCode("EMP-10009").firstName("Rajesh").lastName("Nair")
                        .email("rajesh.nair@company.com").phone("+91 90000 00012")
                        .department(eng).designation(fsSwe).reportingManagerId(e1.getId())
                        .joiningDate(LocalDate.of(2026, 2, 1)).employmentType("FULL_TIME").status("PENDING_APPROVAL")
                        .panNumber("DEMO00009J").aadhaarNumber("0000-0000-0009").bankAccountNumber("DEMO00000009").bankIfsc("DEMO0000001").bankName("Demo Enterprise Bank")
                        .build()
        ));
    }

    private void seedSalaryHistories() {
        SalaryStructure engBand = salaryStructureRepository.findByCodeIgnoreCase("ENG-BAND").orElseThrow();
        SalaryStructure execBand = salaryStructureRepository.findByCodeIgnoreCase("EXEC-BAND").orElseThrow();

        for (Employee emp : employeeRepository.findAll()) {
            boolean isExec = emp.getDesignation().getLevelRank() >= 8;
            BigDecimal gross = isExec ? new BigDecimal("180000.00") : new BigDecimal("110000.00");
            PayrollDto.SalaryCalculationResult calc = calculatorService.calculateFromStructure(gross, isExec ? execBand : engBand);

            salaryHistoryRepository.save(EmployeeSalaryHistory.builder()
                    .employeeId(emp.getId())
                    .salaryStructureId((isExec ? execBand : engBand).getId())
                    .basicSalary(calc.getBasicSalary())
                    .hra(calc.getHra())
                    .specialAllowance(calc.getSpecialAllowance())
                    .conveyanceAllowance(calc.getConveyanceAllowance())
                    .bonus(BigDecimal.ZERO)
                    .grossSalary(calc.getGrossSalary())
                    .pfDeduction(calc.getProvidentFund())
                    .ptDeduction(calc.getProfessionalTax())
                    .tdsDeduction(calc.getIncomeTaxTds())
                    .effectiveFrom(emp.getJoiningDate())
                    .approvedBy("finance.admin@company.com")
                    .remarks("Initial compensation structure")
                    .build());
        }
    }

    private void seedAssets() {
        AssetCategory laptop = assetCategoryRepository.findByCodeIgnoreCase("LAPTOP").orElseThrow();
        AssetCategory monitor = assetCategoryRepository.findByCodeIgnoreCase("MONITOR").orElseThrow();
        AssetCategory mouse = assetCategoryRepository.findByCodeIgnoreCase("MOUSE").orElseThrow();
        AssetCategory mobile = assetCategoryRepository.findByCodeIgnoreCase("MOBILE_PHONE").orElseThrow();
        AssetCategory keyboard = assetCategoryRepository.findByCodeIgnoreCase("KEYBOARD").orElseThrow();
        AssetCategory headset = assetCategoryRepository.findByCodeIgnoreCase("HEADSET").orElseThrow();

        Employee vikram = employeeRepository.findByEmailIgnoreCase("employee@company.com").orElse(null);
        Employee rahul = employeeRepository.findByEmailIgnoreCase("rahul.sharma@company.com").orElse(null);

        Asset a1 = assetRepository.save(Asset.builder()
                .assetTag("AST-2026-001").serialNumber("SN-MBP16-001").name("MacBook Pro 16\" M3 Max")
                .category(laptop).manufacturer("Apple").model("MacBook Pro 16 (2024)")
                .specifications("36GB RAM, 1TB SSD").location("Bengaluru HQ")
                .purchaseDate(LocalDate.of(2024, 1, 15)).warrantyExpiry(LocalDate.of(2027, 1, 15))
                .purchaseCost(new BigDecimal("349900.00")).condition("EXCELLENT").status("ALLOCATED")
                .allocatedEmployeeId(rahul != null ? rahul.getId() : null)
                .allocatedDate(LocalDate.of(2024, 2, 1))
                .build());

        if (rahul != null) {
            assetAllocationRepository.save(AssetAllocation.builder()
                    .assetId(a1.getId()).employeeId(rahul.getId())
                    .allocatedDate(LocalDate.of(2024, 2, 1)).status("ACTIVE")
                    .notes("Principal Architecture workstation")
                    .build());
        }

        Asset a2 = assetRepository.save(Asset.builder()
                .assetTag("AST-2026-002").serialNumber("SN-TPX1-002").name("ThinkPad X1 Carbon Gen 11")
                .category(laptop).manufacturer("Lenovo").model("ThinkPad X1 Carbon")
                .specifications("32GB RAM, 512GB SSD").location("Bengaluru HQ")
                .purchaseDate(LocalDate.of(2024, 7, 10)).warrantyExpiry(LocalDate.of(2027, 7, 10))
                .purchaseCost(new BigDecimal("185000.00")).condition("GOOD").status("ALLOCATED")
                .allocatedEmployeeId(vikram != null ? vikram.getId() : null)
                .allocatedDate(LocalDate.of(2024, 8, 5))
                .build());

        if (vikram != null) {
            assetAllocationRepository.save(AssetAllocation.builder()
                    .assetId(a2.getId()).employeeId(vikram.getId())
                    .allocatedDate(LocalDate.of(2024, 8, 5)).status("ACTIVE")
                    .notes("Engineering laptop allocation")
                    .build());
        }

        Asset maintAsset = assetRepository.save(Asset.builder()
                .assetTag("AST-2026-003").serialNumber("SN-KEYK2-003").name("Keychron K2 Mechanical Keyboard")
                .category(keyboard).manufacturer("Keychron").model("K2 Pro")
                .specifications("Hot-swappable RGB Brown Switches").location("IT Service Desk")
                .purchaseDate(LocalDate.of(2024, 11, 15)).warrantyExpiry(LocalDate.of(2026, 11, 15))
                .purchaseCost(new BigDecimal("11500.00")).condition("FAIR").status("UNDER_MAINTENANCE")
                .build());

        assetMaintenanceRepository.save(AssetMaintenance.builder()
                .assetId(maintAsset.getId())
                .issueDescription("Stabilizer replacement on spacebar key")
                .vendorName("Keychron Authorized Care")
                .maintenanceCost(new BigDecimal("1200.00"))
                .startedAt(LocalDate.now().minusDays(3))
                .status("IN_PROGRESS")
                .recordedBy("it.admin@company.com")
                .build());

        assetRepository.saveAll(List.of(
                Asset.builder().assetTag("AST-2026-004").serialNumber("SN-DELL27-004").name("Dell UltraSharp 27\" 4K Monitor")
                        .category(monitor).manufacturer("Dell").model("U2723QE").specifications("27-inch 4K IPS Black, USB-C Hub")
                        .location("Bengaluru HQ Pool").purchaseDate(LocalDate.of(2025, 2, 10)).warrantyExpiry(LocalDate.of(2028, 2, 10))
                        .purchaseCost(new BigDecimal("62000.00")).condition("NEW").status("AVAILABLE").build(),
                Asset.builder().assetTag("AST-2026-005").serialNumber("SN-MBP14-005").name("MacBook Pro 14\" M3 Pro")
                        .category(laptop).manufacturer("Apple").model("MacBook Pro 14 (2024)").specifications("18GB RAM, 512GB SSD")
                        .location("Bengaluru HQ Pool").purchaseDate(LocalDate.of(2025, 3, 1)).warrantyExpiry(LocalDate.of(2028, 3, 1))
                        .purchaseCost(new BigDecimal("199900.00")).condition("NEW").status("AVAILABLE").build(),
                Asset.builder().assetTag("AST-2026-006").serialNumber("SN-MX3S-006").name("Logitech MX Master 3S Mouse")
                        .category(mouse).manufacturer("Logitech").model("MX Master 3S").specifications("8K DPI Wireless")
                        .location("Bengaluru HQ Pool").purchaseDate(LocalDate.of(2025, 3, 5)).warrantyExpiry(LocalDate.of(2027, 3, 5))
                        .purchaseCost(new BigDecimal("9995.00")).condition("NEW").status("AVAILABLE").build(),
                Asset.builder().assetTag("AST-2026-007").serialNumber("SN-IPH16-007").name("Apple iPhone 16 Corporate Device")
                        .category(mobile).manufacturer("Apple").model("iPhone 16 256GB").specifications("QA & MDM Enrolled")
                        .location("Bengaluru HQ Pool").purchaseDate(LocalDate.of(2025, 4, 1)).warrantyExpiry(LocalDate.of(2027, 4, 1))
                        .purchaseCost(new BigDecimal("89900.00")).condition("NEW").status("AVAILABLE").build(),
                Asset.builder().assetTag("AST-2026-008").serialNumber("SN-JABRA-008").name("Jabra Evolve2 75 Headset")
                        .category(headset).manufacturer("Jabra").model("Evolve2 75").specifications("ANC Bluetooth Enterprise Headset")
                        .location("Bengaluru HQ Pool").purchaseDate(LocalDate.of(2025, 4, 12)).warrantyExpiry(LocalDate.of(2027, 4, 12))
                        .purchaseCost(new BigDecimal("32000.00")).condition("NEW").status("AVAILABLE").build()
        ));
    }

    private void seedOnboarding() {
        Department eng = departmentRepository.findByCodeIgnoreCase("ENG").orElseThrow();
        Department prod = departmentRepository.findByCodeIgnoreCase("PROD").orElseThrow();
        Designation fsSwe = designationRepository.findByCodeIgnoreCase("FS-SWE").orElseThrow();
        Designation pm = designationRepository.findByCodeIgnoreCase("LEAD-PM").orElseThrow();

        OnboardingRecord r1 = OnboardingRecord.builder()
                .candidateName("Rohan Desai").email("rohan.desai@candidate.com").phone("+91 90000 00101")
                .department(eng).designation(fsSwe).expectedJoiningDate(LocalDate.now().plusDays(10))
                .status("IN_PROGRESS").progressPercent(50).tasks(new ArrayList<>())
                .build();

        r1.getTasks().add(OnboardingTask.builder().onboardingRecord(r1).title("Identity document submission")
                .description("PAN and Aadhaar upload").assignedDepartment("HR").ownerRole("EMPLOYEE")
                .dueDate(LocalDate.now().plusDays(3)).status("COMPLETED").isCompleted(true)
                .completedAt(LocalDateTime.now().minusDays(2)).completedBy("rohan.desai@candidate.com").build());
        r1.getTasks().add(OnboardingTask.builder().onboardingRecord(r1).title("IT asset allocation")
                .description("Assign MacBook Pro and accessories").assignedDepartment("IT").ownerRole("IT")
                .dueDate(LocalDate.now().plusDays(5)).status("PENDING").isCompleted(false).build());

        OnboardingRecord r2 = OnboardingRecord.builder()
                .candidateName("Kavita Reddy").email("kavita.reddy@candidate.com").phone("+91 90000 00102")
                .department(prod).designation(pm).expectedJoiningDate(LocalDate.now().plusDays(5))
                .status("PENDING_APPROVAL").progressPercent(100).tasks(new ArrayList<>())
                .build();
        r2.getTasks().add(OnboardingTask.builder().onboardingRecord(r2).title("Employment agreement")
                .description("Signed offer letter received").assignedDepartment("HR").ownerRole("HR")
                .dueDate(LocalDate.now().plusDays(1)).status("COMPLETED").isCompleted(true)
                .completedAt(LocalDateTime.now().minusDays(1)).completedBy("hr.admin@company.com").build());

        onboardingRecordRepository.saveAll(List.of(r1, r2));
    }

    private void seedPayroll() {
        List<Employee> employees = employeeRepository.findByStatusIn(List.of("ACTIVE", "ON_LEAVE"));
        String[] periods = {"2026-07", "2026-08", "2026-09", "2026-10", "2026-11"};
        for (int i = 0; i < periods.length; i++) {
            String period = periods[i];
            boolean approved = i < periods.length - 1;
            PayrollRun run = payrollRunRepository.save(PayrollRun.builder()
                    .period(period)
                    .status(approved ? "APPROVED" : "PROCESSING")
                    .totalEmployees(employees.size())
                    .initiatedBy("finance.admin@company.com")
                    .approvedBy(approved ? "finance.manager@company.com" : null)
                    .processedAt(LocalDateTime.now().minusDays((periods.length - i) * 30L))
                    .approvedAt(approved ? LocalDateTime.now().minusDays((periods.length - i) * 30L - 1) : null)
                    .build());

            BigDecimal grossSum = BigDecimal.ZERO;
            BigDecimal dedSum = BigDecimal.ZERO;
            BigDecimal netSum = BigDecimal.ZERO;

            for (Employee emp : employees) {
                EmployeeSalaryHistory sal = salaryHistoryRepository.findCurrentSalary(emp.getId()).orElseThrow();
                PayrollDto.SalaryCalculationResult calc = calculatorService.calculateFromSalaryHistory(sal);
                Payslip ps = payslipRepository.save(Payslip.builder()
                        .payrollRunId(run.getId()).employeeId(emp.getId())
                        .employeeCode(emp.getEmployeeCode()).employeeName(emp.getFullName())
                        .departmentName(emp.getDepartment().getName()).designationTitle(emp.getDesignation().getTitle())
                        .bankAccountMasked("•••• 000" + emp.getEmployeeCode().substring(emp.getEmployeeCode().length() - 1))
                        .period(period)
                        .basicSalary(calc.getBasicSalary()).hra(calc.getHra())
                        .specialAllowance(calc.getSpecialAllowance()).conveyanceAllowance(calc.getConveyanceAllowance())
                        .bonus(calc.getBonus()).grossSalary(calc.getGrossSalary())
                        .providentFund(calc.getProvidentFund()).professionalTax(calc.getProfessionalTax())
                        .incomeTaxTds(calc.getIncomeTaxTds()).otherDeductions(BigDecimal.ZERO)
                        .totalDeductions(calc.getTotalDeductions()).netSalary(calc.getNetSalary())
                        .paymentStatus(approved ? "PAID" : "PROCESSED")
                        .paidOn(approved ? LocalDateTime.now().minusDays((periods.length - i) * 30L) : null)
                        .build());

                earningRepository.save(PayrollEarning.builder().payslipId(ps.getId()).componentName("Basic Salary").amount(calc.getBasicSalary()).build());
                deductionRepository.save(PayrollDeduction.builder().payslipId(ps.getId()).componentName("Provident Fund").amount(calc.getProvidentFund()).build());

                grossSum = grossSum.add(calc.getGrossSalary());
                dedSum = dedSum.add(calc.getTotalDeductions());
                netSum = netSum.add(calc.getNetSalary());
            }

            run.setTotalGrossPay(grossSum);
            run.setTotalDeductions(dedSum);
            run.setTotalNetPay(netSum);
            payrollRunRepository.save(run);
        }
    }

    private void seedApprovals() {
        ApprovalRequest a1 = approvalRequestRepository.save(ApprovalRequest.builder()
                .requestType("PAYROLL").title("November 2026 Payroll Approval")
                .description("Authorize payroll cycle 2026-11 disbursement across active employees.")
                .requesterName("Amit Verma").requesterRole("FINANCE_ADMIN")
                .targetEntityType("PAYROLL").status("PENDING").build());

        ApprovalRequest a2 = approvalRequestRepository.save(ApprovalRequest.builder()
                .requestType("ONBOARDING").title("Final Candidate Clearance - Kavita Reddy")
                .description("All onboarding checklist tasks completed; awaiting HR Manager sign-off.")
                .requesterName("Priya Patel").requesterRole("HR_ADMIN")
                .targetEntityType("ONBOARDING").status("PENDING").build());

        ApprovalRequest a3 = approvalRequestRepository.save(ApprovalRequest.builder()
                .requestType("ASSET_ALLOCATION").title("MacBook Pro 14\" M3 Pro Requisition")
                .description("Approve allocation of AST-2026-005 for incoming engineering hire.")
                .requesterName("Karan Mehta").requesterRole("IT_SUPPORT")
                .targetEntityType("ASSET").status("PENDING").build());

        approvalHistoryRepository.saveAll(List.of(
                ApprovalHistory.builder().approvalRequestId(a1.getId()).action("CREATED").actorName("finance.admin@company.com").actorRole("FINANCE_ADMIN").remarks("Submitted for Finance Manager approval").build(),
                ApprovalHistory.builder().approvalRequestId(a2.getId()).action("CREATED").actorName("hr.admin@company.com").actorRole("HR_ADMIN").remarks("Checklist verified").build(),
                ApprovalHistory.builder().approvalRequestId(a3.getId()).action("CREATED").actorName("it.support@company.com").actorRole("IT_SUPPORT").remarks("New hire hardware request").build()
        ));
    }

    private void seedNotifications() {
        notificationRepository.saveAll(List.of(
                Notification.builder().title("November 2026 Payroll Ready").message("Cycle 2026-11 has been calculated and awaits Finance Manager approval.").type("ACTION_REQUIRED").link("/payroll").isRead(false).build(),
                Notification.builder().title("Onboarding Sign-Off Needed").message("Kavita Reddy completed all onboarding requirements.").type("INFO").link("/onboarding").isRead(false).build(),
                Notification.builder().title("Asset Maintenance Ticket Open").message("AST-2026-003 (Keychron K2) is under vendor repair.").type("WARNING").link("/assets").isRead(false).build()
        ));
    }

    private void seedAuditLogs() {
        auditLogRepository.saveAll(List.of(
                AuditLog.builder().action("SYSTEM_MIGRATION_COMPLETED").actorName("SYSTEM").actorRole("SUPER_ADMIN").entityType("SYSTEM").details("Flyway V1/V2 normalized schema applied.").build(),
                AuditLog.builder().action("PROCESS_PAYROLL_RUN").actorName("finance.admin@company.com").actorRole("FINANCE_ADMIN").entityType("PAYROLL").details("Processed November 2026 payroll calculations.").build(),
                AuditLog.builder().action("ALLOCATE_ASSET").actorName("it.admin@company.com").actorRole("IT_ADMIN").entityType("ASSET").details("Allocated AST-2026-002 to Vikram Malhotra.").build()
        ));
    }

    private void seedEnterpriseIntelligenceData() {
        log.info("Seeding V3 Lifecycle Control Tower, Intelligence Engines & Compliance Chain dataset...");

        // 1. Lifecycle Control Tower SLA & Task Dependencies
        List<OnboardingRecord> onboardings = onboardingRecordRepository.findAll();
        for (OnboardingRecord rec : onboardings) {
            List<OnboardingTask> tasks = onboardingTaskRepository.findByOnboardingRecordId(rec.getId());
            for (OnboardingTask t : tasks) {
                if (t.getSlaDueAt() == null && t.getDueDate() != null) {
                    t.setSlaDueAt(t.getDueDate().atTime(18, 0));
                    onboardingTaskRepository.save(t);
                }
            }
            if (tasks.size() >= 7 && dependencyRepository.findByTaskId(tasks.get(6).getId()).isEmpty()) {
                // Account activation depends on IT asset allocation
                OnboardingTask assetTask = tasks.stream().filter(t -> t.getTitle().contains("asset")).findFirst().orElse(tasks.get(0));
                OnboardingTask acctTask = tasks.stream().filter(t -> t.getTitle().contains("Account")).findFirst().orElse(tasks.get(1));
                if (!assetTask.getId().equals(acctTask.getId())) {
                    dependencyRepository.save(LifecycleTaskDependency.builder()
                            .taskId(acctTask.getId())
                            .dependsOnTaskId(assetTask.getId())
                            .build());
                }
            }
            lifecycleControlTowerService.syncOnboardingPipeline(rec.getId());
        }

        // 2. Transfers / Promotions
        List<Employee> employees = employeeRepository.findAll();
        List<Department> departments = departmentRepository.findAll();
        List<Designation> designations = designationRepository.findAll();
        if (employees.size() >= 2 && departments.size() >= 2 && designations.size() >= 2 && transferRepository.count() == 0) {
            Employee emp0 = employees.get(0);
            Department targetDept = departments.stream()
                    .filter(d -> !d.getId().equals(emp0.getDepartment().getId()))
                    .findFirst().orElse(departments.get(0));
            Designation targetDesig = designations.stream()
                    .filter(dg -> !dg.getId().equals(emp0.getDesignation().getId()))
                    .findFirst().orElse(designations.get(0));

            transferRepository.save(EmployeeTransfer.builder()
                    .employeeId(emp0.getId())
                    .changeType("PROMOTION")
                    .fromDepartmentId(emp0.getDepartment().getId())
                    .toDepartmentId(emp0.getDepartment().getId())
                    .fromDesignationId(emp0.getDesignation().getId())
                    .toDesignationId(targetDesig.getId())
                    .effectiveDate(LocalDate.now().plusDays(15))
                    .reason("Annual talent review promotion recommendation")
                    .status("PENDING")
                    .requestedBy("hr.admin@company.com")
                    .build());

            Employee emp1 = employees.get(1);
            transferRepository.save(EmployeeTransfer.builder()
                    .employeeId(emp1.getId())
                    .changeType("TRANSFER")
                    .fromDepartmentId(emp1.getDepartment().getId())
                    .toDepartmentId(targetDept.getId())
                    .fromDesignationId(emp1.getDesignation().getId())
                    .toDesignationId(emp1.getDesignation().getId())
                    .effectiveDate(LocalDate.now().minusMonths(2))
                    .reason("Cross-functional delivery scaling")
                    .status("COMPLETED")
                    .requestedBy("hr.manager@company.com")
                    .approvedBy("hr.manager@company.com")
                    .approvedAt(LocalDateTime.now().minusMonths(2))
                    .build());
        }

        // 3. Payroll Intelligence (variance alert & simulation)
        if (!employees.isEmpty() && varianceAlertRepository.count() == 0) {
            Employee e = employees.get(0);
            varianceAlertRepository.save(PayrollVarianceAlert.builder()
                    .employeeId(e.getId())
                    .period("2026-11")
                    .alertType("SALARY_SPIKE")
                    .severity("WARNING")
                    .previousAmount(new BigDecimal("92000.00"))
                    .newAmount(new BigDecimal("112000.00"))
                    .variancePercent(new BigDecimal("21.74"))
                    .explanation("Net pay projected +21.74% above prior cycle due to performance incentive accrual; queued for Finance review.")
                    .modifiedBy("finance.admin@company.com")
                    .approvalStatus("PENDING_FINANCE_REVIEW")
                    .acknowledged(false)
                    .build());

            simulationRepository.save(PayrollSimulation.builder()
                    .employeeId(e.getId())
                    .basePeriod("2026-11")
                    .proposedBasic(new BigDecimal("72000.00"))
                    .proposedHra(new BigDecimal("36000.00"))
                    .proposedAllowances(new BigDecimal("28000.00"))
                    .proposedBonus(new BigDecimal("12000.00"))
                    .proposedPf(new BigDecimal("8640.00"))
                    .proposedPt(new BigDecimal("200.00"))
                    .proposedTds(new BigDecimal("14800.00"))
                    .currentGross(new BigDecimal("130000.00"))
                    .simulatedGross(new BigDecimal("148000.00"))
                    .currentNet(new BigDecimal("108400.00"))
                    .simulatedNet(new BigDecimal("124360.00"))
                    .deltaNet(new BigDecimal("15960.00"))
                    .variancePercent(new BigDecimal("14.72"))
                    .explanation("Baseline promotion simulation: +14.72% net compensation adjustment within tolerance band.")
                    .simulatedBy("finance.admin@company.com")
                    .build());
        }

        // 4. Asset Depreciation Ledger & Warranty Sync
        assetIntelligenceService.getOverview();

        // 5. Workforce Skills, Certifications & Internal Opportunities
        List<SkillCatalog> catalog = skillCatalogRepository.findAll();
        if (!employees.isEmpty() && !catalog.isEmpty() && employeeSkillRepository.count() == 0) {
            for (int i = 0; i < Math.min(employees.size(), 5); i++) {
                Employee emp = employees.get(i);
                for (int j = 0; j < Math.min(catalog.size(), 3); j++) {
                    SkillCatalog sk = catalog.get((i + j) % catalog.size());
                    if (employeeSkillRepository.findByEmployeeIdAndSkillId(emp.getId(), sk.getId()).isEmpty()) {
                        employeeSkillRepository.save(EmployeeSkill.builder()
                                .employeeId(emp.getId())
                                .skillId(sk.getId())
                                .proficiencyLevel(j == 0 ? "EXPERT" : (j == 1 ? "ADVANCED" : "INTERMEDIATE"))
                                .yearsExperience(new BigDecimal(String.valueOf(2.5 + j)))
                                .targetInterest(j == 2)
                                .build());
                    }
                }
            }

            certificationRepository.save(EmployeeCertification.builder()
                    .employeeId(employees.get(0).getId())
                    .title("Oracle Cloud Infrastructure Architect Associate")
                    .issuingOrg("Oracle University")
                    .credentialId("OCI-2026-8841")
                    .issuedDate(LocalDate.now().minusMonths(4))
                    .expiryDate(LocalDate.now().plusYears(2))
                    .verified(true)
                    .build());
        }

        if (!departments.isEmpty() && catalog.size() >= 4) {
            Department primaryDept = departments.get(0);
            InternalOpportunity opp1 = opportunityRepository.save(InternalOpportunity.builder()
                    .title("Principal Oracle Cloud & Forms Modernization Architect")
                    .departmentId(primaryDept.getId())
                    .targetRole("Principal Architect")
                    .description("Lead Fusion Middleware 14c to OCI/Spring Boot dual-runtime modernization initiatives.")
                    .learningPathSummary("Complete OCI Architect, Oracle SQL Tuning, and Spring Boot Security workshops.")
                    .active(true)
                    .build());

            InternalOpportunity opp2 = opportunityRepository.save(InternalOpportunity.builder()
                    .title("Enterprise Payroll FinOps & Compliance Specialist")
                    .departmentId(departments.get(Math.min(1, departments.size() - 1)).getId())
                    .targetRole("Lead FinOps Analyst")
                    .description("Oversee automated payroll variance guardrails, statutory audits, and GL reconciliations.")
                    .learningPathSummary("Complete Statutory Payroll Compliance, BigDecimal Financial Engineering, and Audit Chain labs.")
                    .active(true)
                    .build());

            oppSkillRepository.save(OpportunityRequiredSkill.builder()
                    .id(new OpportunityRequiredSkillId(opp1.getId(), catalog.get(0).getId()))
                    .requiredLevel("ADVANCED")
                    .build());
            oppSkillRepository.save(OpportunityRequiredSkill.builder()
                    .id(new OpportunityRequiredSkillId(opp1.getId(), catalog.get(1).getId()))
                    .requiredLevel("ADVANCED")
                    .build());
            oppSkillRepository.save(OpportunityRequiredSkill.builder()
                    .id(new OpportunityRequiredSkillId(opp1.getId(), catalog.get(2).getId()))
                    .requiredLevel("EXPERT")
                    .build());

            oppSkillRepository.save(OpportunityRequiredSkill.builder()
                    .id(new OpportunityRequiredSkillId(opp2.getId(), catalog.get(catalog.size() - 1).getId()))
                    .requiredLevel("EXPERT")
                    .build());
            oppSkillRepository.save(OpportunityRequiredSkill.builder()
                    .id(new OpportunityRequiredSkillId(opp2.getId(), catalog.get(3).getId()))
                    .requiredLevel("INTERMEDIATE")
                    .build());
        }

        // 6. Chained SHA-256 Compliance Entries & Initial Outbox Event
        auditService.recordWithDiff(
                "V3_INTELLIGENCE_INITIALIZED",
                "SYSTEM",
                "ENTERPRISE-V3",
                "SCHEMA_V2",
                "SCHEMA_V3_ACTIVE",
                "Activated Enterprise Control Tower, Intelligence Engines, and SHA-256 Compliance Chain",
                "Genesis cryptographically chained compliance entry"
        );
        domainEventService.publishEvent(
                "ENTERPRISE_V3_BOOTSTRAPPED",
                "SYSTEM",
                "ENTERPRISE-V3",
                "BOOT-V3-INITIAL",
                Map.of(
                        "summary", "Enterprise Lifecycle Control Tower, Payroll/Asset/Skills Intelligence, and SHA-256 Ledger initialized",
                        "link", "/compliance"
                )
        );
        domainEventService.processPendingEvents();
    }
}
