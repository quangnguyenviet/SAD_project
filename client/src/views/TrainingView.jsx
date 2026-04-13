import { useState } from 'react'
import {
  BoxSelect,
  CheckCircle,
  Database,
  LayoutDashboard,
  PlaySquare,
  Type,
} from 'lucide-react'

const MODEL_OPTIONS = [
  {
    id: 'cccd-detect',
    icon: BoxSelect,
    title: 'Nhận dạng vùng CCCD',
    desc: 'Tìm vị trí thẻ CCCD trong ảnh lớn',
  },
  {
    id: 'field-detect',
    icon: LayoutDashboard,
    title: 'Nhận dạng trường thông tin',
    desc: 'Cắt các vùng Tên, Ngày sinh, Số ID...',
  },
  {
    id: 'ocr-text',
    icon: Type,
    title: 'Nhận dạng văn bản (OCR)',
    desc: 'Chuyển đổi hình ảnh cắt được thành Text',
  },
]

export default function TrainingView() {
  const [modelType, setModelType] = useState('cccd-detect')
  const [isTraining, setIsTraining] = useState(false)
  const [progress, setProgress] = useState(0)

  const startTraining = () => {
    setIsTraining(true)
    setProgress(0)
    const interval = setInterval(() => {
      setProgress((p) => {
        if (p >= 100) {
          clearInterval(interval)
          setIsTraining(false)
          return 100
        }
        return p + 2
      })
    }, 100)
  }

  return (
    <div className="mx-auto max-w-4xl">
      <h2 className="mb-6 text-2xl font-bold text-white">Huấn luyện Mô hình</h2>

      <div className="mb-6 overflow-hidden rounded-xl border border-gray-700 bg-gray-800">
        <div className="p-6">
          <h3 className="mb-4 text-lg font-medium text-white">1. Chọn loại mô hình</h3>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
            {MODEL_OPTIONS.map((model) => (
              <div
                key={model.id}
                onClick={() => !isTraining && setModelType(model.id)}
                className={`rounded-xl border-2 p-4 transition-all ${
                  modelType === model.id
                    ? 'border-indigo-500 bg-indigo-500/10'
                    : 'cursor-pointer border-gray-700 bg-gray-800 hover:border-gray-500'
                } ${isTraining ? 'cursor-not-allowed opacity-50' : ''}`}
              >
                <model.icon className={`mb-3 ${modelType === model.id ? 'text-indigo-400' : 'text-gray-400'}`} size={28} />
                <h4 className="mb-1 font-medium text-white">{model.title}</h4>
                <p className="text-sm text-gray-400">{model.desc}</p>
              </div>
            ))}
          </div>
        </div>

        <div className="border-t border-gray-700 p-6">
          <h3 className="mb-4 text-lg font-medium text-white">2. Cấu hình & Dữ liệu</h3>
          <div className="mb-6 flex items-center gap-4">
            <div className="flex flex-1 items-center justify-between rounded-lg border border-gray-700 bg-gray-900 p-3">
              <span className="text-gray-400">Dataset đang chọn:</span>
              <span className="flex items-center gap-2 font-medium text-white"><Database size={16} className="text-blue-400" /> CCCD_Dataset_v2 (1,240 ảnh)</span>
            </div>
            <div className="flex flex-1 items-center justify-between rounded-lg border border-gray-700 bg-gray-900 p-3">
              <span className="text-gray-400">Pre-trained weight:</span>
              <span className="font-medium text-white">YOLOv8-m</span>
            </div>
          </div>

          {!isTraining && progress === 0 ? (
            <button
              onClick={startTraining}
              className="flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-6 py-3 font-bold text-white shadow-lg transition-all hover:bg-indigo-700"
            >
              <PlaySquare size={20} /> Bắt đầu Huấn luyện
            </button>
          ) : (
            <div className="rounded-lg border border-gray-700 bg-gray-900 p-6">
              <div className="mb-2 flex justify-between text-sm">
                <span className="font-medium text-indigo-400">Đang huấn luyện Epoch {Math.floor(progress / 2)}/50...</span>
                <span className="text-white">{progress}%</span>
              </div>
              <div className="mb-4 h-2.5 w-full overflow-hidden rounded-full bg-gray-700">
                <div className="h-2.5 rounded-full bg-indigo-500 transition-all duration-300" style={{ width: `${progress}%` }} />
              </div>
              <div className="h-32 overflow-y-auto rounded bg-black p-3 font-mono text-xs text-gray-500">
                <p>Initializing training environment...</p>
                <p>Loading dataset CCCD_Dataset_v2...</p>
                <p>Starting Epoch 1...</p>
                {progress > 10 && <p className="text-green-400">Epoch 5: mAP50=0.45, loss=2.34</p>}
                {progress > 40 && <p className="text-green-400">Epoch 20: mAP50=0.72, loss=1.12</p>}
                {progress > 80 && <p className="text-green-400">Epoch 40: mAP50=0.91, loss=0.45</p>}
                {progress === 100 && <p className="text-gray-400">Evaluating best model...</p>}
              </div>

              {progress === 100 && (
                <div className="animate-fadeIn mt-4 rounded-lg border border-green-500/30 bg-green-500/10 p-4">
                  <h4 className="mb-3 flex items-center gap-2 font-bold text-green-400">
                    <CheckCircle size={20} /> Huấn luyện thành công!
                  </h4>
                  <p className="mb-4 text-sm text-gray-300">Mô hình đã đạt độ hội tụ tốt. Dưới đây là các chỉ số đánh giá trên tập Test:</p>
                  <div className="mb-4 grid grid-cols-3 gap-3 text-sm">
                    <div className="flex flex-col items-center rounded-lg border border-gray-700 bg-gray-900 p-3">
                      <span className="mb-1 text-xs text-gray-400">mAP@50</span>
                      <span className="text-lg font-bold text-white">0.945</span>
                    </div>
                    <div className="flex flex-col items-center rounded-lg border border-gray-700 bg-gray-900 p-3">
                      <span className="mb-1 text-xs text-gray-400">Precision</span>
                      <span className="text-lg font-bold text-white">0.921</span>
                    </div>
                    <div className="flex flex-col items-center rounded-lg border border-gray-700 bg-gray-900 p-3">
                      <span className="mb-1 text-xs text-gray-400">Recall</span>
                      <span className="text-lg font-bold text-white">0.963</span>
                    </div>
                  </div>
                  <div className="flex gap-3">
                    <button className="w-full rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-indigo-700">
                      Lưu & Triển khai API
                    </button>
                    <button className="w-full rounded-lg bg-gray-700 px-4 py-2 text-sm font-medium text-white transition-colors hover:bg-gray-600" onClick={() => setProgress(0)}>
                      Huấn luyện lại
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
