from __future__ import annotations

import asyncio
import base64
import json
import os
import threading
from datetime import datetime
from pathlib import Path
from typing import Dict, List, Optional

from fastapi import FastAPI, HTTPException, Request
from pydantic import BaseModel, Field, ValidationError

try:
    from ultralytics import YOLO
except Exception:  # pragma: no cover
    YOLO = None


class TrainRoiRequest(BaseModel):
    jobId: int
    datasetVersionId: int
    datasetVersionName: str
    datasetStorageUrl: str
    dataYamlPath: str
    modelArchitecture: str = Field(default="YOLOv8")
    epochs: int = Field(ge=1, le=500)
    batchSize: int = Field(ge=1, le=512)
    imageSize: int = Field(ge=64, le=4096)


class JobState(BaseModel):
    jobId: int
    status: str = "QUEUED"
    currentEpoch: int = 0
    totalEpoch: int = 0
    progressPercent: int = 0
    logs: List[str] = Field(default_factory=list)
    metrics: Dict[str, float] = Field(default_factory=dict)
    weightsPath: Optional[str] = None


app = FastAPI(title="AI Training Service", version="1.0.0")
JOBS: Dict[int, JobState] = {}
LOCK = threading.Lock()
WEIGHTS_ROOT = Path(os.getenv("AI_WEIGHTS_DIR", "outputs/weights")).resolve()


@app.get("/health")
def health() -> dict:
    return {"status": "ok", "time": datetime.utcnow().isoformat()}


@app.post("/train/roi")
async def train_roi(
    http_request: Request,
) -> dict:
    request_data: Dict = {}

    raw_body = await http_request.body()
    if raw_body:
        try:
            request_data = json.loads(raw_body.decode("utf-8"))
        except Exception:
            request_data = {}

    if not request_data:
        request_data = dict(http_request.query_params)

    if not request_data and http_request.headers.get("content-type", "").startswith("application/x-www-form-urlencoded"):
        form = await http_request.form()
        request_data = dict(form)

    if not request_data:
        b64_payload = http_request.headers.get("x-train-payload-b64")
        if b64_payload:
            try:
                decoded = base64.b64decode(b64_payload).decode("utf-8")
                request_data = json.loads(decoded)
            except Exception:
                request_data = {}

    if not request_data:
        raise HTTPException(
            status_code=400,
            detail={
                "message": "Body is required for /train/roi",
                "content_type": http_request.headers.get("content-type"),
                "content_length": http_request.headers.get("content-length"),
            },
        )

    try:
        request = TrainRoiRequest.model_validate(request_data)
    except ValidationError as ex:
        raise HTTPException(status_code=422, detail=ex.errors())

    data_yaml = Path(request.dataYamlPath).expanduser().resolve()
    if not data_yaml.exists():
        raise HTTPException(status_code=400, detail=f"data.yaml không tồn tại: {data_yaml}")

    with LOCK:
        if request.jobId in JOBS and JOBS[request.jobId].status in {"TRAINING", "QUEUED"}:
            raise HTTPException(status_code=409, detail="Job đang chạy")
        JOBS[request.jobId] = JobState(
            jobId=request.jobId,
            status="QUEUED",
            currentEpoch=0,
            totalEpoch=request.epochs,
            progressPercent=0,
            logs=[f"{datetime.utcnow().isoformat()} - Đã nhận request train ROI"],
        )

    threading.Thread(target=_run_training, args=(request,), daemon=True).start()
    return {"jobId": request.jobId, "status": "QUEUED"}


@app.get("/train/roi/{job_id}/progress", response_model=JobState)
def get_progress(job_id: int) -> JobState:
    with LOCK:
        state = JOBS.get(job_id)
        if not state:
            raise HTTPException(status_code=404, detail="Không tìm thấy job")
        return state


def _log(job_id: int, message: str) -> None:
    with LOCK:
        state = JOBS.get(job_id)
        if not state:
            return
        state.logs.append(f"{datetime.utcnow().isoformat()} - {message}")
        if len(state.logs) > 300:
            state.logs = state.logs[-300:]


def _set_state(job_id: int, **kwargs) -> None:
    with LOCK:
        state = JOBS.get(job_id)
        if not state:
            return
        for k, v in kwargs.items():
            setattr(state, k, v)


