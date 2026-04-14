import {
  BarChart3,
  BrainCircuit,
  Database,
  PlaySquare,
  ScanText,
} from 'lucide-react'
import { NavLink, useLocation } from 'react-router-dom'

export default function Sidebar() {
  const location = useLocation()
  const isManagementActive = location.pathname === '/management' || location.pathname === '/data-labeling'

  const navButtonClass = ({ isActive }) =>
    `w-full rounded-lg px-3 py-2.5 text-left transition-colors ${isActive ? 'bg-gray-800 text-white' : 'text-gray-400 hover:bg-gray-800/50 hover:text-gray-200'}`

  const managementClass =
    `w-full rounded-lg px-3 py-2.5 text-left transition-colors ${isManagementActive ? 'bg-gray-800 text-white' : 'text-gray-400 hover:bg-gray-800/50 hover:text-gray-200'}`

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

        <NavLink to="/management" className={managementClass}>
          <span className="flex items-center gap-3"><Database size={18} /> Quản lý Mẫu</span>
        </NavLink>

        <NavLink to="/training" className={navButtonClass}>
          <span className="flex items-center gap-3"><BrainCircuit size={18} /> Huấn luyện Mô hình</span>
        </NavLink>

        <p className="mb-2 mt-6 px-3 text-xs font-semibold uppercase tracking-wider text-gray-500">Triển khai</p>

        <NavLink to="/inference" className={({ isActive }) => `w-full rounded-lg px-3 py-2.5 text-left transition-colors ${isActive ? 'border border-indigo-500/30 bg-indigo-600/20 text-indigo-400' : 'text-gray-400 hover:bg-gray-800/50 hover:text-gray-200'}`}>
          <span className="flex items-center gap-3"><PlaySquare size={18} /> Đọc & Xuất Thông tin</span>
        </NavLink>

        <NavLink to="/statistics" className={navButtonClass}>
          <span className="flex items-center gap-3"><BarChart3 size={18} /> Thống kê</span>
        </NavLink>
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
