import { useEffect, useMemo, useRef, useState } from 'react'
import { ArrowLeft, Save, Trash2, Upload } from 'lucide-react'
import { getLabelClasses, uploadLabeledImage } from '../api/dataLabelingApi'

function clampRect(rect) {
  const x = Math.min(rect.x, rect.x + rect.width)
  const y = Math.min(rect.y, rect.y + rect.height)
  const width = Math.abs(rect.width)
  const height = Math.abs(rect.height)
  return { x, y, width, height }
}

export default function DataLabelingView({ onBack }) {
  const [datasetName, setDatasetName] = useState('CCCD_Dataset_v2')
  const [selectedFile, setSelectedFile] = useState(null)
  const [imageSrc, setImageSrc] = useState('')
  const [imageSize, setImageSize] = useState({ width: 0, height: 0 })
  const [labelClass, setLabelClass] = useState('')
  const [labelOptions, setLabelOptions] = useState([])
  const [boxes, setBoxes] = useState([])
  const [draftRect, setDraftRect] = useState(null)
  const [isSaving, setIsSaving] = useState(false)
  const [message, setMessage] = useState('')

  const imageRef = useRef(null)
  const drawingStateRef = useRef(null)

  useEffect(() => {
    const loadLabelClasses = async () => {
      try {
        const labels = await getLabelClasses('ROI')
        setLabelOptions(labels)
        if (labels.length > 0) {
          setLabelClass(labels[0].name)
        }
      } catch (error) {
        setMessage(error.message || 'Không thể tải danh sách label class')
      }
    }

    loadLabelClasses()
  }, [])

  const hasImage = Boolean(imageSrc)

  const handleFileChange = (event) => {
    const file = event.target.files?.[0]
    if (!file) {
      return
    }

    const previewUrl = URL.createObjectURL(file)
    setSelectedFile(file)
    setImageSrc(previewUrl)
    setBoxes([])
    setMessage('')
  }

  const getRelativePoint = (event) => {
    if (!imageRef.current) {
      return null
    }
    const rect = imageRef.current.getBoundingClientRect()
    const x = Math.max(0, Math.min(event.clientX - rect.left, rect.width))
    const y = Math.max(0, Math.min(event.clientY - rect.top, rect.height))
    return { x, y, containerWidth: rect.width, containerHeight: rect.height }
  }

  const handleMouseDown = (event) => {
    if (!hasImage) {
      return
    }
    const point = getRelativePoint(event)
    if (!point) {
      return
    }

    drawingStateRef.current = {
      startX: point.x,
      startY: point.y,
      containerWidth: point.containerWidth,
      containerHeight: point.containerHeight,
    }
    setDraftRect({ x: point.x, y: point.y, width: 0, height: 0 })
  }

  const handleMouseMove = (event) => {
    if (!drawingStateRef.current) {
      return
    }

    const point = getRelativePoint(event)
    if (!point) {
      return
    }

    const { startX, startY } = drawingStateRef.current
    setDraftRect({
      x: startX,
      y: startY,
      width: point.x - startX,
      height: point.y - startY,
    })
  }

  const handleMouseUp = () => {
    if (!drawingStateRef.current || !draftRect) {
      drawingStateRef.current = null
      return
    }

    const normalized = clampRect(draftRect)
    drawingStateRef.current = null
    setDraftRect(null)

    if (normalized.width < 8 || normalized.height < 8) {
      return
    }

    if (!labelClass) {
      setMessage('Vui lòng chọn label class trước khi vẽ box.')
      return
    }

    setBoxes((prev) => [
      ...prev,
      {
        id: crypto.randomUUID(),
        labelClass,
        ...normalized,
      },
    ])
  }

  const removeBox = (id) => {
    setBoxes((prev) => prev.filter((box) => box.id !== id))
  }

  const mappedAnnotations = useMemo(() => {
    if (!imageRef.current || imageSize.width === 0 || imageSize.height === 0) {
      return []
    }

    const rect = imageRef.current.getBoundingClientRect()
    return boxes.map((box) => ({
      labelClass: box.labelClass,
      bboxX: Number(((box.x / rect.width) * imageSize.width).toFixed(2)),
      bboxY: Number(((box.y / rect.height) * imageSize.height).toFixed(2)),
      bboxWidth: Number(((box.width / rect.width) * imageSize.width).toFixed(2)),
      bboxHeight: Number(((box.height / rect.height) * imageSize.height).toFixed(2)),
    }))
  }, [boxes, imageSize])

  const handleSave = async () => {
    if (!selectedFile) {
      setMessage('Vui lòng upload ảnh trước.')
      return
    }

    if (mappedAnnotations.length === 0) {
      setMessage('Vui lòng vẽ ít nhất 1 bounding box.')
      return
    }

    try {
      setIsSaving(true)
      setMessage('Đang lưu dữ liệu...')

      const result = await uploadLabeledImage({
        file: selectedFile,
        datasetName,
        annotations: mappedAnnotations,
      })

      setMessage(`Đã lưu thành công! imageId=${result.imageId}, annotations=${result.annotationCount}`)
      setBoxes([])
    } catch (error) {
      setMessage(error.message || 'Lưu dữ liệu thất bại.')
    } finally {
      setIsSaving(false)
    }
  }

  return (
    <div className="mx-auto flex h-full max-w-6xl flex-col gap-4">
      <div className="flex items-center justify-between">
        <button
          className="flex items-center gap-2 rounded-lg border border-gray-700 bg-gray-800 px-4 py-2 text-sm text-gray-200 hover:bg-gray-700"
          onClick={onBack}
        >
          <ArrowLeft size={16} /> Quay lại Quản lý mẫu
        </button>
        <button
          className="flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-white hover:bg-indigo-700 disabled:opacity-60"
          onClick={handleSave}
          disabled={isSaving}
        >
          <Save size={16} /> {isSaving ? 'Đang lưu...' : 'Lưu vào CSDL'}
        </button>
      </div>

      <h2 className="text-2xl font-bold text-white">Gán nhãn dữ liệu (Bounding Box)</h2>

      <div className="grid flex-1 grid-cols-1 gap-4 lg:grid-cols-[2fr_1fr]">
        <div className="rounded-xl border border-gray-700 bg-gray-800 p-4">
          <div className="mb-3 flex flex-wrap items-center gap-3">
            <label className="flex cursor-pointer items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-white hover:bg-indigo-700">
              <Upload size={16} /> Upload ảnh
              <input className="hidden" type="file" accept="image/*" onChange={handleFileChange} />
            </label>
            <span className="text-sm text-gray-400">{selectedFile?.name || 'Chưa có ảnh nào được chọn'}</span>
          </div>

          <div
            ref={imageRef}
            className="relative flex min-h-[480px] items-center justify-center overflow-hidden rounded-lg border border-gray-700 bg-gray-900"
            onMouseDown={handleMouseDown}
            onMouseMove={handleMouseMove}
            onMouseUp={handleMouseUp}
            onMouseLeave={handleMouseUp}
          >
            {imageSrc ? (
              <img
                src={imageSrc}
                alt="preview"
                className="max-h-[75vh] w-auto max-w-full select-none"
                draggable={false}
                onLoad={(e) => {
                  setImageSize({
                    width: e.currentTarget.naturalWidth,
                    height: e.currentTarget.naturalHeight,
                  })
                }}
              />
            ) : (
              <p className="text-gray-500">Upload ảnh để bắt đầu gán nhãn</p>
            )}

            {boxes.map((box, index) => (
              <div
                key={box.id}
                className="pointer-events-none absolute border-2 border-green-400 bg-green-500/20"
                style={{ left: box.x, top: box.y, width: box.width, height: box.height }}
              >
                <span className="absolute -top-6 left-0 rounded bg-green-600 px-2 py-0.5 text-xs text-white">
                  {index + 1}. {box.labelClass}
                </span>
              </div>
            ))}

            {draftRect && (
              <div
                className="pointer-events-none absolute border-2 border-yellow-400 bg-yellow-500/20"
                style={{
                  left: Math.min(draftRect.x, draftRect.x + draftRect.width),
                  top: Math.min(draftRect.y, draftRect.y + draftRect.height),
                  width: Math.abs(draftRect.width),
                  height: Math.abs(draftRect.height),
                }}
              />
            )}
          </div>
        </div>

        <div className="space-y-4 rounded-xl border border-gray-700 bg-gray-800 p-4">
          <div>
            <label className="mb-2 block text-sm text-gray-300">Dataset</label>
            <input
              className="w-full rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white outline-none focus:border-indigo-500"
              value={datasetName}
              onChange={(e) => setDatasetName(e.target.value)}
            />
          </div>

          <div>
            <label className="mb-2 block text-sm text-gray-300">Label class cho box mới</label>
            <select
              className="w-full rounded-lg border border-gray-700 bg-gray-900 px-3 py-2 text-white outline-none focus:border-indigo-500"
              value={labelClass}
              onChange={(e) => setLabelClass(e.target.value)}
            >
              {labelOptions.length === 0 && <option value="">Không có label class</option>}
              {labelOptions.map((option) => (
                <option key={option.id} value={option.name}>
                  {option.name}
                </option>
              ))}
            </select>
          </div>

          <div className="rounded-lg border border-gray-700 bg-gray-900 p-3">
            <p className="mb-2 text-sm font-medium text-white">Danh sách box ({boxes.length})</p>
            <div className="max-h-72 space-y-2 overflow-y-auto">
              {boxes.map((box, index) => (
                <div key={box.id} className="flex items-center justify-between rounded border border-gray-700 px-2 py-1 text-xs text-gray-200">
                  <span>{index + 1}. {box.labelClass}</span>
                  <button className="text-red-400 hover:text-red-300" onClick={() => removeBox(box.id)}>
                    <Trash2 size={14} />
                  </button>
                </div>
              ))}
              {boxes.length === 0 && <p className="text-xs text-gray-500">Chưa có box nào.</p>}
            </div>
          </div>

          {message && (
            <div className="rounded-lg border border-gray-700 bg-gray-900 p-3 text-sm text-gray-200">
              {message}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
