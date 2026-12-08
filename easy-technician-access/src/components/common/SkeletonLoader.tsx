export function SkeletonCard() {
  return (
    <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 animate-pulse">
      <div className="flex justify-between items-start mb-4">
        <div className="h-6 w-24 bg-gray-200 rounded-full"></div>
        <div className="h-6 w-16 bg-gray-200 rounded"></div>
      </div>
      <div className="h-6 w-3/4 bg-gray-200 rounded mb-2"></div>
      <div className="h-4 w-full bg-gray-200 rounded mb-1"></div>
      <div className="h-4 w-5/6 bg-gray-200 rounded mb-6"></div>
      <div className="pt-4 border-t border-gray-100 flex items-center justify-between">
        <div className="h-4 w-20 bg-gray-200 rounded"></div>
        <div className="h-9 w-28 bg-gray-200 rounded-xl"></div>
      </div>
    </div>
  );
}

export function SkeletonList() {
  return (
    <div className="space-y-4 animate-pulse">
      {[1, 2, 3].map((i) => (
        <div key={i} className="bg-white rounded-2xl shadow-sm border border-gray-100 p-6 flex items-center justify-between">
          <div className="space-y-3 flex-1">
            <div className="flex items-center space-x-3">
              <div className="h-5 w-20 bg-gray-200 rounded-full"></div>
              <div className="h-4 w-32 bg-gray-200 rounded"></div>
            </div>
            <div className="h-6 w-1/2 bg-gray-200 rounded"></div>
            <div className="h-4 w-1/3 bg-gray-200 rounded"></div>
          </div>
          <div className="h-10 w-24 bg-gray-200 rounded-xl"></div>
        </div>
      ))}
    </div>
  );
}

export function SkeletonProfile() {
  return (
    <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-8 animate-pulse space-y-6">
      <div className="flex items-center space-x-4">
        <div className="h-16 w-16 bg-gray-200 rounded-full"></div>
        <div className="space-y-2">
          <div className="h-6 w-48 bg-gray-200 rounded"></div>
          <div className="h-4 w-36 bg-gray-200 rounded"></div>
        </div>
      </div>
      <div className="space-y-4 pt-4 border-t border-gray-100">
        <div className="h-5 w-32 bg-gray-200 rounded"></div>
        <div className="h-12 w-full bg-gray-200 rounded-xl"></div>
        <div className="h-12 w-full bg-gray-200 rounded-xl"></div>
      </div>
    </div>
  );
}
