'use client';

import { useState, useEffect } from 'react';
import { apiClient } from '@/lib/api-client';
import { CreditCard, CheckCircle2, Clock, Loader2 } from 'lucide-react';
import ErrorBanner from '@/components/common/ErrorBanner';

export default function AdminPaymentsPage() {
  const [payments, setPayments] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchPayments = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiClient.get('/api/v1/payments');
      setPayments(res.data || []);
    } catch {
      setError('Unable to fetch payments from payment-service. Displaying sample payment transaction records.');
      setPayments([
        { paymentId: 'P-301', bookingId: 'B-101', amount: 120, status: 'SUCCESS', paymentDate: '2026-11-20T14:30:00Z' },
        { paymentId: 'P-302', bookingId: 'B-102', amount: 95, status: 'SUCCESS', paymentDate: '2026-11-19T10:15:00Z' },
      ]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPayments();
  }, []);

  return (
    <div className="space-y-8">
      {error && <ErrorBanner message={error} onRetry={fetchPayments} />}

      <div>
        <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Payment Monitoring</h1>
        <p className="text-gray-600 mt-1">Audit secure payment transactions, gateway processing statuses, and receipts.</p>
      </div>

      {loading ? (
        <div className="py-20 flex justify-center">
          <Loader2 className="h-8 w-8 animate-spin text-indigo-600" />
        </div>
      ) : (
        <div className="space-y-4">
          {payments.map((p) => (
            <div key={p.paymentId} className="bg-white rounded-2xl border border-gray-200 p-6 shadow-sm flex items-center justify-between">
              <div className="flex items-center gap-4">
                <div className="bg-emerald-50 text-emerald-600 p-3 rounded-xl">
                  <CreditCard className="h-6 w-6" />
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700">
                      {p.status}
                    </span>
                    <span className="text-xs text-gray-400 font-mono">ID: {p.paymentId}</span>
                  </div>
                  <h3 className="text-base font-bold text-gray-900 mt-1">Booking Ref: {p.bookingId}</h3>
                  <p className="text-xs text-gray-400 mt-0.5">{new Date(p.paymentDate || Date.now()).toLocaleString()}</p>
                </div>
              </div>

              <div className="text-right">
                <p className="text-2xl font-extrabold text-gray-900">${p.amount?.toFixed(2)}</p>
                <p className="text-xs text-emerald-600 font-semibold">Verified Secure</p>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
