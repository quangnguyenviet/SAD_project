import { Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import Sidebar from './layout/Sidebar'
import TopHeader from './layout/TopHeader'
import DataLabelingView from './views/DataLabelingView'
import InferenceView from './views/InferenceView'
import ManagementView from './views/ManagementView'
import StatisticsView from './views/StatisticsView'
import TrainingView from './views/TrainingView'

function AppLayout({ children }) {
  return (
    <div className="flex h-screen overflow-hidden bg-gray-900 font-sans text-gray-100">
      <Sidebar />

      <div className="flex h-full flex-1 flex-col overflow-hidden">
        <TopHeader />

        <main className="flex-1 overflow-y-auto bg-[#0B0F19] p-8">
          {children}
        </main>
      </div>
    </div>
  )
}

function ManagementPage() {
  const navigate = useNavigate()

  return <ManagementView onAddNewData={() => navigate('/data-labeling')} />
}

function DataLabelingPage() {
  const navigate = useNavigate()

  return <DataLabelingView onBack={() => navigate('/management')} />
}

export default function App() {
  return (
    <Routes>
      <Route
        path="/"
        element={<Navigate to="/inference" replace />}
      />
      <Route
        path="/inference"
        element={<AppLayout><InferenceView /></AppLayout>}
      />
      <Route
        path="/training"
        element={<AppLayout><TrainingView /></AppLayout>}
      />
      <Route
        path="/training/log/:jobId"
        element={<AppLayout><TrainingView /></AppLayout>}
      />
      <Route
        path="/management"
        element={<AppLayout><ManagementPage /></AppLayout>}
      />
      <Route
        path="/data-labeling"
        element={<AppLayout><DataLabelingPage /></AppLayout>}
      />
      <Route
        path="/statistics"
        element={<AppLayout><StatisticsView /></AppLayout>}
      />
      <Route
        path="*"
        element={<Navigate to="/inference" replace />}
      />
    </Routes>
  )
}
