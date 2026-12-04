package com.company.hcm.payroll.service;

import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.payroll.dto.PayrollDto;
import com.company.hcm.payroll.entity.EmployeeSalaryHistory;
import com.company.hcm.payroll.entity.SalaryStructure;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PayrollCalculatorService {

    private static final BigDecimal HUNDRED = new BigDecimal("100.00");

    public PayrollDto.SalaryCalculationResult calculateFromComponents(
            BigDecimal basic,
            BigDecimal hra,
            BigDecimal specialAllowance,
            BigDecimal conveyanceAllowance,
            BigDecimal bonus,
            BigDecimal pf,
            BigDecimal pt,
            BigDecimal tds,
            BigDecimal otherDeductions
    ) {
        BigDecimal b = scaleNonNegative(basic, "Basic salary");
        BigDecimal h = scaleNonNegative(hra, "HRA");
        BigDecimal s = scaleNonNegative(specialAllowance, "Special allowance");
        BigDecimal c = scaleNonNegative(conveyanceAllowance, "Conveyance allowance");
        BigDecimal bn = scaleNonNegative(bonus, "Bonus");

        BigDecimal pfAmt = scaleNonNegative(pf, "Provident Fund");
        BigDecimal ptAmt = scaleNonNegative(pt, "Professional Tax");
        BigDecimal tdsAmt = scaleNonNegative(tds, "Income Tax (TDS)");
        BigDecimal otherDed = scaleNonNegative(otherDeductions, "Other deductions");

        BigDecimal gross = b.add(h).add(s).add(c).add(bn).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDeductions = pfAmt.add(ptAmt).add(tdsAmt).add(otherDed).setScale(2, RoundingMode.HALF_UP);

        if (totalDeductions.compareTo(gross) > 0) {
            throw new BusinessException("Total deductions (" + totalDeductions + ") cannot exceed gross salary (" + gross + ").");
        }

        BigDecimal net = gross.subtract(totalDeductions).setScale(2, RoundingMode.HALF_UP);

        return PayrollDto.SalaryCalculationResult.builder()
                .basicSalary(b)
                .hra(h)
                .specialAllowance(s)
                .conveyanceAllowance(c)
                .bonus(bn)
                .grossSalary(gross)
                .providentFund(pfAmt)
                .professionalTax(ptAmt)
                .incomeTaxTds(tdsAmt)
                .otherDeductions(otherDed)
                .totalDeductions(totalDeductions)
                .netSalary(net)
                .build();
    }

    public PayrollDto.SalaryCalculationResult calculateFromSalaryHistory(EmployeeSalaryHistory history) {
        return calculateFromComponents(
                history.getBasicSalary(),
                history.getHra(),
                history.getSpecialAllowance(),
                history.getConveyanceAllowance(),
                history.getBonus(),
                history.getPfDeduction(),
                history.getPtDeduction(),
                history.getTdsDeduction(),
                BigDecimal.ZERO
        );
    }

    public PayrollDto.SalaryCalculationResult calculateFromStructure(BigDecimal targetGross, SalaryStructure structure) {
        BigDecimal gross = scaleNonNegative(targetGross, "Target gross salary");
        BigDecimal basic = gross.multiply(structure.getBasicPercent()).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal hra = gross.multiply(structure.getHraPercent()).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal special = gross.multiply(new BigDecimal("20.00")).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal conveyance = gross.subtract(basic).subtract(hra).subtract(special).max(BigDecimal.ZERO);

        BigDecimal pf = basic.multiply(structure.getPfPercent()).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal pt = scaleNonNegative(structure.getProfessionalTax(), "Professional Tax");
        BigDecimal tds = gross.multiply(structure.getDefaultTdsPercent()).divide(HUNDRED, 2, RoundingMode.HALF_UP);

        return calculateFromComponents(basic, hra, special, conveyance, BigDecimal.ZERO, pf, pt, tds, BigDecimal.ZERO);
    }

    private BigDecimal scaleNonNegative(BigDecimal value, String label) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(label + " cannot be negative.");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
