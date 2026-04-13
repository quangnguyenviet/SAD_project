import { useEffect, useMemo, useRef, useState } from 'react'
import { Activity, BoxSelect, Eye, PlaySquare, Type } from 'lucide-react'
import {
  getRoiArchitectures,
  getRoiModelTypes,
  getRoiDatasetVersions,
  getTrainingProgress,
  startRoiTraining,
} from '../api/trainingApi'
import TrainingResultModal from '../components/TrainingResultModal'

const MODEL_TYPE_META = {
  DETECT_CARD: { icon: BoxSelect, title: 'Card Detection', desc: 'Nhận diện thẻ CCCD' },
  DETECT_FIELD: { icon: BoxSelect, title: 'ROI', desc: 'Nhận dạng vùng thông tin' },
  RECOGNIZE_TEXT: { icon: Type, title: 'OCR', desc: 'Nhận dạng văn bản' },
}

export default function TrainingView() {
  const splitBarRef = useRef(null)
  const [modelTypes, setModelTypes] = useState([])
  const [datasetVersionMode, setDatasetVersionMode] = useState('existing')
  const [selectedDatasetVersionId, setSelectedDatasetVersionId] = useState('')
  const [draggingHandle, setDraggingHandle] = useState(null)
  const [modelType, setModelType] = useState('DETECT_FIELD')
  const [step, setStep] = useState(1)
  const [architectures, setArchitectures] = useState([])
  const [selectedArchitecture, setSelectedArchitecture] = useState('')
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
  const [showResultModal, setShowResultModal] = useState(false)

  const ratioSum = useMemo(
    () => Number(trainRatio) + Number(validationRatio) + Number(testRatio),
    [trainRatio, validationRatio, testRatio],
  )

  const updateSplitByClientX = (clientX, handle) => {
    if (!splitBarRef.current) return

    const rect = splitBarRef.current.getBoundingClientRect()
    if (rect.width <= 0) return

    const percent = Math.round(((clientX - rect.left) / rect.width) * 100)
    const left = Math.round(Number(trainRatio) * 100)
    const right = Math.round((Number(trainRatio) + Number(validationRatio)) * 100)

    if (handle === 'left') {
      const safeLeft = Math.max(1, Math.min(percent, right - 1))
      setTrainRatio((safeLeft / 100).toFixed(2))
      setValidationRatio(((right - safeLeft) / 100).toFixed(2))
      setTestRatio(((100 - right) / 100).toFixed(2))
      return
    }

    if (handle === 'right') {
      const safeRight = Math.min(99, Math.max(percent, left + 1))
      setTrainRatio((left / 100).toFixed(2))
      setValidationRatio(((safeRight - left) / 100).toFixed(2))
      setTestRatio(((100 - safeRight) / 100).toFixed(2))
    }
  }

  useEffect(() => {
    const loadModelTypes = async () => {
      try {
        const data = await getRoiModelTypes()
        setModelTypes(data)
        if (data.length > 0) {
          const hasDetectField = data.some((item) => item.name === 'DETECT_FIELD')
          setModelType(hasDetectField ? 'DETECT_FIELD' : data[0].name)
        }
      } catch (error) {
        setMessage(error.message)
      }
    }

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
    loadModelTypes()
    load()
  }, [])

  useEffect(() => {
    const loadVersions = async () => {
      try {
        const data = await getRoiDatasetVersions()
        setExistingVersions(data)
        if (data.length > 0) {
          setSelectedDatasetVersionId(String(data[0].id))
        } else {
          setDatasetVersionMode('new')
        }
      } catch {
        setExistingVersions([])
        setDatasetVersionMode('new')
      }
    }

    loadVersions()
  }, [])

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

  useEffect(() => {
    if (!draggingHandle) return

    const onMouseMove = (e) => updateSplitByClientX(e.clientX, draggingHandle)
    const onMouseUp = () => setDraggingHandle(null)

    window.addEventListener('mousemove', onMouseMove)
    window.addEventListener('mouseup', onMouseUp)

    return () => {
      window.removeEventListener('mousemove', onMouseMove)
      window.removeEventListener('mouseup', onMouseUp)
    }
  }, [draggingHandle, trainRatio, validationRatio])

  const handleStartTraining = async () => {
    if (datasetVersionMode === 'new' && Math.abs(ratioSum - 1) > 0.001) {
      setMessage('Tổng train/validation/test phải bằng 1.0')
      return
    }

    if (datasetVersionMode === 'existing' && !selectedDatasetVersionId) {
      setMessage('Vui lòng chọn dataset version có sẵn.')
      return
    }

    try {
      setIsLoading(true)
      setMessage('Đang tạo dataset version và gửi request huấn luyện...')
      const payload = {
        useExistingVersion: datasetVersionMode === 'existing',
        modelArchitecture: selectedArchitecture,
        epochs: Number(epochs),
        batchSize: Number(batchSize),
      }

      if (datasetVersionMode === 'existing') {
        payload.datasetVersionId = Number(selectedDatasetVersionId)
      } else {
        payload.datasetVersionName = versionName
        payload.trainRatio = Number(trainRatio)
        payload.validationRatio = Number(validationRatio)
        payload.testRatio = Number(testRatio)
        payload.imageSize = Number(imageSize)
      }

      const response = await startRoiTraining(payload)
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
                {modelTypes.map((item) => {
                  const meta = MODEL_TYPE_META[item.name] || { icon: BoxSelect, title: item.name, desc: 'Model type từ hệ thống' }
                  return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => setModelType(item.name)}
                    className={`rounded-xl border-2 p-4 text-left ${
                      modelType === item.name ? 'border-indigo-500 bg-indigo-500/10' : 'border-gray-700 bg-gray-900'
                    }`}
                  >
                    <meta.icon size={22} className="mb-2 text-indigo-400" />
                    <p className="font-semibold text-white">{meta.title}</p>
                    <p className="text-sm text-gray-400">{meta.desc}</p>
                  </button>
                )})}
              </div>
              <button
                type="button"
                className="rounded-lg bg-indigo-600 px-4 py-2 text-white disabled:opacity-60"
                onClick={() => setStep(2)}
                disabled={modelType !== 'DETECT_FIELD'}
              >
                Tiếp tục với ROI
              </button>
              {modelType !== 'DETECT_FIELD' && (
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
              <h3 className="text-lg font-semibold text-white">3. Chọn Dataset Version có sẵn hoặc tạo mới</h3>
              <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                <button
                  type="button"
                  onClick={() => setDatasetVersionMode('existing')}
                  className={`rounded-lg border px-4 py-3 text-left ${
                    datasetVersionMode === 'existing'
                      ? 'border-indigo-500 bg-indigo-500/10 text-white'
                      : 'border-gray-700 bg-gray-900 text-gray-300'
                  }`}
                >
                  1) Chọn dataset version có sẵn
                </button>
                <button
                  type="button"
                  onClick={() => setDatasetVersionMode('new')}
                  className={`rounded-lg border px-4 py-3 text-left ${
                    datasetVersionMode === 'new'
                      ? 'border-indigo-500 bg-indigo-500/10 text-white'
                      : 'border-gray-700 bg-gray-900 text-gray-300'
                  }`}
                >
                  2) Tạo dataset version mới
                </button>
              </div>

              <div className="rounded-lg border border-gray-700 bg-gray-900 p-3">
                <p className="mb-2 text-sm font-medium text-white">Dataset Versions ROI hiện có</p>
                <div className="max-h-32 space-y-1 overflow-y-auto text-sm text-gray-400">
                  {existingVersions.length === 0 && <p>Chưa có version nào.</p>}
                  {existingVersions.map((v) => (
                    <p key={v.id}>• {v.name} (train/val/test: {v.trainRatio}/{v.validationRatio}/{v.testRatio})</p>
                  ))}
                </div>
              </div>

              {datasetVersionMode === 'existing' && (
                <div className="space-y-1">
                  <label className="text-sm font-medium text-gray-300">Dataset version có sẵn</label>
                  <select
                    className="w-full rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                    value={selectedDatasetVersionId}
                    onChange={(e) => setSelectedDatasetVersionId(e.target.value)}
                  >
                    {existingVersions.length === 0 && <option value="">Không có dataset version</option>}
                    {existingVersions.map((v) => (
                      <option key={v.id} value={v.id}>
                        {v.name} (imgSize: {v.imageSize}, t/v/test: {v.trainRatio}/{v.validationRatio}/{v.testRatio})
                      </option>
                    ))}
                  </select>
                </div>
              )}

              {datasetVersionMode === 'new' && (
                <>
                  <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
                    <div className="space-y-1">
                      <label className="text-sm font-medium text-gray-300">Tên version</label>
                      <input
                        className="w-full rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                        value={versionName}
                        onChange={(e) => setVersionName(e.target.value)}
                        placeholder="Ví dụ: roi_v_2026_04_13"
                      />
                    </div>
                    <div className="space-y-1">
                      <label className="text-sm font-medium text-gray-300">Image size</label>
                      <input
                        className="w-full rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                        type="number"
                        value={imageSize}
                        onChange={(e) => setImageSize(e.target.value)}
                        placeholder="640"
                      />
                    </div>
                  </div>

                  <div className="space-y-3 rounded-lg border border-gray-700 bg-gray-900 p-4">
                    <label className="text-sm font-medium text-gray-300">Tỷ lệ Train / Validation / Test</label>

                    <div className="relative pt-7">
                      <div
                        ref={splitBarRef}
                        className="flex h-3 w-full overflow-hidden rounded-full border border-gray-700 bg-gray-800"
                      >
                        <div
                          className="bg-indigo-500"
                          style={{ width: `${Math.round(Number(trainRatio) * 100)}%` }}
                        />
                        <div
                          className="bg-cyan-500"
                          style={{ width: `${Math.round(Number(validationRatio) * 100)}%` }}
                        />
                        <div
                          className="bg-emerald-500"
                          style={{ width: `${Math.max(0, 100 - Math.round(Number(trainRatio) * 100) - Math.round(Number(validationRatio) * 100))}%` }}
                        />
                      </div>

                      <div
                        className="absolute top-5 z-20 h-6 w-6 -translate-x-1/2 cursor-ew-resize rounded-full border-2 border-white bg-indigo-500 shadow"
                        style={{ left: `${Math.round(Number(trainRatio) * 100)}%` }}
                        title="Mốc chia Train / Validation"
                        onMouseDown={() => setDraggingHandle('left')}
                      />
                      <div
                        className="absolute top-5 z-20 h-6 w-6 -translate-x-1/2 cursor-ew-resize rounded-full border-2 border-white bg-cyan-500 shadow"
                        style={{ left: `${Math.round((Number(trainRatio) + Number(validationRatio)) * 100)}%` }}
                        title="Mốc chia Validation / Test"
                        onMouseDown={() => setDraggingHandle('right')}
                      />
                    </div>

                    <div className="grid grid-cols-3 gap-2 text-xs">
                      <div className="rounded border border-gray-700 bg-gray-800 p-2 text-center text-indigo-300">
                        Train: {(Number(trainRatio) * 100).toFixed(0)}%
                      </div>
                      <div className="rounded border border-gray-700 bg-gray-800 p-2 text-center text-cyan-300">
                        Val: {(Number(validationRatio) * 100).toFixed(0)}%
                      </div>
                      <div className="rounded border border-gray-700 bg-gray-800 p-2 text-center text-emerald-300">
                        Test: {(Number(testRatio) * 100).toFixed(0)}%
                      </div>
                    </div>
                  </div>

                </>
              )}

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
                <div className="space-y-1">
                  <label className="text-sm font-medium text-gray-300">Epochs</label>
                  <input
                    className="w-full rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                    type="number"
                    value={epochs}
                    onChange={(e) => setEpochs(e.target.value)}
                    placeholder="Ví dụ: 50"
                  />
                </div>
                <div className="space-y-1">
                  <label className="text-sm font-medium text-gray-300">Batch size</label>
                  <input
                    className="w-full rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white"
                    type="number"
                    value={batchSize}
                    onChange={(e) => setBatchSize(e.target.value)}
                    placeholder="Ví dụ: 16"
                  />
                </div>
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

          {progress?.status === 'COMPLETED' && (
            <button
              type="button"
              onClick={() => setShowResultModal(true)}
              className="mt-4 flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-white hover:bg-indigo-700"
            >
              <Eye size={16} /> Xem kết quả chi tiết
            </button>
          )}
        </div>
      )}

      {message && <p className="text-sm text-indigo-300">{message}</p>}

      {showResultModal && jobId && (
        <TrainingResultModal modelId={jobId} onClose={() => setShowResultModal(false)} />
      )}
    </div>
  )
}
