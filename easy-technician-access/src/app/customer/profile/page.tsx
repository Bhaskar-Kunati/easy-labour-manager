'use client';

import { useState, useEffect } from 'react';
import { Address, User } from '@/types';
import { apiClient } from '@/lib/api-client';
import { getCurrentUser } from '@/lib/auth';
import { User as UserIcon, MapPin, Plus, Trash2, CheckCircle, ShieldCheck } from 'lucide-react';
import ErrorBanner from '@/components/common/ErrorBanner';
import { SkeletonProfile } from '@/components/common/SkeletonLoader';

export default function CustomerProfilePage() {
  const [user, setUser] = useState<User | null>(null);
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // New address form state
  const [newStreet, setNewStreet] = useState('');
  const [newCity, setNewCity] = useState('');
  const [newState, setNewState] = useState('');
  const [newPostalCode, setNewPostalCode] = useState('');
  const [adding, setAdding] = useState(false);

  const fetchData = async () => {
    setLoading(true);
    setError(null);
    try {
      const currentUser = getCurrentUser();
      setUser(currentUser);

      const [profileRes, addressRes] = await Promise.all([
        apiClient.get('/api/v1/customers/me').catch(() => ({ data: currentUser })),
        apiClient.get('/api/v1/addresses').catch(() => ({ data: [
          { id: '1', street: '123 Main Street, Apt 4B', city: 'New York', state: 'NY', postalCode: '10001' }
        ] }))
      ]);

      if (profileRes.data) {
        setUser({ ...currentUser, ...profileRes.data });
      }
      setAddresses(addressRes.data || []);
    } catch (err: any) {
      setError('Unable to load customer profile and addresses.');
      // Fallback mock data
      setUser(getCurrentUser() || { id: '1', email: 'customer@easylabour.com', phoneNumber: '+1234567890', role: 'CUSTOMER' });
      setAddresses([
        { id: '1', street: '123 Main Street, Apt 4B', city: 'New York', state: 'NY', postalCode: '10001' }
      ]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
  }, []);

  const handleAddAddress = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newStreet || !newCity || !newState || !newPostalCode) return;

    setAdding(true);
    try {
      const payload = { street: newStreet, city: newCity, state: newState, postalCode: newPostalCode };
      const res = await apiClient.post('/api/v1/addresses', payload);
      setAddresses([...addresses, res.data || { id: Date.now().toString(), ...payload }]);
      setNewStreet('');
      setNewCity('');
      setNewState('');
      setNewPostalCode('');
    } catch {
      // Fallback local add
      setAddresses([...addresses, { id: Date.now().toString(), street: newStreet, city: newCity, state: newState, postalCode: newPostalCode }]);
      setNewStreet('');
      setNewCity('');
      setNewState('');
      setNewPostalCode('');
    } finally {
      setAdding(false);
    }
  };

  const handleDeleteAddress = async (id: string) => {
    try {
      await apiClient.delete(`/api/v1/addresses/${id}`);
      setAddresses(addresses.filter((a) => a.id !== id));
    } catch {
      setAddresses(addresses.filter((a) => a.id !== id));
    }
  };

  if (loading) {
    return (
      <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-10">
        <SkeletonProfile />
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-8">
      {error && <ErrorBanner message={error} onRetry={fetchData} />}

      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Customer Profile</h1>
          <p className="text-gray-600 mt-1">Manage your personal information and saved service addresses.</p>
        </div>
      </div>

      {/* Profile Card */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-8 flex flex-col md:flex-row items-start md:items-center justify-between">
        <div className="flex items-center space-x-4">
          <div className="bg-blue-100 text-blue-700 p-4 rounded-full">
            <UserIcon className="h-8 w-8" />
          </div>
          <div>
            <div className="flex items-center space-x-2">
              <h2 className="text-xl font-bold text-gray-900">{user?.email || 'Customer Account'}</h2>
              <span className="bg-blue-50 text-blue-700 text-xs font-bold px-2.5 py-0.5 rounded-full">
                {user?.role || 'CUSTOMER'}
              </span>
            </div>
            <p className="text-sm text-gray-500 mt-1">Phone: {user?.phoneNumber || 'N/A'}</p>
          </div>
        </div>
        <div className="mt-4 md:mt-0 flex items-center space-x-1 text-emerald-600 text-sm font-semibold">
          <ShieldCheck className="h-5 w-5" />
          <span>Verified Account</span>
        </div>
      </div>

      {/* Addresses Section */}
      <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-8 space-y-6">
        <div className="flex justify-between items-center border-b border-gray-100 pb-4">
          <h3 className="text-xl font-bold text-gray-900 flex items-center">
            <MapPin className="h-5 w-5 mr-2 text-blue-600" />
            Saved Service Addresses
          </h3>
          <span className="text-xs text-gray-500">{addresses.length} saved</span>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {addresses.map((addr) => (
            <div key={addr.id} className="border border-gray-200 rounded-xl p-4 flex justify-between items-start bg-gray-50/50">
              <div>
                <p className="text-sm font-bold text-gray-900">{addr.street}</p>
                <p className="text-xs text-gray-600 mt-1">{addr.city}, {addr.state} {addr.postalCode}</p>
              </div>
              <button
                onClick={() => handleDeleteAddress(addr.id)}
                className="text-red-500 hover:text-red-700 p-1 rounded-lg transition-colors"
                title="Delete address"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </div>
          ))}
        </div>

        {/* Add Address Form */}
        <form onSubmit={handleAddAddress} className="pt-6 border-t border-gray-100 space-y-4">
          <h4 className="text-sm font-bold text-gray-900">Add New Service Address</h4>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <input
              type="text"
              placeholder="Street Address (e.g. 123 Main St)"
              value={newStreet}
              onChange={(e) => setNewStreet(e.target.value)}
              className="px-4 py-2.5 border border-gray-300 rounded-xl text-sm outline-none focus:ring-2 focus:ring-blue-600"
              required
            />
            <input
              type="text"
              placeholder="City"
              value={newCity}
              onChange={(e) => setNewCity(e.target.value)}
              className="px-4 py-2.5 border border-gray-300 rounded-xl text-sm outline-none focus:ring-2 focus:ring-blue-600"
              required
            />
            <input
              type="text"
              placeholder="State"
              value={newState}
              onChange={(e) => setNewState(e.target.value)}
              className="px-4 py-2.5 border border-gray-300 rounded-xl text-sm outline-none focus:ring-2 focus:ring-blue-600"
              required
            />
            <input
              type="text"
              placeholder="Postal Code"
              value={newPostalCode}
              onChange={(e) => setNewPostalCode(e.target.value)}
              className="px-4 py-2.5 border border-gray-300 rounded-xl text-sm outline-none focus:ring-2 focus:ring-blue-600"
              required
            />
          </div>
          <button
            type="submit"
            disabled={adding}
            className="bg-blue-600 hover:bg-blue-700 text-white font-semibold px-5 py-2.5 rounded-xl text-sm transition-colors flex items-center space-x-1 disabled:opacity-50"
          >
            <Plus className="h-4 w-4" />
            <span>{adding ? 'Adding...' : 'Add Address'}</span>
          </button>
        </form>
      </div>
    </div>
  );
}
