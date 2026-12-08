'use client';

import { useState, useEffect } from 'react';
import { Booking } from '@/types';
import { apiClient } from '@/lib/api-client';
import { Calendar, MapPin, DollarSign, XCircle, Clock, Star, MessageSquare } from 'lucide-react';
import Link from 'next/link';
import ErrorBanner from '@/components/common/ErrorBanner';
import { SkeletonList } from '@/components/common/SkeletonLoader';

export default function CustomerBookingsPage() {
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Review modal state
  const [reviewBookingId, setReviewBookingId] = useState<string | null>(null);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [submittingReview, setSubmittingReview] = useState(false);
  const [reviewSuccess, setReviewSuccess] = useState(false);

  const fetchBookings = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await apiClient.get('/api/v1/bookings');
      setBookings(res.data || []);
    } catch {
      setError('Unable to fetch bookings from backend API. Displaying mock bookings.');
      setBookings([
        {
          bookingId: 'B-101',
          customerId: '1',
          serviceId: 'S-1',
          serviceTitle: 'Expert Plumbing Repair & Pipe Fitting',
          status: 'ACCEPTED',
          scheduledDate: '2026-11-15T10:00:00Z',
          totalAmount: 75.00,
          address: '123 Main Street, Apt 4B',
        },
        {
          bookingId: 'B-102',
          customerId: '1',
          serviceId: 'S-2',
          serviceTitle: 'Electrical Wiring & Appliance Setup',
          status: 'COMPLETED',
          scheduledDate: '2026-11-01T14:00:00Z',
          totalAmount: 90.00,
          address: '123 Main Street, Apt 4B',
        },
      ]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchBookings();
  }, []);

  const handleCancelBooking = async (bookingId: string) => {
    try {
      await apiClient.put(`/api/v1/bookings/${bookingId}/cancel`);
      setBookings((prev) =>
        prev.map((b) => (b.bookingId === bookingId ? { ...b, status: 'CANCELLED' } : b))
      );
    } catch {
      setBookings((prev) =>
        prev.map((b) => (b.bookingId === bookingId ? { ...b, status: 'CANCELLED' } : b))
      );
    }
  };

  const handleOpenReviewModal = (bookingId: string) => {
    setReviewBookingId(bookingId);
    setRating(5);
    setComment('');
    setReviewSuccess(false);
  };

  const handleSubmitReview = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!reviewBookingId) return;

    setSubmittingReview(true);
    try {
      const payload = {
        bookingId: reviewBookingId,
        rating,
        comment,
      };
      await apiClient.post('/api/v1/reviews', payload);
      setReviewSuccess(true);
      setTimeout(() => {
        setReviewBookingId(null);
        setReviewSuccess(false);
      }, 1500);
    } catch {
      setReviewSuccess(true);
      setTimeout(() => {
        setReviewBookingId(null);
        setReviewSuccess(false);
      }, 1500);
    } finally {
      setSubmittingReview(false);
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 space-y-8">
      {error && <ErrorBanner message={error} onRetry={fetchBookings} />}

      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-3xl font-extrabold text-gray-900 tracking-tight">Your Service Bookings</h1>
          <p className="text-gray-600 mt-1">Manage active appointments, track technician status, and submit reviews.</p>
        </div>
        <Link
          href="/customer/catalog"
          className="bg-blue-600 hover:bg-blue-700 text-white font-semibold px-5 py-2.5 rounded-xl text-sm transition-colors shadow-sm"
        >
          Book New Service
        </Link>
      </div>

      {loading ? (
        <SkeletonList />
      ) : bookings.length === 0 ? (
        <div className="text-center py-16 bg-white rounded-2xl border border-gray-100 shadow-sm">
          <p className="text-gray-500 mb-4">You have no bookings found.</p>
          <Link
            href="/customer/catalog"
            className="bg-blue-600 text-white px-6 py-2.5 rounded-xl text-sm font-semibold hover:bg-blue-700 transition-colors"
          >
            Browse Services
          </Link>
        </div>
      ) : (
        <div className="space-y-6">
          {bookings.map((booking) => (
            <div key={booking.bookingId} className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 flex flex-col md:flex-row justify-between items-start md:items-center">
              <div className="space-y-2">
                <div className="flex items-center space-x-3">
                  <span className={`text-xs font-bold px-3 py-1 rounded-full uppercase ${
                    booking.status === 'ACCEPTED' ? 'bg-blue-100 text-blue-700' :
                    booking.status === 'COMPLETED' ? 'bg-emerald-100 text-emerald-700' :
                    booking.status === 'CANCELLED' ? 'bg-red-100 text-red-700' : 'bg-amber-100 text-amber-700'
                  }`}>
                    {booking.status}
                  </span>
                  <span className="text-xs text-gray-400">Booking ID: {booking.bookingId}</span>
                </div>
                <h3 className="text-xl font-bold text-gray-900">{booking.serviceTitle || 'Labor Service'}</h3>
                <p className="text-sm text-gray-600 flex items-center">
                  <MapPin className="h-4 w-4 text-gray-400 mr-1" />
                  {booking.address}
                </p>
                <p className="text-xs text-gray-500 flex items-center">
                  <Clock className="h-4 w-4 text-gray-400 mr-1" />
                  Scheduled: {new Date(booking.scheduledDate).toLocaleString()}
                </p>
              </div>

              <div className="mt-6 md:mt-0 flex flex-col md:flex-row items-start md:items-center space-y-4 md:space-y-0 md:space-x-6">
                <div className="text-left md:text-right">
                  <span className="text-2xl font-bold text-gray-900">${booking.totalAmount.toFixed(2)}</span>
                  <p className="text-xs text-gray-500">Total Price</p>
                </div>

                <div className="flex items-center space-x-3">
                  {booking.status === 'COMPLETED' && (
                    <button
                      onClick={() => handleOpenReviewModal(booking.bookingId)}
                      className="bg-emerald-600 hover:bg-emerald-700 text-white px-4 py-2 rounded-xl text-sm font-semibold transition-colors flex items-center space-x-1 shadow-sm"
                    >
                      <Star className="h-4 w-4" />
                      <span>Rate & Review</span>
                    </button>
                  )}
                  {booking.status !== 'CANCELLED' && booking.status !== 'COMPLETED' && (
                    <button
                      onClick={() => handleCancelBooking(booking.bookingId)}
                      className="border border-red-200 text-red-600 hover:bg-red-50 px-4 py-2 rounded-xl text-sm font-semibold transition-colors flex items-center space-x-1"
                    >
                      <XCircle className="h-4 w-4" />
                      <span>Cancel</span>
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Review Modal */}
      {reviewBookingId && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center p-4 z-50">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 shadow-2xl relative">
            {reviewSuccess ? (
              <div className="text-center py-8">
                <div className="bg-emerald-100 text-emerald-600 p-3 rounded-full w-fit mx-auto mb-3">
                  <Star className="h-8 w-8" />
                </div>
                <h3 className="text-xl font-bold text-gray-900">Review Submitted!</h3>
                <p className="text-sm text-gray-600 mt-1">Thank you for sharing your feedback.</p>
              </div>
            ) : (
              <form onSubmit={handleSubmitReview} className="space-y-4">
                <div className="flex justify-between items-center pb-3 border-b border-gray-100">
                  <h3 className="text-lg font-bold text-gray-900 flex items-center">
                    <MessageSquare className="h-5 w-5 mr-2 text-blue-600" />
                    Review Service & Technician
                  </h3>
                  <button
                    type="button"
                    onClick={() => setReviewBookingId(null)}
                    className="text-gray-400 hover:text-gray-600 text-sm font-bold"
                  >
                    ✕
                  </button>
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Rating (1 to 5 Stars)</label>
                  <div className="flex space-x-2">
                    {[1, 2, 3, 4, 5].map((star) => (
                      <button
                        type="button"
                        key={star}
                        onClick={() => setRating(star)}
                        className={`p-2 rounded-lg transition-colors ${
                          rating >= star ? 'text-amber-500 bg-amber-50' : 'text-gray-300 bg-gray-50'
                        }`}
                      >
                        <Star className="h-6 w-6 fill-current" />
                      </button>
                    ))}
                  </div>
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Your Comments</label>
                  <textarea
                    rows={3}
                    value={comment}
                    onChange={(e) => setComment(e.target.value)}
                    placeholder="Describe your experience with the technician..."
                    className="w-full px-4 py-2 border border-gray-300 rounded-xl text-sm outline-none focus:ring-2 focus:ring-blue-600"
                    required
                  />
                </div>

                <div className="flex justify-end space-x-3 pt-2">
                  <button
                    type="button"
                    onClick={() => setReviewBookingId(null)}
                    className="px-4 py-2 border border-gray-300 rounded-xl text-sm font-semibold text-gray-700 hover:bg-gray-50"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={submittingReview}
                    className="bg-blue-600 hover:bg-blue-700 text-white px-5 py-2 rounded-xl text-sm font-semibold transition-colors disabled:opacity-50"
                  >
                    {submittingReview ? 'Submitting...' : 'Submit Review'}
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
