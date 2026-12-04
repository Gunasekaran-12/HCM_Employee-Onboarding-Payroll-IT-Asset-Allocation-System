package com.company.hcm.payroll;

import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.payroll.dto.PayrollDto;
import com.company.hcm.payroll.entity.EmployeeSalaryHistory;
import com.company.hcm.payroll.entity.SalaryStructure;
import com.company.hcm.payroll.service.PayrollCalculatorService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayrollCalculatorServiceTest {

    private final PayrollCalculatorService calculator = new PayrollCalculatorService();

    @Test
    void calculatesGrossDeductionsAndNetWithHalfUpScale2() {
        PayrollDto.SalaryCalculationResult result = calculator.calculateFromComponents(
                new BigDecimal("50000.555"),
                new BigDecimal("20000.00"),
                new BigDecimal("15000.00"),
                new BigDecimal("2500.00"),
                new BigDecimal("5000.00"),
                new BigDecimal("6000.125"),
                new BigDecimal("200.00"),
                new BigDecimal("7500.00"),
                new BigDecimal("100.00")
        );

        assertThat(result.getBasicSalary()).isEqualByComparingTo("50000.56");
        assertThat(result.getGrossSalary()).isEqualByComparingTo("92500.56");
        assertThat(result.getProvidentFund()).isEqualByComparingTo("6000.13");
        assertThat(result.getTotalDeductions()).isEqualByComparingTo("13800.13");
        assertThat(result.getNetSalary()).isEqualByComparingTo("78700.43");
    }

    @Test
    void rejectsNegativeSalaryComponents() {
        assertThatThrownBy(() -> calculator.calculateFromComponents(
                new BigDecimal("-100.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cannot be negative");
    }

    @Test
    void rejectsDeductionsExceedingGrossSalary() {
        assertThatThrownBy(() -> calculator.calculateFromComponents(
                new BigDecimal("10000.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("8000.00"),
                new BigDecimal("2500.00"),
                BigDecimal.ZERO, BigDecimal.ZERO
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cannot exceed gross salary");
    }

    @Test
    void calculatesFromSalaryHistoryAndStructureAccurately() {
        EmployeeSalaryHistory history = EmployeeSalaryHistory.builder()
                .basicSalary(new BigDecimal("40000.00"))
                .hra(new BigDecimal("16000.00"))
                .specialAllowance(new BigDecimal("12000.00"))
                .conveyanceAllowance(new BigDecimal("2000.00"))
                .bonus(null)
                .pfDeduction(new BigDecimal("4800.00"))
                .ptDeduction(new BigDecimal("200.00"))
                .tdsDeduction(new BigDecimal("4000.00"))
                .build();

        PayrollDto.SalaryCalculationResult historyResult = calculator.calculateFromSalaryHistory(history);
        assertThat(historyResult.getGrossSalary()).isEqualByComparingTo("70000.00");
        assertThat(historyResult.getTotalDeductions()).isEqualByComparingTo("9000.00");
        assertThat(historyResult.getNetSalary()).isEqualByComparingTo("61000.00");

        SalaryStructure structure = SalaryStructure.builder()
                .basicPercent(new BigDecimal("50.00"))
                .hraPercent(new BigDecimal("20.00"))
                .pfPercent(new BigDecimal("12.00"))
                .professionalTax(new BigDecimal("200.00"))
                .defaultTdsPercent(new BigDecimal("10.00"))
                .build();

        PayrollDto.SalaryCalculationResult structResult = calculator.calculateFromStructure(
                new BigDecimal("100000.00"), structure
        );
        assertThat(structResult.getBasicSalary()).isEqualByComparingTo("50000.00");
        assertThat(structResult.getHra()).isEqualByComparingTo("20000.00");
        assertThat(structResult.getProvidentFund()).isEqualByComparingTo("6000.00");
        assertThat(structResult.getIncomeTaxTds()).isEqualByComparingTo("10000.00");
        assertThat(structResult.getNetSalary()).isEqualByComparingTo("83800.00");
    }
}
