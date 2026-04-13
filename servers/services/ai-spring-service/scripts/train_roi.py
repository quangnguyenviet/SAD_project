import argparse
import csv
import os
import sys
from pathlib import Path


def resolve_model_weights(arch: str) -> str:
    architecture = (arch or "YOLOv8").strip().lower()
    if architecture == "yolov8":
        return "yolov8n.pt"
    if architecture == "rtdetr":
        return "rtdetr-l.pt"
    # fallback cho YOLOv5/YOLOv7 hoặc giá trị khác
    return "yolov8n.pt"


def find_last_metrics_csv(save_dir: Path) -> Path | None:
    candidate = save_dir / "results.csv"
    if candidate.exists():
        return candidate
    return None


def emit_metrics_from_csv(results_csv: Path) -> None:
    try:
        with results_csv.open("r", encoding="utf-8", newline="") as f:
            reader = csv.DictReader(f)
            rows = list(reader)
            if not rows:
                return
            last = rows[-1]
            wanted_keys = [
                "metrics/mAP50(B)",
                "metrics/mAP50-95(B)",
                "metrics/precision(B)",
                "metrics/recall(B)",
            ]
            for key in wanted_keys:
                value = last.get(key)
                if value is not None and value != "":
                    metric_key = key.replace("metrics/", "").replace("(B)", "").strip()
                    print(f"METRIC {metric_key}={value}", flush=True)
    except Exception as ex:
        print(f"WARN read metrics csv failed: {ex}", flush=True)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--job-id", required=True)
    parser.add_argument("--dataset-path", required=False, default="")
    parser.add_argument("--data-yaml", required=False, default="")
    parser.add_argument("--model-architecture", required=False, default="YOLOv8")
    parser.add_argument("--epochs", type=int, default=10)
    parser.add_argument("--batch-size", type=int, default=16)
    parser.add_argument("--image-size", type=int, default=640)
    args = parser.parse_args()

    try:
        from ultralytics import YOLO
    except Exception:
        print("ERROR: thiếu package 'ultralytics'. Hãy cài: pip install ultralytics", flush=True)
        sys.exit(2)

    dataset_path = Path(args.dataset_path) if args.dataset_path else Path.cwd()
    data_yaml_path = Path(args.data_yaml) if args.data_yaml else dataset_path / "data.yaml"

    if not data_yaml_path.exists():
        print(f"ERROR: không tìm thấy data.yaml tại {data_yaml_path}", flush=True)
        sys.exit(3)

    epochs = max(1, int(args.epochs))
    batch_size = max(1, int(args.batch_size))
    image_size = max(64, int(args.image_size))
    model_weights = resolve_model_weights(args.model_architecture)

    print(
        f"Start real YOLO training job={args.job_id}, model={model_weights}, data={data_yaml_path}, "
        f"epochs={epochs}, batch={batch_size}, imgsz={image_size}",
        flush=True,
    )

    model = YOLO(model_weights)

    def on_train_epoch_end(trainer):
        epoch_now = int(getattr(trainer, "epoch", 0)) + 1
        total = int(getattr(trainer, "epochs", epochs))
        print(f"EPOCH {epoch_now}/{max(1, total)}", flush=True)

    model.add_callback("on_train_epoch_end", on_train_epoch_end)

    save_name = f"job_{args.job_id}"
    project_dir = (dataset_path / "runs").resolve()

    model.train(
        data=str(data_yaml_path),
        epochs=epochs,
        batch=batch_size,
        imgsz=image_size,
        project=str(project_dir),
        name=save_name,
        exist_ok=True,
        verbose=True,
    )

    save_dir = project_dir / save_name
    best_weight = save_dir / "weights" / "best.pt"
    last_weight = save_dir / "weights" / "last.pt"
    weight_path = best_weight if best_weight.exists() else last_weight

    results_csv = find_last_metrics_csv(save_dir)
    if results_csv:
        emit_metrics_from_csv(results_csv)

    if weight_path.exists():
        print(f"WEIGHTS_PATH={str(weight_path).replace(os.sep, '/')}", flush=True)
    else:
        print("WARN: không tìm thấy weights output", flush=True)

    print("Training done", flush=True)


if __name__ == "__main__":
    main()
