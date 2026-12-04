package com.company.hcm.intelligence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "employee_certifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeCertification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 36)
    private String employeeId;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 120)
    private String issuingOrg;

    @Column(length = 80)
    private String credentialId;

    @Column(nullable = false)
    private LocalDate issuedDate;

    private LocalDate expiryDate;

    @Column(nullable = false)
    @Builder.Default
    private boolean verified = false;
}
