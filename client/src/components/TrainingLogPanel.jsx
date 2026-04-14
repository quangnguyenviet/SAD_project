import { Activity, Eye } from 'lucide-react'

export default function TrainingLogPanel({
  jobId,
  progress,
  isLogRoute,
  onBack,
  onShowResult,
}) {
  return (
    <div className="rounded-xl border border-gray-700 bg-gray-800 p-6">
      <h3 className="mb-3 text-lg font-semibold text-white">Theo dõi tiến trình huấn luyện</h3>

      {isLogRoute && (
        <div className="mb-3 flex items-center justify-between">
          <button
            type="button"
            onClick={onBack}
            className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-sm text-gray-200 hover:bg-gray-800"
          >
            ← Quay lại màn hình huấn luyện
          </button>
          <p className="text-xs text-gray-500">Trang log riêng để reload không mất tiến trình</p>
        </div>
      )}

      <div className="mb-2 flex items-center justify-between text-sm">
        <span className="text-indigo-400">Job #{jobId} - {progress?.status || 'QUEUED'}</span>
        <span className="text-white">{progress?.progressPercent ?? 0}%</span>
      </div>

      <div className="mb-4 h-2.5 w-full overflow-hidden rounded-full bg-gray-700">
        <div
          className="h-2.5 rounded-full bg-indigo-500 transition-all"
          style={{ width: `${progress?.progressPercent ?? 0}%` }}
        />
      </div>

      <p className="mb-2 text-sm text-gray-400">
        Epoch: {progress?.currentEpoch ?? 0}
      </p>

      <div className="h-64 overflow-y-auto rounded bg-black p-3 font-mono text-xs text-gray-300">
        {(progress?.logs || []).map((line, idx) => (
          <p key={idx}>{line}</p>
        ))}
        {!progress && (
          <p className="flex items-center gap-2 text-gray-500">
            <Activity size={14} className="animate-spin" /> Đang tải tiến trình...
          </p>
        )}
      </div>

      {progress?.status === 'COMPLETED' && (
        <button
          type="button"
          onClick={onShowResult}
          className="mt-4 flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-white hover:bg-indigo-700"
        >
          <Eye size={16} /> Xem kết quả chi tiết
        </button>
      )}
    </div>
  )
}
