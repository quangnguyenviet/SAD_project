import { useEffect, useMemo, useState } from 'react'
import { Activity, BoxSelect, PlaySquare, Type } from 'lucide-react'
import {
  getRoiArchitectures,
  getRoiDatasetVersions,
  getTrainingProgress,
  startRoiTraining,
} from '../api/trainingApi'

const MODEL_TYPES = [
  { id: 'OCR', icon: Type, title: 'OCR', desc: 'Nhận dạng văn bản' },
  { id: 'ROI', icon: BoxSelect, title: 'ROI', desc: 'Nhận dạng vùng thông tin' },
  { id: 'CARD', icon: BoxSelect, title: 'Card Detection', desc: 'Nhận diện thẻ CCCD' },
]

export default function TrainingView() {
  const [modelType, setModelType] = useState('ROI')
  const [step, setStep] = useState(1)
  const [architectures, setArchitectures] = useState([])
  const [selectedArchitecture, setSelectedArchitecture] = useState('')
  const [datasetName, setDatasetName] = useState('CCCD_Dataset_v2')
  const [existingVersions, setExistingVersions] = useState([])
  const [versionName, setVersionName] = useState(`roi_v_${Date.now()}`)
  const [trainRatio, setTrainRatio] = useState(0.7)
  const [validationRatio, setValidationRatio] = useState(0.2)
  const [testRatio, setTestRatio] = useState(0.1)
  const [imageSize, setImageSize] = useState(640)
  const [epochs, setEpochs] = useState(50)
  const [batchSize, setBatchSize] = useState(16)
  const [message, setMessage] = useState('')
  const [jobId, setJobId] = useState(null)
  const [progress, setProgress] = useState(null)
  const [isLoading, setIsLoading] = useState(false)

  const ratioSum = useMemo(
    () => Number(trainRatio) + Number(validationRatio) + Number(testRatio),
    [trainRatio, validationRatio, testRatio],
  )

  useEffect(() => {
    const load = async () => {
      try {
        const data = await getRoiArchitectures()
        setArchitectures(data)
        if (data.length > 0) {
          setSelectedArchitecture(data[0])
        }
      } catch (error) {
        setMessage(error.message)
      }
    }
    load()
  }, [])

  useEffect(() => {
    const loadVersions = async () => {
      try {
        const data = await getRoiDatasetVersions(datasetName)
        setExistingVersions(data)
      } catch {
        setExistingVersions([])
      }
    }

    if (datasetName) {
      loadVersions()
    }
  }, [datasetName])

  useEffect(() => {
    if (!jobId || step !== 5) {
      return
    }

    const interval = setInterval(async () => {
      try {
        const state = await getTrainingProgress(jobId)
        setProgress(state)
        if (state.status === 'COMPLETED' || state.status === 'FAILED') {
          clearInterval(interval)
        }
      } catch (error) {
        setMessage(error.message)
      }
    }, 1000)

    return () => clearInterval(interval)
  }, [jobId, step])

  const handleStartTraining = async () => {
    if (Math.abs(ratioSum - 1) > 0.001) {
      setMessage('Tổng train/validation/test phải bằng 1.0')
      return
    }

    try {
      setIsLoading(true)
      setMessage('Đang tạo dataset version và gửi request huấn luyện...')
      const response = await startRoiTraining({
        datasetName,
        datasetVersionName: versionName,
        trainRatio: Number(trainRatio),
        validationRatio: Number(validationRatio),
        testRatio: Number(testRatio),
        imageSize: Number(imageSize),
        modelArchitecture: selectedArchitecture,
        epochs: Number(epochs),
        batchSize: Number(batchSize),
      })
      setJobId(response.jobId)
      setStep(5)
      setMessage('Đã bắt đầu training job.')
    } catch (error) {
      setMessage(error.message)
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <h2 className="text-2xl font-bold text-white">Huấn luyện Mô hình</h2>

      {step !== 5 && (
        <div className="rounded-xl border border-gray-700 bg-gray-800 p-6">
          <p className="mb-4 text-sm text-gray-400">Bước {step}/4</p>

          {step === 1 && (
            <div className="space-y-4">
              <h3 className="text-lg font-semibold text-white">1. Chọn loại mô hình</h3>
              <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
                {MODEL_TYPES.map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setModelType(item.id)}
                    className={`rounded-xl border-2 p-4 text-left ${
                      modelType === item.id ? 'border-indigo-500 bg-indigo-500/10' : 'border-gray-700 bg-gray-900'
                    }`}
                  >
                    <item.icon size={22} className="mb-2 text-indigo-400" />
                    <p className="font-semibold text-white">{item.title}</p>
                    <p className="text-sm text-gray-400">{item.desc}</p>
                  </button>
                ))}
              </div>
              <button
                type="button"
                className="rounded-lg bg-indigo-600 px-4 py-2 text-white disabled:opacity-60"
                onClick={() => setStep(2)}
                disabled={modelType !== 'ROI'}
              >
                Tiếp tục với ROI
              </button>
              {modelType !== 'ROI' && (
                <p className="text-sm text-yellow-400">Kịch bản hiện tại chỉ hỗ trợ luồng ROI.</p>
              )}
            </div>
          )}

          {step === 2 && (
            <div className="space-y-4">
              <h3 className="text-lg font-semibold text-white">2. Chọn kiến trúc mô hình</h3>
              <select
                className="w-full rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                value={selectedArchitecture}
                onChange={(e) => setSelectedArchitecture(e.target.value)}
              >
                {architectures.map((arch) => (
                  <option key={arch} value={arch}>
                    {arch}
                  </option>
                ))}
              </select>
              <div className="flex gap-2">
                <button type="button" className="rounded-lg bg-gray-700 px-4 py-2 text-white" onClick={() => setStep(1)}>
                  Quay lại
                </button>
                <button type="button" className="rounded-lg bg-indigo-600 px-4 py-2 text-white" onClick={() => setStep(3)}>
                  Tiếp tục
                </button>
              </div>
            </div>
          )}

          {step === 3 && (
            <div className="space-y-4">
              <h3 className="text-lg font-semibold text-white">3. Tạo Dataset Version mới</h3>
              <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                <input
                  className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                  value={datasetName}
                  onChange={(e) => setDatasetName(e.target.value)}
                  placeholder="Tên dataset gốc"
                />
                <input
                  className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                  value={versionName}
                  onChange={(e) => setVersionName(e.target.value)}
                  placeholder="Tên version"
                />
                <input
                  className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                  type="number"
                  step="0.01"
                  value={trainRatio}
                  onChange={(e) => setTrainRatio(e.target.value)}
                  placeholder="Train ratio"
                />
                <input
                  className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                  type="number"
                  step="0.01"
                  value={validationRatio}
                  onChange={(e) => setValidationRatio(e.target.value)}
                  placeholder="Validation ratio"
                />
                <input
                  className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                  type="number"
                  step="0.01"
                  value={testRatio}
                  onChange={(e) => setTestRatio(e.target.value)}
                  placeholder="Test ratio"
                />
                <input
                  className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                  type="number"
                  value={imageSize}
                  onChange={(e) => setImageSize(e.target.value)}
                  placeholder="Image size"
                />
              </div>
              <p className={`text-sm ${Math.abs(ratioSum - 1) <= 0.001 ? 'text-green-400' : 'text-yellow-400'}`}>
                Tổng tỷ lệ hiện tại: {ratioSum.toFixed(2)}
              </p>

              <div className="rounded-lg border border-gray-700 bg-gray-900 p-3">
                <p className="mb-2 text-sm font-medium text-white">Dataset Versions ROI hiện có</p>
                <div className="max-h-32 space-y-1 overflow-y-auto text-sm text-gray-400">
                  {existingVersions.length === 0 && <p>Chưa có version nào.</p>}
                  {existingVersions.map((v) => (
                    <p key={v.id}>• {v.name} (train/val/test: {v.trainRatio}/{v.validationRatio}/{v.testRatio})</p>
                  ))}
                </div>
              </div>

              <div className="flex gap-2">
                <button type="button" className="rounded-lg bg-gray-700 px-4 py-2 text-white" onClick={() => setStep(2)}>
                  Quay lại
                </button>
                <button type="button" className="rounded-lg bg-indigo-600 px-4 py-2 text-white" onClick={() => setStep(4)}>
                  Tiếp tục
                </button>
              </div>
            </div>
          )}

          {step === 4 && (
            <div className="space-y-4">
              <h3 className="text-lg font-semibold text-white">4. Thiết lập tham số huấn luyện</h3>
              <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                <input
                  className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                  type="number"
                  value={epochs}
                  onChange={(e) => setEpochs(e.target.value)}
                  placeholder="Epochs"
                />
                <input
                  className="rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                  type="number"
                  value={batchSize}
                  onChange={(e) => setBatchSize(e.target.value)}
                  placeholder="Batch size"
                />
              </div>
              <div className="flex gap-2">
                <button type="button" className="rounded-lg bg-gray-700 px-4 py-2 text-white" onClick={() => setStep(3)}>
                  Quay lại
                </button>
                <button
                  type="button"
                  className="flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-white disabled:opacity-60"
                  onClick={handleStartTraining}
                  disabled={isLoading}
                >
                  <PlaySquare size={18} /> {isLoading ? 'Đang gửi request...' : 'Huấn luyện'}
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      {step === 5 && (
        <div className="rounded-xl border border-gray-700 bg-gray-800 p-6">
          <h3 className="mb-3 text-lg font-semibold text-white">Theo dõi tiến trình huấn luyện</h3>
          <div className="mb-2 flex items-center justify-between text-sm">
            <span className="text-indigo-400">Job #{jobId} - {progress?.status || 'QUEUED'}</span>
            <span className="text-white">{progress?.progressPercent ?? 0}%</span>
          </div>
          <div className="mb-4 h-2.5 w-full overflow-hidden rounded-full bg-gray-700">
            <div className="h-2.5 rounded-full bg-indigo-500 transition-all" style={{ width: `${progress?.progressPercent ?? 0}%` }} />
          </div>
          <p className="mb-2 text-sm text-gray-400">
            Epoch: {progress?.currentEpoch ?? 0}/{progress?.totalEpoch ?? 0}
          </p>

          <div className="h-64 overflow-y-auto rounded bg-black p-3 font-mono text-xs text-gray-300">
            {(progress?.logs || []).map((line, idx) => (
              <p key={idx}>{line}</p>
            ))}
            {!progress && (
              <p className="flex items-center gap-2 text-gray-500"><Activity size={14} className="animate-spin" /> Đang tải tiến trình...</p>
            )}
          </div>
        </div>
      )}

      {message && <p className="text-sm text-indigo-300">{message}</p>}
    </div>
  )
}
