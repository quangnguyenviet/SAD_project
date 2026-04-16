const BASE_URL = import.meta.env.VITE_CORE_API_URL || 'http://localhost:8080'
const AI_SPRING_URL = import.meta.env.VITE_AI_SPRING_URL || 'http://localhost:8080'

async function parseResponse(response, fallbackMessage) {
  if (!response.ok) {
    const errorText = await response.text()
    throw new Error(errorText || fallbackMessage)
  }
  return response.json()
}

export async function getRoiArchitectures() {
  const response = await fetch(`${BASE_URL}/api/model-architectures?taskType=OBJECT_DETECTION`)
  const data = await parseResponse(response, 'Không tải được danh sách kiến trúc model')
  return data.map((item) => item.name)
}

export async function getModelTypes() {
  const response = await fetch(`${BASE_URL}/api/models/types`)
  return parseResponse(response, 'Không tải được danh sách loại model')
}

export async function getRoiDatasetVersions() {
  const response = await fetch(`${BASE_URL}/api/datasets/roi/dataset-versions`)
  return parseResponse(response, 'Không tải được danh sách dataset version')
}

export async function startRoiTraining(payload) {
  console.log("go here");
  const response = await fetch(`${AI_SPRING_URL}/train/roi/start`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return parseResponse(response, 'Không thể bắt đầu huấn luyện')
}

export async function getTrainingProgress(jobId) {
  const response = await fetch(`${AI_SPRING_URL}/train/roi/${jobId}/progress`)
  return parseResponse(response, 'Không tải được tiến trình huấn luyện')
}

export async function getTrainingModelResults(modelId, limit = 24) {
  const response = await fetch(`${AI_SPRING_URL}/train/roi/models/${modelId}/results?limit=${limit}`)
  return parseResponse(response, 'Không tải được kết quả model')
}

export function getTrainingResultImageUrl(modelId, relativePath) {
  return `${AI_SPRING_URL}/train/roi/models/${modelId}/files?relativePath=${encodeURIComponent(relativePath)}`
}
