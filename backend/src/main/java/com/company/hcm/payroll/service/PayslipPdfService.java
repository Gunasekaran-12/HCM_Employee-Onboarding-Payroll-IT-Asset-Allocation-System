package com.company.hcm.payroll.service;

import com.company.hcm.common.exception.BusinessException;
import com.company.hcm.payroll.entity.Payslip;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

@Service
public class PayslipPdfService {

    public byte[] generatePayslipPdf(Payslip payslip) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font brandFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 23, 42));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(100, 116, 139));
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(15, 23, 42));
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(71, 85, 105));
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(15, 23, 42));
            Font netFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(5, 150, 105));

            Paragraph header = new Paragraph("HCM ENTERPRISE PLATFORM", brandFont);
            document.add(header);
            document.add(new Paragraph("Official Compensation Statement & Payslip | Pay Period: " + payslip.getPeriod(), subtitleFont));
            document.add(new Paragraph(" "));

            PdfPTable metaTable = new PdfPTable(4);
            metaTable.setWidthPercentage(100);
            metaTable.setSpacingAfter(12f);
            addMetaRow(metaTable, "Employee Name", payslip.getEmployeeName(), "Employee Code", payslip.getEmployeeCode(), labelFont, valueFont);
            addMetaRow(metaTable, "Department", payslip.getDepartmentName(), "Designation", payslip.getDesignationTitle(), labelFont, valueFont);
            addMetaRow(metaTable, "Bank Account", payslip.getBankAccountMasked() != null ? payslip.getBankAccountMasked() : "On File",
                    "Payment Status", payslip.getPaymentStatus(), labelFont, valueFont);
            document.add(metaTable);

            PdfPTable breakdown = new PdfPTable(4);
            breakdown.setWidthPercentage(100);
            breakdown.setWidths(new float[]{3f, 2f, 3f, 2f});
            addHeaderCell(breakdown, "EARNINGS", labelFont);
            addHeaderCell(breakdown, "AMOUNT (INR)", labelFont);
            addHeaderCell(breakdown, "STATUTORY DEDUCTIONS", labelFont);
            addHeaderCell(breakdown, "AMOUNT (INR)", labelFont);

            addRow(breakdown, "Basic Salary", formatInr(payslip.getBasicSalary()), "Provident Fund (PF)", formatInr(payslip.getProvidentFund()), valueFont);
            addRow(breakdown, "House Rent Allowance (HRA)", formatInr(payslip.getHra()), "Professional Tax (PT)", formatInr(payslip.getProfessionalTax()), valueFont);
            addRow(breakdown, "Special Allowance", formatInr(payslip.getSpecialAllowance()), "Income Tax (TDS)", formatInr(payslip.getIncomeTaxTds()), valueFont);
            addRow(breakdown, "Conveyance & Bonus", formatInr(payslip.getConveyanceAllowance().add(payslip.getBonus())),
                    "Other Deductions", formatInr(payslip.getOtherDeductions()), valueFont);

            addTotalRow(breakdown, "TOTAL GROSS EARNINGS", formatInr(payslip.getGrossSalary()),
                    "TOTAL DEDUCTIONS", formatInr(payslip.getTotalDeductions()), sectionFont);
            document.add(breakdown);

            document.add(new Paragraph(" "));
            Paragraph netPara = new Paragraph("NET TAKE-HOME SALARY: " + formatInr(payslip.getNetSalary()), netFont);
            document.add(netPara);
            document.add(new Paragraph(" "));
            document.add(new Paragraph("This is a system-generated statement issued by HCM Enterprise Payroll Engine.", subtitleFont));

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("Unable to render PDF payslip.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void addMetaRow(PdfPTable table, String l1, String v1, String l2, String v2, Font lf, Font vf) {
        table.addCell(createCell(l1, lf, new Color(248, 250, 252)));
        table.addCell(createCell(v1, vf, Color.WHITE));
        table.addCell(createCell(l2, lf, new Color(248, 250, 252)));
        table.addCell(createCell(v2, vf, Color.WHITE));
    }

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = createCell(text, font, new Color(241, 245, 249));
        cell.setPadding(6f);
        table.addCell(cell);
    }

    private void addRow(PdfPTable table, String eLabel, String eAmt, String dLabel, String dAmt, Font font) {
        table.addCell(createCell(eLabel, font, Color.WHITE));
        table.addCell(createRightCell(eAmt, font, Color.WHITE));
        table.addCell(createCell(dLabel, font, Color.WHITE));
        table.addCell(createRightCell(dAmt, font, Color.WHITE));
    }

    private void addTotalRow(PdfPTable table, String eLabel, String eAmt, String dLabel, String dAmt, Font font) {
        Color bg = new Color(248, 250, 252);
        table.addCell(createCell(eLabel, font, bg));
        table.addCell(createRightCell(eAmt, font, bg));
        table.addCell(createCell(dLabel, font, bg));
        table.addCell(createRightCell(dAmt, font, bg));
    }

    private PdfPCell createCell(String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setBackgroundColor(bg);
        cell.setPadding(5f);
        cell.setBorderColor(new Color(226, 232, 240));
        return cell;
    }

    private PdfPCell createRightCell(String text, Font font, Color bg) {
        PdfPCell cell = createCell(text, font, bg);
        cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return cell;
    }

    private String formatInr(BigDecimal amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.of("en", "IN"));
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return "INR " + nf.format(amount != null ? amount : BigDecimal.ZERO);
    }
}
