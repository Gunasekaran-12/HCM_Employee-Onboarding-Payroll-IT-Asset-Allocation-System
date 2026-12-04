import React, { useState } from 'react';
import { Modal } from '@/components/common/Modal';
import { Button } from '@/components/common/Button';
import { InputField } from '@/components/forms/InputField';
import { SelectField } from '@/components/forms/SelectField';
import { useEmployees } from '@/hooks/useEmployees';
import { useConfigureSalary, useSalaryStructures } from '@/hooks/usePayroll';
import { formatCurrency } from '@/utils/formatters';

interface ConfigureSalaryModalProps {
  isOpen: boolean;
  onClose: () => void;
}

export const ConfigureSalaryModal: React.FC<ConfigureSalaryModalProps> = ({ isOpen, onClose }) => {
  const { data: employeesData } = useEmployees({ size: 100 });
  const { data: structures = [] } = useSalaryStructures(isOpen);
  const configureMutation = useConfigureSalary();

  const [employeeId, setEmployeeId] = useState('');
  const [structureId, setStructureId] = useState('');
  const [basic, setBasic] = useState('60000');
  const [hra, setHra] = useState('30000');
  const [special, setSpecial] = useState('20000');
  const [conveyance, setConveyance] = useState('5000');
  const [bonus, setBonus] = useState('0');
  const [pf, setPf] = useState('7200');
  const [pt, setPt] = useState('200');
  const [tds, setTds] = useState('11500');
  const [remarks, setRemarks] = useState('');

  const gross = Number(basic || 0) + Number(hra || 0) + Number(special || 0) + Number(conveyance || 0) + Number(bonus || 0);
  const deductions = Number(pf || 0) + Number(pt || 0) + Number(tds || 0);
  const net = Math.max(0, gross - deductions);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!employeeId) return;
    await configureMutation.mutateAsync({
      employeeId,
      salaryStructureId: structureId || undefined,
      basicSalary: Number(basic),
      hra: Number(hra),
      specialAllowance: Number(special),
      conveyanceAllowance: Number(conveyance),
      bonus: Number(bonus),
      pfDeduction: Number(pf),
      ptDeduction: Number(pt),
      tdsDeduction: Number(tds),
      remarks: remarks.trim() || 'Updated via Finance Console',
    });
    onClose();
  };

  return (
    <Modal isOpen={isOpen} onClose={onClose} title="Configure Employee Compensation" size="lg">
      <form onSubmit={handleSubmit} className="space-y-4 text-left">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <SelectField
            label="Employee"
            required
            value={employeeId}
            onChange={(e) => setEmployeeId(e.target.value)}
            options={[
              { value: '', label: 'Select Employee...' },
              ...(employeesData?.content || []).map((emp) => ({
                value: emp.id,
                label: `${emp.firstName} ${emp.lastName} (${emp.employeeCode})`,
              })),
            ]}
          />
          <SelectField
            label="Salary Structure Band"
            value={structureId}
            onChange={(e) => setStructureId(e.target.value)}
            options={[
              { value: '', label: 'Custom / Manual Breakdown' },
              ...structures.map((s) => ({ value: s.id, label: `${s.name} (${s.code})` })),
            ]}
          />
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          <InputField label="Basic (INR)" type="number" min="0" required value={basic} onChange={(e) => setBasic(e.target.value)} />
          <InputField label="HRA (INR)" type="number" min="0" required value={hra} onChange={(e) => setHra(e.target.value)} />
          <InputField label="Special Allow." type="number" min="0" required value={special} onChange={(e) => setSpecial(e.target.value)} />
          <InputField label="Conveyance" type="number" min="0" value={conveyance} onChange={(e) => setConveyance(e.target.value)} />
        </div>

        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
          <InputField label="Bonus (INR)" type="number" min="0" value={bonus} onChange={(e) => setBonus(e.target.value)} />
          <InputField label="PF Deduction" type="number" min="0" value={pf} onChange={(e) => setPf(e.target.value)} />
          <InputField label="Prof. Tax" type="number" min="0" value={pt} onChange={(e) => setPt(e.target.value)} />
          <InputField label="Income Tax (TDS)" type="number" min="0" value={tds} onChange={(e) => setTds(e.target.value)} />
        </div>

        <InputField label="Revision Remarks" placeholder="e.g. Annual FY26 appraisal adjustment" value={remarks} onChange={(e) => setRemarks(e.target.value)} />

        <div className="p-3 rounded-xl bg-slate-50 border border-slate-200 flex flex-wrap justify-between gap-4 text-xs">
          <div>
            <span className="text-slate-500 block">Calculated Gross</span>
            <span className="font-mono font-bold text-slate-900">{formatCurrency(gross)}</span>
          </div>
          <div>
            <span className="text-slate-500 block">Total Deductions</span>
            <span className="font-mono font-bold text-rose-600">{formatCurrency(deductions)}</span>
          </div>
          <div>
            <span className="text-slate-500 block">Estimated Net Salary</span>
            <span className="font-mono font-bold text-emerald-600">{formatCurrency(net)}</span>
          </div>
        </div>

        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="outline" onClick={onClose}>Cancel</Button>
          <Button type="submit" variant="primary" isLoading={configureMutation.isPending} disabled={!employeeId}>
            Save Salary Structure
          </Button>
        </div>
      </form>
    </Modal>
  );
};
