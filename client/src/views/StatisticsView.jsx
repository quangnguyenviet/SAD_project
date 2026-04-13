import { BarChart3 } from 'lucide-react'

const STATS = [
  { title: 'Tổng Mẫu (Vùng)', value: '15,240', color: 'text-blue-400' },
  { title: 'Tổng Mẫu (Văn bản)', value: '89,100', color: 'text-green-400' },
  { title: 'Mô hình đã học', value: '12', color: 'text-purple-400' },
  { title: 'Lượt Inference / Ngày', value: '4,521', color: 'text-yellow-400' },
]

export default function StatisticsView() {
  return (
    <div>
      <h2 className="mb-6 text-2xl font-bold text-white">Thống kê Hệ thống</h2>
      <div className="mb-8 grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-4">
        {STATS.map((stat) => (
          <div key={stat.title} className="rounded-xl border border-gray-700 bg-gray-800 p-6">
            <p className="mb-2 text-sm font-medium text-gray-400">{stat.title}</p>
            <p className={`text-3xl font-bold ${stat.color}`}>{stat.value}</p>
          </div>
        ))}
      </div>
      <div className="flex h-64 items-center justify-center rounded-xl border border-gray-700 bg-gray-800 p-6">
        <div className="text-center text-gray-500">
          <BarChart3 size={48} className="mx-auto mb-4 opacity-50" />
          <p>Khu vực biểu đồ (Độ chính xác mô hình theo thời gian)</p>
        </div>
      </div>
    </div>
  )
}
