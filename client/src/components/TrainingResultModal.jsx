import { useEffect, useState } from 'react'
import { X } from 'lucide-react'
import { getTrainingModelResults, getTrainingResultImageUrl } from '../api/trainingApi'

export default function TrainingResultModal({ modelId, onClose }) {
  const [loading, setLoading] = useState(true)
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    const load = async () => {
      try {
        setLoading(true)
        const response = await getTrainingModelResults(modelId, 24)
        setData(response)
      } catch (err) {
        setError(err.message || 'Không tải được kết quả')
      } finally {
        setLoading(false)
      }
    }

    load()
  }, [modelId])

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm">
      <div className="flex max-h-[90vh] w-full max-w-6xl flex-col overflow-hidden rounded-xl border border-gray-700 bg-gray-900 shadow-2xl">
        <div className="flex items-center justify-between border-b border-gray-700 p-4">
          <div>
            <h3 className="text-lg font-bold text-white">Kết quả chi tiết model</h3>
            {data && (
              <p className="text-xs text-gray-400">
                Dataset Version: {data.datasetVersionName} · Path: {data.storageUrl}
              </p>
            )}
          </div>
          <button onClick={onClose} className="text-gray-400 hover:text-white">
            <X size={24} />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-4">
          {loading && <p className="text-gray-400">Đang tải dữ liệu...</p>}
          {error && <p className="text-red-400">{error}</p>}

          {data && (
            data.images.length > 0 ? (
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 md:grid-cols-3 xl:grid-cols-4">
                {data.images.map((item) => (
                  <a
                    key={`${item.split}-${item.fileName}-${item.imageUrl}`}
                    href={getTrainingResultImageUrl(data.modelId, item.imageUrl)}
                    target="_blank"
                    rel="noreferrer"
                    className="group overflow-hidden rounded-lg border border-gray-700 bg-gray-800 transition-colors hover:border-indigo-500"
                  >
                    <div className="aspect-square bg-black">
                      <img
                        src={getTrainingResultImageUrl(data.modelId, item.imageUrl)}
                        alt={item.fileName}
                        className="h-full w-full object-cover"
                        loading="lazy"
                      />
                    </div>
                    <div className="p-3">
                      <p className="truncate text-sm font-medium text-white">{item.fileName}</p>
                      <p className="text-xs text-gray-400">Split: {item.split}</p>
                    </div>
                  </a>
                ))}
              </div>
            ) : (
              <div className="rounded-lg border border-dashed border-gray-700 p-6 text-center text-gray-400">
                Không tìm thấy ảnh trong thư mục kết quả.
              </div>
            )
          )}
        </div>
      </div>
    </div>
  )
}
