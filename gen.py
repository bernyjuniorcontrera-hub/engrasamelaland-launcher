# Genera candidatos de items 16x16 con yuuki14202028/minecraft-item-16px (CPU)
import sys, os, numpy as np, torch
from PIL import Image
from diffusers import StableDiffusionPipeline, DPMSolverMultistepScheduler
nombre, prompt, n = sys.argv[1], sys.argv[2], int(sys.argv[3])
torch.set_num_threads(os.cpu_count())
pipe = StableDiffusionPipeline.from_pretrained("yuuki14202028/minecraft-item-16px", torch_dtype=torch.float32, safety_checker=None, requires_safety_checker=False)
pipe.scheduler = DPMSolverMultistepScheduler.from_config(pipe.scheduler.config)
KEY = np.array([255, 0, 255], dtype=np.int16)
os.makedirs('salida', exist_ok=True)
for s in range(n):
    g = torch.Generator().manual_seed(1000 + s)
    img = pipe(prompt, negative_prompt="", num_inference_steps=30, guidance_scale=9.0, height=256, width=256, generator=g).images[0]
    a = np.asarray(img.convert("RGB"), dtype=np.float32); c = a.shape[0] // 16
    rgb = a.reshape(16, c, 16, c, 3).mean(axis=(1, 3)).round().clip(0, 255).astype(np.int16)
    alpha = np.where(np.abs(rgb - KEY).sum(axis=2) <= 100, 0, 255).astype(np.uint8)
    Image.fromarray(np.dstack([rgb.astype(np.uint8), alpha])).save(f'salida/{nombre}_{s}.png')
    print(nombre, s, flush=True)
