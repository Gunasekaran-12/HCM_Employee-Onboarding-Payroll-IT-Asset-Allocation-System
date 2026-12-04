import React from 'react';
import { Outlet } from 'react-router-dom';
import { Shield, Lock } from 'lucide-react';
import { APP_NAME, APP_SUBTITLE } from '@/constants';

export const AuthLayout: React.FC = () => {
  return (
    <div className="min-h-screen flex flex-col justify-center py-12 sm:px-6 lg:px-8 bg-slate-900 selection:bg-brand-500 selection:text-white">
      {/* Background Decorative Accent */}
      <div className="absolute inset-0 bg-[radial-gradient(#1e293b_1px,transparent_1px)] [background-size:24px_24px] opacity-40 pointer-events-none" />

      <div className="sm:mx-auto sm:w-full sm:max-w-md relative z-10 text-center">
        <div className="inline-flex items-center justify-center w-12 h-12 rounded-xl bg-brand-600 text-white shadow-lg shadow-brand-600/30 mb-4">
          <Shield className="w-6 h-6 text-white" />
        </div>
        <h2 className="text-2xl font-bold tracking-tight text-white">{APP_NAME}</h2>
        <p className="mt-1 text-xs sm:text-sm text-slate-400">{APP_SUBTITLE}</p>
      </div>

      <div className="mt-8 sm:mx-auto sm:w-full sm:max-w-md relative z-10">
        <div className="bg-white py-8 px-6 shadow-2xl rounded-2xl sm:px-10 border border-slate-200/20">
          <Outlet />
        </div>

        <div className="mt-6 text-center text-xs text-slate-500 flex items-center justify-center gap-1.5">
          <Lock className="w-3.5 h-3.5 text-slate-400" />
          <span>Enterprise End-to-End Encrypted Session</span>
        </div>
      </div>
    </div>
  );
};

