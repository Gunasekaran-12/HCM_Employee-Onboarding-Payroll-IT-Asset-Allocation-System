# Workforce Skills Intelligence Engine

## Capabilities (`WorkforceIntelligenceService`)
1. **Skills Catalog (`skills_catalog`)**: Pre-seeded across `BACKEND`, `ORACLE`, `CLOUD`, `DATABASE`, `FRONTEND`, `SECURITY`, and `LEADERSHIP` competencies.
2. **Employee Skill & Certification Profiles (`employee_skills`, `employee_certifications`)**:
   - Tracks proficiency (`BEGINNER`, `INTERMEDIATE`, `ADVANCED`, `EXPERT`), `years_experience` (`DECIMAL(4,1)`), learning interests, and verified credentials.
   - Enforces ownership + HR RBAC (`HR_ADMIN`, `HR_MANAGER`, `SUPER_ADMIN` or self).
3. **Department Capability Matrix & Explainable Gap Matching**:
   - Aggregates active personnel skill frequency and unaddressed gaps per department.
   - Evaluates active `internal_opportunities` against `opportunity_required_skills`: full points (`1.0`) when proficiency satisfies or exceeds requirement, partial points (`0.5`) when employee holds the skill at a lower tier, outputting exact `matchedSkills`, `missingOrGapSkills`, `matchScorePercent`, and `learningPathSummary`.
   - **Governance Guardrail**: Deterministic advisory output only — zero automated promotions, role transfers, or adverse employment decisions.
