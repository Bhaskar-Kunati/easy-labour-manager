'use client';

import { useState, useEffect } from 'react';
import { apiClient } from '@/lib/api-client';
import { Calendar, MapPin, DollarSign, Loader2 } from 'lucide-react';
import ErrorBanner from '@/components/common/ErrorBanner';

export default function AdminBookingsPage() {
  const [bookings, setBookings] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchBookings = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiClient.get('/api/v1/admin/bookings');
      setBookings(res.data || []);
    } catch {
      setError('Unable to fetch bookings from booking-service. Displaying sample booking oversight records.');
      setBookings([
        { id: 'B-101', serviceTitle: 'Electrical Wiring', customerName: 'Sarah Jenkins', status: 'ACCEPTED', totalAmount: 120, address: '124 Main Street' },
        { id: 'B-102', serviceTitle: 'AC Maintenance', customerName: 'Michael Chang', status: 'COMPLETED', totalAmount: 95, address: '88 Park Avenue' },
      ]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchBookings();
  }, []);

  return (
    <div className="space-y-8">
      {error && <ErrorBanner message={error} onRetry={fetchBookings} />}

      <div>
        <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Global Booking Oversight</h1>
        <p className="text-gray-600 mt-1">Monitor all platform service bookings, customer appointments, and delivery statuses.</p>
      </div>

      {loading ? (
        <div className="py-20 flex justify-center">
          <Loader2 className="h-8 w-8 animate-spin text-indigo-600" />
        </div>
      ) : (
        <div className="space-y-4">
          {bookings.map((b) => (
            <div key={b.id || b.bookingId} className="bg-white rounded-2xl border border-gray-200 p-6 shadow-sm flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
              <div className="space-y-1.5">
                <div className="flex items-center gap-2">
                  <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                    b.status === 'COMPLETED' ? 'bg-emerald-50 text-emerald-700' : 'bg-blue-50 text-blue-700'
                  }`}>
                    {b.status}
                  </span>
                  <span className="text-xs text-gray-400 font-mono">ID: {b.id || b.bookingId}</span>
                </div>
                <h3 className="text-lg font-bold text-gray-900">{b.serviceTitle || 'Labor Service'}</h3>
                <p className="text-xs text-gray-500 flex items-center gap-1">
                  <MapPin className="h-3.5 w-3.5 text-gray-400" />
                  {b.address} • Customer: {b.customerName || 'Customer'}
                </p>
              </div>

              <div className="text-left md:text-right">
                <p className="text-2xl font-extrabold text-gray-900">${b.totalAmount || b.amount}</p>
                <p className="text-xs text-gray-400">Booking Amount</p>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
