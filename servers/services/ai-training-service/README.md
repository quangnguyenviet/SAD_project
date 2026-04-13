# AI Training Service (FastAPI)

FastAPI service để nhận request huấn luyện ROI từ `core-management-service`.

## Run local

1. Tạo môi trường Python và cài package:
   - `pip install -r requirements.txt`
2. Chạy server:
   - `uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload`

## Endpoints

- `GET /health`
- `POST /train/roi`
- `GET /train/roi/{job_id}/progress`

## Notes

- Nếu có GPU + đủ dependency, service sẽ gọi `ultralytics` để train YOLO thật.
- Nếu train thật lỗi, service fallback sang chế độ mô phỏng để không làm vỡ luồng tích hợp.
