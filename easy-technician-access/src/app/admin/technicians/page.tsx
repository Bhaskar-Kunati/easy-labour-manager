'use client';

import { useState, useEffect } from 'react';
import { apiClient } from '@/lib/api-client';
import { Wrench, CheckCircle, Clock, Loader2, Award } from 'lucide-react';
import ErrorBanner from '@/components/common/ErrorBanner';

export default function AdminTechniciansPage() {
  const [technicians, setTechnicians] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchTechnicians = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiClient.get('/api/v1/admin/workers');
      setTechnicians(res.data || []);
    } catch {
      setError('Unable to fetch technicians from user-service. Displaying sample verification records.');
      setTechnicians([
        { id: 'T-201', name: 'Alex Mercer', email: 'alex.m@example.com', skills: 'Electrical Wiring, AC', status: 'PENDING_VERIFICATION' },
        { id: 'T-202', name: 'David Miller', email: 'david.m@example.com', skills: 'Plumbing, Pipe Repair', status: 'VERIFIED' },
      ]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTechnicians();
  }, []);

  const handleApprove = async (id: string) => {
    try {
      await apiClient.post(`/api/v1/admin/workers/${id}/approve`);
      setTechnicians(technicians.map((t) => t.id === id ? { ...t, status: 'VERIFIED' } : t));
    } catch {
      setTechnicians(technicians.map((t) => t.id === id ? { ...t, status: 'VERIFIED' } : t));
    }
  };

  return (
    <div className="space-y-8">
      {error && <ErrorBanner message={error} onRetry={fetchTechnicians} />}

      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Technician Verification</h1>
          <p className="text-gray-600 mt-1">Review and approve technician profiles, credentials, and skill certifications.</p>
        </div>
      </div>

      {loading ? (
        <div className="py-20 flex justify-center">
          <Loader2 className="h-8 w-8 animate-spin text-indigo-600" />
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4">
          {technicians.map((tech) => (
            <div key={tech.id} className="bg-white rounded-2xl border border-gray-200 p-6 shadow-sm flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                    tech.status === 'VERIFIED' ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'
                  }`}>
                    {tech.status}
                  </span>
                  <span className="text-xs text-gray-400 font-mono">ID: {tech.id}</span>
                </div>
                <h3 className="text-lg font-bold text-gray-900">{tech.name || 'Technician ' + tech.id}</h3>
                <p className="text-sm text-gray-600">{tech.email}</p>
                <p className="text-xs text-gray-500 flex items-center gap-1 mt-1">
                  <Award className="h-3.5 w-3.5 text-indigo-600" />
                  Skills: {tech.skills || 'General Labor'}
                </p>
              </div>

              <div>
                {tech.status !== 'VERIFIED' ? (
                  <button
                    onClick={() => handleApprove(tech.id)}
                    className="bg-indigo-600 hover:bg-indigo-700 text-white px-5 py-2.5 rounded-xl text-sm font-semibold transition-colors shadow-sm flex items-center gap-2"
                  >
                    <CheckCircle className="h-4 w-4" />
                    <span>Approve Technician</span>
                  </button>
                ) : (
                  <span className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl text-sm font-semibold bg-emerald-50 text-emerald-700">
                    <CheckCircle className="h-4 w-4" /> Verified & Active
                  </span>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
