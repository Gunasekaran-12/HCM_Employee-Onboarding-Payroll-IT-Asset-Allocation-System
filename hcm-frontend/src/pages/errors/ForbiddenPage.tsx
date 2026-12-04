import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldAlert, ArrowLeft, Home } from 'lucide-react';
import { Button } from '@/components/common/Button';

export const ForbiddenPage: React.FC = () => {
  const navigate = useNavigate();

  return (
    <div className="min-h-[70vh] flex flex-col items-center justify-center text-center p-6">
      <div className="w-16 h-16 rounded-2xl bg-amber-100 text-amber-700 flex items-center justify-center mb-6 shadow-xs">
        <ShieldAlert className="w-8 h-8" />
      </div>
      <span className="text-xs font-mono font-bold tracking-widest text-amber-600 uppercase mb-2">
        Access Denied (HTTP 403)
      </span>
      <h1 className="text-2xl sm:text-3xl font-bold text-slate-900 mb-2">
        Restricted Area
      </h1>
      <p className="text-sm text-slate-500 max-w-md mb-8 leading-relaxed">
        You do not possess the required departmental privileges or enterprise role to view this module. If you believe this is an error, please reach out to your system administrator.
      </p>
      <div className="flex items-center gap-3">
        <Button variant="outline" size="sm" onClick={() => navigate(-1)} leftIcon={<ArrowLeft className="w-4 h-4" />}>
          Go Back
        </Button>
        <Button variant="primary" size="sm" onClick={() => navigate('/dashboard')} leftIcon={<Home className="w-4 h-4" />}>
          Back to Dashboard
        </Button>
      </div>
    </div>
  );
};