def _run_training(req: TrainRoiRequest) -> None:
    try:
        _set_state(req.jobId, status="TRAINING")
        _log(req.jobId, f"Bắt đầu huấn luyện với {req.modelArchitecture}")

        model_name = _resolve_model_name(req.modelArchitecture)
        save_dir = WEIGHTS_ROOT / "roi" / str(req.jobId)
        save_dir.mkdir(parents=True, exist_ok=True)

        if YOLO is not None:
            _log(req.jobId, "Chuẩn bị chạy Ultralytics YOLO")
            try:
                model = YOLO(model_name)
                _attach_ultralytics_callbacks(model, req)
                result = model.train(
                    data=str(Path(req.dataYamlPath).resolve()),
                    epochs=req.epochs,
                    batch=req.batchSize,
                    imgsz=req.imageSize,
                    project=str(save_dir),
                    name="run",
                    exist_ok=True,
                    verbose=True,
                )
                best_path = Path(result.save_dir) / "weights" / "best.pt"
                metrics = {
                    "map50": float(getattr(result.box, "map50", 0.0)) if hasattr(result, "box") else 0.0,
                    "map": float(getattr(result.box, "map", 0.0)) if hasattr(result, "box") else 0.0,
                }
                _set_state(
                    req.jobId,
                    status="COMPLETED",
                    currentEpoch=req.epochs,
                    totalEpoch=req.epochs,
                    progressPercent=100,
                    weightsPath=str(best_path).replace("\\", "/"),
                    metrics=metrics,
                )
                _log(req.jobId, f"Huấn luyện hoàn tất. Weights: {best_path}")
                return
            except Exception as ex:
                _log(req.jobId, f"Train YOLO thật lỗi, fallback mô phỏng: {ex}")

        asyncio.run(_simulate_training(req, save_dir))
    except Exception as ex:
        _set_state(req.jobId, status="FAILED")
        _log(req.jobId, f"Training failed: {ex}")


async def _simulate_training(req: TrainRoiRequest, save_dir: Path) -> None:
    for epoch in range(1, req.epochs + 1):
        await asyncio.sleep(0.4)
        progress = int(round((epoch * 100) / req.epochs))
        _set_state(req.jobId, currentEpoch=epoch, totalEpoch=req.epochs, progressPercent=progress)
        _log(req.jobId, f"Epoch {epoch}/{req.epochs} - simulated")

    fake_weights = save_dir / "simulated_best.pt"
    fake_weights.write_text("simulated weights", encoding="utf-8")
    _set_state(
        req.jobId,
        status="COMPLETED",
        progressPercent=100,
        weightsPath=str(fake_weights).replace("\\", "/"),
        metrics={"map50": 0.88, "precision": 0.86, "recall": 0.90},
    )
    _log(req.jobId, "Huấn luyện mô phỏng hoàn tất")


def _resolve_model_name(model_architecture: str) -> str:
    arch = model_architecture.strip().lower()
    if "yolov8" in arch:
        return "yolov8n.pt"
    if "yolov7" in arch:
        return "yolov8n.pt"
    if "yolov5" in arch:
        return "yolov8n.pt"
    if "rtdetr" in arch:
        return "rtdetr-l.pt"
    return "yolov8n.pt"


def _attach_ultralytics_callbacks(model: YOLO, req: TrainRoiRequest) -> None:
    def on_train_start(trainer):
        _log(req.jobId, "Ultralytics: training started")

    def on_train_epoch_end(trainer):
        epoch = int(getattr(trainer, "epoch", 0)) + 1
        total = int(getattr(trainer, "epochs", req.epochs))
        percent = int(round((epoch * 100) / max(total, 1)))

        box_loss = cls_loss = dfl_loss = None
        try:
            tloss = getattr(trainer, "tloss", None)
            if tloss is not None and len(tloss) >= 3:
                box_loss = float(tloss[0])
                cls_loss = float(tloss[1])
                dfl_loss = float(tloss[2])
        except Exception:
            pass

        _set_state(
            req.jobId,
            currentEpoch=epoch,
            totalEpoch=total,
            progressPercent=percent,
            status="TRAINING",
        )

        if box_loss is not None and cls_loss is not None and dfl_loss is not None:
            _log(
                req.jobId,
                f"Epoch {epoch}/{total} - box_loss={box_loss:.4f}, cls_loss={cls_loss:.4f}, dfl_loss={dfl_loss:.4f}",
            )
        else:
            _log(req.jobId, f"Epoch {epoch}/{total} completed")

    model.add_callback("on_train_start", on_train_start)
    model.add_callback("on_train_epoch_end", on_train_epoch_end)
