import React, { useState } from 'react';
import { Award, BookOpen, Compass, Layers, Sparkles } from 'lucide-react';
import {
  useSkillsCatalog,
  useUpsertEmployeeSkill,
  useWorkforceSkillsOverview,
} from '@/hooks/useEnterprise';
import { useEmployees } from '@/hooks/useEmployees';
import { useAuth } from '@/features/auth/AuthContext';
import { HR_ROLES } from '@/constants';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/common/Card';
import { Badge } from '@/components/common/Badge';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { SelectField } from '@/components/forms/SelectField';
import { ErrorBanner } from '@/components/feedback/ErrorBanner';
import { LoadingSpinner } from '@/components/feedback/LoadingSpinner';

export const WorkforceIntelligencePage: React.FC = () => {
  const { hasAnyRole } = useAuth();
  const canAssignSkills = hasAnyRole(HR_ROLES);

  const { data, isLoading, error, refetch } = useWorkforceSkillsOverview();
  const { data: catalog = [] } = useSkillsCatalog();
  const { data: employeesData } = useEmployees({ size: 50 }, canAssignSkills);
  const upsertSkillMutation = useUpsertEmployeeSkill();

  const [selectedEmpId, setSelectedEmpId] = useState('');
  const [selectedSkillId, setSelectedSkillId] = useState('');
  const [proficiencyLevel, setProficiencyLevel] = useState('ADVANCED');
  const [yearsExp, setYearsExp] = useState('3.5');

  if (isLoading) {
    return (
      <div className="min-h-[50vh] flex items-center justify-center">
        <LoadingSpinner size="lg" message="Loading Workforce Skills Intelligence..." />
      </div>
    );
  }

  const employees = employeesData?.content || [];
  const activeEmpId = selectedEmpId || employees[0]?.id || '';
  const activeSkillId = selectedSkillId || catalog[0]?.id || '';

  const handleSaveSkill = (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeEmpId || !activeSkillId) return;
    upsertSkillMutation.mutate({
      employeeId: activeEmpId,
      skillId: activeSkillId,
      proficiencyLevel,
      yearsExperience: Number(yearsExp) || 1,
      targetInterest: true,
    });
  };

  return (
    <div className="space-y-6">
      <div className="pb-2 border-b border-slate-200">
        <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          Workforce Skills Intelligence & Career Pathways
        </h1>
        <p className="text-xs sm:text-sm text-slate-500 mt-1">
          Department skill capability matrix, certification tracking, and transparent skill-gap learning recommendations (advisory only).
        </p>
      </div>

      {error && <ErrorBanner error={error} title="Failed to load Workforce Skills Intelligence" onRetry={() => refetch()} />}

      {data && (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <Card>
              <CardContent className="p-5 flex items-center justify-between">
                <div>
                  <p className="text-xs uppercase font-semibold text-slate-500">Skills Catalog</p>
                  <p className="text-2xl font-bold text-slate-900 mt-1">{data.catalogCount}</p>
                </div>
                <Layers className="w-6 h-6 text-brand-600" />
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-5 flex items-center justify-between">
                <div>
                  <p className="text-xs uppercase font-semibold text-slate-500">Assessed Skill Profiles</p>
                  <p className="text-2xl font-bold text-slate-900 mt-1">{data.totalSkillAssignments}</p>
                </div>
                <Compass className="w-6 h-6 text-emerald-600" />
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-5 flex items-center justify-between">
                <div>
                  <p className="text-xs uppercase font-semibold text-slate-500">Verified Certifications</p>
                  <p className="text-2xl font-bold text-slate-900 mt-1">{data.totalCertifications}</p>
                </div>
                <Award className="w-6 h-6 text-purple-600" />
              </CardContent>
            </Card>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            {canAssignSkills && (
              <Card>
                <CardHeader>
                  <div>
                    <CardTitle>Record Skill Assessment</CardTitle>
                    <CardDescription>Map verified capabilities to employee talent profile</CardDescription>
                  </div>
                </CardHeader>
                <CardContent className="p-5">
                  <form onSubmit={handleSaveSkill} className="space-y-3">
                    <SelectField
                      label="Employee"
                      value={activeEmpId}
                      onChange={(e) => setSelectedEmpId(e.target.value)}
                      options={employees.map((e) => ({
                        value: e.id,
                        label: `${e.employeeCode} — ${e.firstName} ${e.lastName}`,
                      }))}
                    />
                    <SelectField
                      label="Skill Competency"
                      value={activeSkillId}
                      onChange={(e) => setSelectedSkillId(e.target.value)}
                      options={catalog.map((c) => ({
                        value: c.id,
                        label: `${c.name} (${c.category})`,
                      }))}
                    />
                    <div className="grid grid-cols-2 gap-3">
                      <SelectField
                        label="Proficiency"
                        value={proficiencyLevel}
                        onChange={(e) => setProficiencyLevel(e.target.value)}
                        options={[
                          { value: 'BEGINNER', label: 'Beginner' },
                          { value: 'INTERMEDIATE', label: 'Intermediate' },
                          { value: 'ADVANCED', label: 'Advanced' },
                          { value: 'EXPERT', label: 'Expert' },
                        ]}
                      />
                      <InputField
                        label="Years Experience"
                        type="number"
                        step="0.5"
                        value={yearsExp}
                        onChange={(e) => setYearsExp(e.target.value)}
                      />
                    </div>
                    <Button type="submit" variant="primary" className="w-full" isLoading={upsertSkillMutation.isPending}>
                      Save Skill Assessment
                    </Button>
                  </form>
                </CardContent>
              </Card>
            )}

            <Card className={canAssignSkills ? 'lg:col-span-2' : 'lg:col-span-3'}>
              <CardHeader>
                <div>
                  <CardTitle>Department Skill Distribution & Gaps</CardTitle>
                  <CardDescription>Strength clusters and priority upskilling areas across active departments</CardDescription>
                </div>
              </CardHeader>
              <CardContent className="p-4 grid grid-cols-1 md:grid-cols-2 gap-4">
                {data.departmentMatrix.map((dept) => (
                  <div key={dept.department} className="p-4 rounded-xl border border-slate-200 bg-slate-50/50 space-y-2.5">
                    <div className="flex items-center justify-between">
                      <h4 className="text-sm font-semibold text-slate-900">{dept.department}</h4>
                      <Badge variant="slate">{dept.employeeCount} Staff • {dept.skillAssignments} Skills</Badge>
                    </div>
                    <div>
                      <span className="text-[11px] uppercase font-semibold text-emerald-700 block mb-1">Top Strengths</span>
                      <div className="flex flex-wrap gap-1.5">
                        {dept.topSkills.length > 0 ? (
                          dept.topSkills.map((sk) => (
                            <Badge key={sk} variant="success" size="sm">{sk}</Badge>
                          ))
                        ) : (
                          <span className="text-xs text-slate-400">No skills assessed</span>
                        )}
                      </div>
                    </div>
                    <div>
                      <span className="text-[11px] uppercase font-semibold text-amber-700 block mb-1">Identified Gaps</span>
                      <div className="flex flex-wrap gap-1.5">
                        {dept.skillGaps.map((gap) => (
                          <Badge key={gap} variant="warning" size="sm">{gap}</Badge>
                        ))}
                      </div>
                    </div>
                  </div>
                ))}
              </CardContent>
            </Card>
          </div>

          <Card>
            <CardHeader>
              <div>
                <div className="flex items-center gap-2">
                  <Sparkles className="w-4 h-4 text-brand-600" />
                  <CardTitle>Explainable Internal Opportunity & Learning Recommendations</CardTitle>
                </div>
                <CardDescription>
                  Deterministic skill-fit analysis to guide employee upskilling and voluntary internal mobility (human HR/Manager decision required).
                </CardDescription>
              </div>
            </CardHeader>
            <CardContent className="p-4 space-y-4">
              {data.sampleRecommendations.map((rec) => (
                <div key={rec.opportunityId} className="p-4 rounded-xl border border-slate-200 bg-white space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <h4 className="text-sm font-semibold text-slate-900">{rec.title}</h4>
                      <p className="text-xs text-slate-500">{rec.departmentName} • Target Role: {rec.targetRole}</p>
                    </div>
                    <Badge variant={rec.matchScorePercent >= 70 ? 'success' : rec.matchScorePercent >= 40 ? 'warning' : 'slate'}>
                      {rec.matchScorePercent}% Skill Fit
                    </Badge>
                  </div>
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-xs">
                    <div className="p-3 rounded-lg bg-emerald-50/50 border border-emerald-100">
                      <span className="font-semibold text-emerald-800 block mb-1">Matched Capabilities</span>
                      {rec.matchedSkills.length > 0 ? rec.matchedSkills.join(', ') : 'None yet'}
                    </div>
                    <div className="p-3 rounded-lg bg-amber-50/50 border border-amber-100">
                      <span className="font-semibold text-amber-800 block mb-1">Skill Gaps to Close</span>
                      {rec.missingOrGapSkills.length > 0 ? rec.missingOrGapSkills.join(', ') : 'All requirements satisfied'}
                    </div>
                  </div>
                  <div className="flex items-start gap-2 text-xs text-slate-700 bg-slate-50 p-3 rounded-lg">
                    <BookOpen className="w-4 h-4 text-brand-600 shrink-0 mt-0.5" />
                    <div>
                      <strong className="text-slate-900">Learning Path:</strong> {rec.learningPathSummary}
                      <p className="text-slate-500 mt-1">{rec.explanation}</p>
                    </div>
                  </div>
                </div>
              ))}
            </CardContent>
          </Card>
        </>
      )}
    </div>
  );
};
