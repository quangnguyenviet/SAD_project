import {
  BarChart3,
  BrainCircuit,
  Database,
  PlaySquare,
  ScanText,
} from 'lucide-react'

export default function Sidebar({ activeTab, onChangeTab }) {
  const isManagementActive = activeTab === 'management' || activeTab === 'data-labeling'

  return (
    <div className="flex w-64 flex-col border-r border-gray-800 bg-gray-950">
      <div className="p-6">
        <div className="flex items-center gap-3 text-indigo-400">
          <ScanText size={28} />
          <h1 className="text-xl font-bold tracking-tight text-white">
            ID-Vision <span className="ml-1 rounded-full bg-indigo-600 px-2 py-0.5 text-xs text-white">AI</span>
          </h1>
        </div>
      </div>

      <nav className="mt-4 flex-1 space-y-2 px-4">
        <p className="mb-2 px-3 text-xs font-semibold uppercase tracking-wider text-gray-500">Workspace</p>

        <button
          onClick={() => onChangeTab('management')}
          className={`w-full rounded-lg px-3 py-2.5 text-left transition-colors ${isManagementActive ? 'bg-gray-800 text-white' : 'text-gray-400 hover:bg-gray-800/50 hover:text-gray-200'}`}
        >
          <span className="flex items-center gap-3"><Database size={18} /> Quản lý Mẫu</span>
        </button>

        <button
          onClick={() => onChangeTab('training')}
          className={`w-full rounded-lg px-3 py-2.5 text-left transition-colors ${activeTab === 'training' ? 'bg-gray-800 text-white' : 'text-gray-400 hover:bg-gray-800/50 hover:text-gray-200'}`}
        >
          <span className="flex items-center gap-3"><BrainCircuit size={18} /> Huấn luyện Mô hình</span>
        </button>

        <p className="mb-2 mt-6 px-3 text-xs font-semibold uppercase tracking-wider text-gray-500">Triển khai</p>

        <button
          onClick={() => onChangeTab('inference')}
          className={`w-full rounded-lg px-3 py-2.5 text-left transition-colors ${activeTab === 'inference' ? 'border border-indigo-500/30 bg-indigo-600/20 text-indigo-400' : 'text-gray-400 hover:bg-gray-800/50 hover:text-gray-200'}`}
        >
          <span className="flex items-center gap-3"><PlaySquare size={18} /> Đọc & Xuất Thông tin</span>
        </button>

        <button
          onClick={() => onChangeTab('statistics')}
          className={`w-full rounded-lg px-3 py-2.5 text-left transition-colors ${activeTab === 'statistics' ? 'bg-gray-800 text-white' : 'text-gray-400 hover:bg-gray-800/50 hover:text-gray-200'}`}
        >
          <span className="flex items-center gap-3"><BarChart3 size={18} /> Thống kê</span>
        </button>
      </nav>

      <div className="border-t border-gray-800 p-4">
        <div className="flex items-center gap-3 px-3 py-2">
          <div className="flex h-8 w-8 items-center justify-center rounded-full bg-gradient-to-r from-blue-500 to-indigo-600 text-sm font-bold">
            AD
          </div>
          <div>
            <p className="text-sm font-medium">Admin User</p>
            <p className="text-xs text-gray-500">Premium Plan</p>
          </div>
        </div>
      </div>
    </div>
  )
}
