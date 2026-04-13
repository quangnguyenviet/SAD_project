import { useState } from 'react'
import {
  Activity,
  BrainCircuit,
  CheckCircle2,
  Image as ImageIcon,
  ScanText,
  Settings,
  Upload,
} from 'lucide-react'

const mockExtractions = {
  idNumber: '079099001234',
  fullName: 'NGUYỄN VĂN A',
  dob: '01/01/1999',
  gender: 'Nam',
  nationality: 'Việt Nam',
  hometown: 'Quận 1, TP. Hồ Chí Minh',
  address: 'Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh',
  expiry: '01/01/2039',
}

export default function InferenceView() {
  const [isAnalyzing, setIsAnalyzing] = useState(false)
  const [result, setResult] = useState(null)

  const handleUpload = () => {
    setIsAnalyzing(true)
    setResult(null)
    setTimeout(() => {
      setIsAnalyzing(false)
      setResult(mockExtractions)
    }, 2000)
  }

  return (
    <div className="flex h-full flex-col gap-6">
      <div className="flex items-center justify-between">
        <h2 className="text-2xl font-bold text-white">Đọc & Xuất Thông Tin CCCD</h2>
        <button className="flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-white transition-colors hover:bg-indigo-700">
          <Settings size={18} /> Cấu hình API
        </button>
      </div>

      <div className="grid h-full grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="flex flex-col rounded-xl border border-gray-700 bg-gray-800 p-4">
          <h3 className="mb-4 flex items-center gap-2 text-lg font-medium text-gray-300">
            <ImageIcon size={20} className="text-indigo-400" /> Ảnh đầu vào
          </h3>

          <div className="group relative flex flex-1 flex-col items-center justify-center overflow-hidden rounded-lg border-2 border-dashed border-gray-600 bg-gray-900 p-6 transition-colors hover:border-indigo-500">
            {!result && !isAnalyzing ? (
              <>
                <Upload size={48} className="mb-4 text-gray-500 transition-colors group-hover:text-indigo-400" />
                <p className="font-medium text-gray-300">Kéo thả ảnh CCCD vào đây</p>
                <p className="mt-2 text-sm text-gray-500">hoặc click để chọn file (JPG, PNG)</p>
                <button
                  onClick={handleUpload}
                  className="mt-6 rounded-full bg-gray-700 px-6 py-2 font-medium text-white transition-colors hover:bg-gray-600"
                >
                  Chọn File Mẫu
                </button>
              </>
            ) : (
              <div className="relative flex h-full w-full flex-col items-center justify-center">
                <div className="relative aspect-[1.6/1] w-full max-w-md rounded-xl bg-gradient-to-br from-blue-100 to-blue-200 p-4 shadow-2xl">
                  <div className="absolute left-4 top-4 h-24 w-20 rounded-md border-2 border-green-500 bg-gray-300" title="Ảnh đại diện" />
                  <div className="absolute right-4 top-4 border-2 border-yellow-500 p-1 text-xs font-bold text-gray-800">CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</div>
                  <div className="absolute right-12 top-12 border-2 border-blue-500 p-1 text-sm font-bold text-red-600">CĂN CƯỚC CÔNG DÂN</div>
                  <div className="absolute bottom-6 left-28 w-2/3 border-2 border-purple-500 p-1 text-xs text-gray-800">Nơi cư trú: Phường Bến Nghé...</div>
                  <div className="absolute bottom-12 left-28 border-2 border-purple-500 p-1 text-xs text-gray-800">Họ và tên: NGUYỄN VĂN A</div>

                  {isAnalyzing && (
                    <div className="animate-scan absolute left-0 top-0 h-1 w-full bg-blue-500 shadow-[0_0_15px_#3b82f6]" />
                  )}
                </div>
                {isAnalyzing && (
                  <div className="absolute inset-0 flex flex-col items-center justify-center rounded-lg bg-gray-900/60 backdrop-blur-sm">
                    <BrainCircuit size={48} className="mb-4 animate-pulse text-indigo-500" />
                    <p className="font-medium text-indigo-400">Model đang phân tích vùng và văn bản...</p>
                  </div>
                )}
              </div>
            )}
          </div>
          {result && (
            <button
              onClick={() => setResult(null)}
              className="mt-4 flex items-center justify-center gap-2 text-sm text-gray-400 hover:text-white"
            >
              Xóa ảnh và thử lại
            </button>
          )}
        </div>

        <div className="flex flex-col rounded-xl border border-gray-700 bg-gray-800 p-4">
          <h3 className="mb-4 flex items-center gap-2 text-lg font-medium text-gray-300">
            <ScanText size={20} className="text-green-400" /> Kết quả trích xuất
          </h3>

          <div className="flex-1 overflow-y-auto rounded-lg border border-gray-700 bg-gray-900 p-4 font-mono text-sm">
            {isAnalyzing ? (
              <div className="flex h-full items-center justify-center gap-2 text-gray-500">
                <Activity className="animate-spin" size={20} /> Đang chạy model OCR...
              </div>
            ) : result ? (
              <div className="space-y-4">
                <div className="mb-2 flex items-center justify-between border-b border-gray-700 pb-2">
                  <span className="flex items-center gap-2 text-green-400"><CheckCircle2 size={16} /> Độ tin cậy (Confidence): 98.5%</span>
                  <span className="text-xs text-gray-500">Thời gian: 1.2s</span>
                </div>
                {Object.entries(result).map(([key, value]) => (
                  <div key={key} className="flex flex-col gap-2 border-b border-gray-800 pb-2 sm:flex-row sm:items-center sm:gap-4">
                    <span className="w-32 shrink-0 text-indigo-300">{key}:</span>
                    <span className="w-full rounded bg-gray-800 px-2 py-1 font-medium text-white">{value}</span>
                  </div>
                ))}
              </div>
            ) : (
              <div className="flex h-full items-center justify-center text-gray-600">Kết quả sẽ hiển thị ở đây</div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
