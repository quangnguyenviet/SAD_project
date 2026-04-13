import { useState } from 'react'
import {
  Activity,
  BoxSelect,
  CheckCircle,
  Image as ImageIcon,
  Type,
  Upload,
  X,
} from 'lucide-react'

export default function ManagementView({ onAddNewData }) {
  const [subTab, setSubTab] = useState('vung')
  const [showModal, setShowModal] = useState(false)
  const [uploadState, setUploadState] = useState('idle')

  const handleSimulateUpload = () => {
    setUploadState('uploading')
    setTimeout(() => {
      setUploadState('done')
      setTimeout(() => {
        setShowModal(false)
        setUploadState('idle')
      }, 2000)
    }, 2500)
  }

  return (
    <div className="relative h-full">
      <h2 className="mb-6 text-2xl font-bold text-white">Quản lý Mẫu & Dữ liệu</h2>

      <div className="mb-6 flex border-b border-gray-700">
        <button
          className={`flex items-center gap-2 border-b-2 px-6 py-3 text-sm font-medium transition-colors ${subTab === 'vung' ? 'border-indigo-500 text-indigo-400' : 'border-transparent text-gray-400 hover:text-white'}`}
          onClick={() => setSubTab('vung')}
        >
          <BoxSelect size={18} /> Mẫu vùng chứa thông tin
        </button>
        <button
          className={`flex items-center gap-2 border-b-2 px-6 py-3 text-sm font-medium transition-colors ${subTab === 'text' ? 'border-indigo-500 text-indigo-400' : 'border-transparent text-gray-400 hover:text-white'}`}
          onClick={() => setSubTab('text')}
        >
          <Type size={18} /> Mẫu nhận dạng văn bản (OCR)
        </button>
      </div>

      <div className="mb-4 flex items-center justify-between">
        <p className="text-gray-400">Hiển thị {subTab === 'vung' ? '8' : '12'} tập dữ liệu đã gán nhãn.</p>
        <button
          onClick={() => {
            if (onAddNewData) {
              onAddNewData()
              return
            }
            setShowModal(true)
          }}
          className="flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 font-medium text-white shadow-lg transition-colors hover:bg-indigo-700"
        >
          <Upload size={18} /> Thêm dữ liệu mới
        </button>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 md:grid-cols-4">
        {[1, 2, 3, 4, 5, 6, 7, 8].map((i) => (
          <div key={i} className="group cursor-pointer overflow-hidden rounded-lg border border-gray-700 bg-gray-800 transition-colors hover:border-indigo-500">
            <div className="relative flex aspect-video items-center justify-center border-b border-gray-700 bg-gray-900">
              <ImageIcon className="text-gray-700" size={32} />
              <div
                className={`absolute border ${
                  subTab === 'vung' ? 'border-green-500 bg-green-500/20' : 'border-blue-500 bg-blue-500/20'
                }`}
                style={{ top: '20%', left: '10%', width: '80%', height: '60%' }}
              />
            </div>
            <div className="p-3">
              <h4 className="truncate text-sm font-medium text-white">batch_{i}_img_0{i}.jpg</h4>
              <div className="mt-1 flex justify-between text-xs text-gray-500">
                <span>{subTab === 'vung' ? '4 annotations' : 'Text: "NGUYEN VAN"'}</span>
                <span>2h ago</span>
              </div>
            </div>
          </div>
        ))}
      </div>

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm">
          <div className="animate-fadeIn w-full max-w-lg overflow-hidden rounded-xl border border-gray-700 bg-gray-800 shadow-2xl">
            <div className="flex items-center justify-between border-b border-gray-700 p-4">
              <h3 className="flex items-center gap-2 text-lg font-bold text-white">
                <Upload size={20} className="text-indigo-400" /> Tải lên dữ liệu mẫu
              </h3>
              <button onClick={() => setShowModal(false)} className="text-gray-400 transition-colors hover:text-white">
                <X size={24} />
              </button>
            </div>

            <div className="p-6">
              {uploadState === 'idle' && (
                <>
                  <div className="group flex cursor-pointer flex-col items-center justify-center rounded-lg border-2 border-dashed border-gray-600 bg-gray-900 p-8 text-center transition-colors hover:border-indigo-500">
                    <ImageIcon size={48} className="mb-4 text-gray-500 transition-colors group-hover:text-indigo-400" />
                    <p className="mb-1 font-medium text-white">Kéo thả thư mục ảnh hoặc file nén (.zip)</p>
                    <p className="text-sm text-gray-500">Hỗ trợ định dạng: JPG, PNG, COCO JSON, YOLO TXT</p>
                  </div>

                  <div className="mt-6 space-y-3">
                    <label className="block text-sm font-medium text-gray-300">Gán vào Dataset:</label>
                    <select className="w-full rounded-lg border border-gray-700 bg-gray-900 p-2.5 text-white outline-none focus:ring-2 focus:ring-indigo-500">
                      <option>CCCD_Dataset_v2 (Mặc định)</option>
                      <option>CCCD_Mat_Truoc_2024</option>
                      <option>+ Tạo Dataset mới</option>
                    </select>
                  </div>

                  <button
                    onClick={handleSimulateUpload}
                    className="mt-6 flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-4 py-2.5 font-bold text-white transition-colors hover:bg-indigo-700"
                  >
                    Bắt đầu tải lên
                  </button>
                </>
              )}

              {uploadState === 'uploading' && (
                <div className="flex flex-col items-center justify-center py-8 text-center">
                  <Activity size={48} className="mb-4 animate-spin text-indigo-500" />
                  <h4 className="mb-2 text-lg font-medium text-white">Đang xử lý tải lên...</h4>
                  <p className="mb-6 text-sm text-gray-400">Đang trích xuất file và kiểm tra định dạng nhãn</p>

                  <div className="mb-2 h-2 w-full overflow-hidden rounded-full bg-gray-700">
                    <div className="h-2 w-2/3 animate-pulse rounded-full bg-indigo-500" />
                  </div>
                  <span className="text-xs text-gray-500">68% - Khoảng 5 giây nữa</span>
                </div>
              )}

              {uploadState === 'done' && (
                <div className="flex flex-col items-center justify-center py-8 text-center">
                  <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-full bg-green-500/20">
                    <CheckCircle size={32} className="text-green-500" />
                  </div>
                  <h4 className="mb-2 text-lg font-bold text-white">Tải lên thành công!</h4>
                  <p className="text-sm text-gray-400">Đã thêm 152 ảnh và nhãn mới vào tập CCCD_Dataset_v2.</p>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
