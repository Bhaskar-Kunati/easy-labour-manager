'use client';

import { useState, useEffect } from 'react';
import { apiClient } from '@/lib/api-client';
import { Users, Mail, Phone, Shield, Loader2 } from 'lucide-react';
import ErrorBanner from '@/components/common/ErrorBanner';

export default function AdminCustomersPage() {
  const [customers, setCustomers] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchCustomers = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiClient.get('/api/v1/admin/customers');
      setCustomers(res.data || []);
    } catch {
      setError('Unable to fetch customers from user-service. Displaying sample customer records.');
      setCustomers([
        { id: 'C-101', name: 'Sarah Jenkins', email: 'sarah.j@example.com', phoneNumber: '+1 (555) 234-5678', status: 'ACTIVE' },
        { id: 'C-102', name: 'Michael Chang', email: 'm.chang@example.com', phoneNumber: '+1 (555) 876-5432', status: 'ACTIVE' },
        { id: 'C-103', name: 'Emily Watson', email: 'emily.w@example.com', phoneNumber: '+1 (555) 345-6789', status: 'VERIFIED' },
      ]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchCustomers();
  }, []);

  return (
    <div className="space-y-8">
      {error && <ErrorBanner message={error} onRetry={fetchCustomers} />}

      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Customer Management</h1>
          <p className="text-gray-600 mt-1">View and manage registered platform customers and their account status.</p>
        </div>
      </div>

      {loading ? (
        <div className="py-20 flex justify-center">
          <Loader2 className="h-8 w-8 animate-spin text-indigo-600" />
        </div>
      ) : (
        <div className="bg-white rounded-2xl border border-gray-100 shadow-sm overflow-hidden">
          <table className="min-w-full divide-y divide-gray-200">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-4 text-left text-xs font-bold text-gray-500 uppercase tracking-wider">Customer</th>
                <th className="px-6 py-4 text-left text-xs font-bold text-gray-500 uppercase tracking-wider">Email</th>
                <th className="px-6 py-4 text-left text-xs font-bold text-gray-500 uppercase tracking-wider">Phone</th>
                <th className="px-6 py-4 text-left text-xs font-bold text-gray-500 uppercase tracking-wider">Status</th>
              </tr>
            </thead>
            <tbody className="bg-white divide-y divide-gray-200 text-sm">
              {customers.map((c) => (
                <tr key={c.id} className="hover:bg-gray-50/50 transition-colors">
                  <td className="px-6 py-4 whitespace-nowrap font-bold text-gray-900 flex items-center gap-2">
                    <Users className="h-4 w-4 text-indigo-600" />
                    {c.name || 'Customer ' + c.id}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-gray-600 flex items-center gap-1.5">
                    <Mail className="h-4 w-4 text-gray-400" />
                    {c.email}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-gray-600">
                    <div className="flex items-center gap-1.5">
                      <Phone className="h-4 w-4 text-gray-400" />
                      {c.phoneNumber}
                    </div>
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-700">
                      {c.status || 'ACTIVE'}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
