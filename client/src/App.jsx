import { useState } from 'react'
import Sidebar from './layout/Sidebar'
import TopHeader from './layout/TopHeader'
import DataLabelingView from './views/DataLabelingView'
import InferenceView from './views/InferenceView'
import ManagementView from './views/ManagementView'
import StatisticsView from './views/StatisticsView'
import TrainingView from './views/TrainingView'

export default function App() {
  const [activeTab, setActiveTab] = useState('inference')

  return (
    <div className="flex h-screen overflow-hidden bg-gray-900 font-sans text-gray-100">
      <Sidebar activeTab={activeTab} onChangeTab={setActiveTab} />

      <div className="flex h-full flex-1 flex-col overflow-hidden">
        <TopHeader />

        <main className="flex-1 overflow-y-auto bg-[#0B0F19] p-8">
          {activeTab === 'inference' && <InferenceView />}
          {activeTab === 'training' && <TrainingView />}
          {activeTab === 'management' && <ManagementView onAddNewData={() => setActiveTab('data-labeling')} />}
          {activeTab === 'data-labeling' && <DataLabelingView onBack={() => setActiveTab('management')} />}
          {activeTab === 'statistics' && <StatisticsView />}
        </main>
      </div>
    </div>
  )
}
