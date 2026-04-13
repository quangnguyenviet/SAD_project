const BASE_URL = import.meta.env.VITE_CORE_API_URL || 'http://localhost:8082'

export async function getLabelClasses(type = 'ROI') {
  const query = type ? `?type=${encodeURIComponent(type)}` : ''
  const response = await fetch(`${BASE_URL}/api/label-classes${query}`)

  if (!response.ok) {
    const errorMessage = await response.text()
    throw new Error(errorMessage || 'Không tải được danh sách label classes')
  }

  return response.json()
}

export async function uploadLabeledImage({ file, datasetName, annotations }) {
  const formData = new FormData()
  formData.append('file', file)
  formData.append('datasetName', datasetName)
  formData.append('annotations', JSON.stringify(annotations))

  const response = await fetch(`${BASE_URL}/api/data-labeling/upload`, {
    method: 'POST',
    body: formData,
  })

  if (!response.ok) {
    const errorMessage = await response.text()
    throw new Error(errorMessage || 'Upload thất bại')
  }

  return response.json()
}
