import argparse
import os
import time


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--job-id', required=True)
    parser.add_argument('--dataset-path', required=False, default='')
    parser.add_argument('--epochs', type=int, default=10)
    parser.add_argument('--batch-size', type=int, default=16)
    parser.add_argument('--image-size', type=int, default=640)
    args = parser.parse_args()

    epochs = max(1, args.epochs)
    dataset_path = args.dataset_path or ''

    print(f'Start training job={args.job_id}, batch={args.batch_size}, image_size={args.image_size}', flush=True)

    for epoch in range(1, epochs + 1):
        time.sleep(0.3)
        print(f'EPOCH {epoch}/{epochs}', flush=True)

    weights_dir = os.path.join(dataset_path, 'weights') if dataset_path else os.path.join('outputs', str(args.job_id), 'weights')
    os.makedirs(weights_dir, exist_ok=True)
    weights_path = os.path.join(weights_dir, 'best.pt')

    with open(weights_path, 'w', encoding='utf-8') as f:
        f.write('dummy weight content')

    print('METRIC mAP50=0.80', flush=True)
    print(f'WEIGHTS_PATH={weights_path.replace(os.sep, "/")}', flush=True)
    print('Training done', flush=True)


if __name__ == '__main__':
    main()
