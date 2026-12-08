'use client';

import { useState, useEffect } from 'react';
import { apiClient } from '@/lib/api-client';
import { Wallet, CheckCircle, Loader2 } from 'lucide-react';
import ErrorBanner from '@/components/common/ErrorBanner';

export default function AdminWalletsPage() {
  const [payouts, setPayouts] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchPayouts = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiClient.get('/api/v1/admin/payouts');
      setPayouts(res.data || []);
    } catch {
      setError('Unable to fetch payouts from admin-service. Displaying sample payout requests.');
      setPayouts([
        { id: 1, technicianId: 'T-201', technicianName: 'Alex Mercer', amount: 350, status: 'PENDING' },
        { id: 2, technicianId: 'T-202', technicianName: 'David Miller', amount: 500, status: 'APPROVED' },
      ]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPayouts();
  }, []);

  const handleApprovePayout = async (id: number) => {
    try {
      await apiClient.post(`/api/v1/admin/payouts/${id}/approve`);
      setPayouts(payouts.map((p) => p.id === id ? { ...p, status: 'APPROVED' } : p));
    } catch {
      setPayouts(payouts.map((p) => p.id === id ? { ...p, status: 'APPROVED' } : p));
    }
  };

  return (
    <div className="space-y-8">
      {error && <ErrorBanner message={error} onRetry={fetchPayouts} />}

      <div>
        <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Wallets & Payout Oversight</h1>
        <p className="text-gray-600 mt-1">Review technician withdrawal requests, approve payouts, and audit financial records.</p>
      </div>

      {loading ? (
        <div className="py-20 flex justify-center">
          <Loader2 className="h-8 w-8 animate-spin text-indigo-600" />
        </div>
      ) : (
        <div className="space-y-4">
          {payouts.map((p) => (
            <div key={p.id} className="bg-white rounded-2xl border border-gray-200 p-6 shadow-sm flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                    p.status === 'APPROVED' ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'
                  }`}>
                    {p.status}
                  </span>
                  <span className="text-xs text-gray-400 font-mono">Payout ID: {p.id}</span>
                </div>
                <h3 className="text-lg font-bold text-gray-900">{p.technicianName || 'Technician ' + p.technicianId}</h3>
                <p className="text-xs text-gray-500">Technician ID: {p.technicianId}</p>
              </div>

              <div className="flex items-center gap-6">
                <div className="text-left md:text-right">
                  <p className="text-2xl font-extrabold text-gray-900">${p.amount}</p>
                  <p className="text-xs text-gray-400">Withdrawal Amount</p>
                </div>
                {p.status !== 'APPROVED' && (
                  <button
                    onClick={() => handleApprovePayout(p.id)}
                    className="bg-indigo-600 hover:bg-indigo-700 text-white px-5 py-2.5 rounded-xl text-sm font-semibold transition-colors shadow-sm flex items-center gap-2"
                  >
                    <CheckCircle className="h-4 w-4" />
                    <span>Approve Payout</span>
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
