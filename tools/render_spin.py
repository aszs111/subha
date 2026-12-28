"""صور دوران زر العدّ: لكل نوع خرز شريط من ١٦ لقطة لخرزة تدور حول محور الخيط دورة كاملة.

الاستعمال: python3 tools/render_spin.py [مجلد_الإخراج] [أنواع,مفصولة,بفواصل]
الناتج: spin_<النوع>.webp (لقطات مربعة متجاورة أفقيًّا، كل لقطة S×S).
"""
import os, sys
import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import render_beads as rb
import render_shapes as rs

FRAMES = 16
S = 224          # ضلع اللقطة النهائي
SSF = 2          # تنعيم


def roty_xyz(p, a):
    c, s = np.cos(a), np.sin(a)
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    return np.stack([c * x + s * z, y, -s * x + c * z], -1)


def classic_frame(sid, st, a, nz):
    ax, ay = st['ax'], st['ay']
    w = S * SSF
    h = int(w * ay / ax)
    mask, n, p, xyz = rb.ellipsoid(w, h, ax=1.0, ay=ay / ax)
    pr = roty_xyz(p, a)
    x, y, z = xyz
    xr = roty_xyz(np.stack([x, y, z], -1), a)
    alb = rb.albedo_for(st, pr, n, (xr[..., 0], xr[..., 1], xr[..., 2]), 100 + sum(map(ord, sid)) % 50, nz)
    trans = st['mat'] in ('amber',)
    col = rb.shade(mask, n, alb, gloss=st['gloss'], shin=120, amb=0.35 if trans else 0.22)
    if trans:
        col = col * 0.8 + alb * 0.35
    rgba = np.concatenate([np.clip(col, 0, 1), mask[..., None].astype(np.float32)], -1)
    rgba[~mask] = 0
    return Image.fromarray((rgba * 255).astype(np.uint8), 'RGBA')


def shape_frame(sid, st, a, nz, alb):
    old = rs.W
    rs.W = S
    try:
        im = rs.render_shape(st['shape'], alb, 0, gloss=st['gloss'], trans=st['trans'], tilt=st['tilt'], yaw=a)
    finally:
        rs.W = old
    return im


def fit(im):
    """يضع الخرزة في وسط مربع S×S."""
    k = min(S * 0.96 / im.width, S * 0.96 / im.height)
    im = im.resize((max(1, round(im.width * k)), max(1, round(im.height * k))), Image.LANCZOS)
    out = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    out.alpha_composite(im, ((S - im.width) // 2, (S - im.height) // 2))
    return out


def render(sid, out_dir):
    nz = rb.Noise(5)
    strip = Image.new('RGBA', (S * FRAMES, S), (0, 0, 0, 0))
    if sid in rb.STYLES:
        st = rb.STYLES[sid]
        frames = [classic_frame(sid, st, 2 * np.pi * i / FRAMES, nz) for i in range(FRAMES)]
    else:
        st = rs.NEW[sid]
        alb = st['mat'](nz, 300 + sum(map(ord, sid)) % 97)
        frames = [shape_frame(sid, st, 2 * np.pi * i / FRAMES, nz, alb) for i in range(FRAMES)]
    for i, f in enumerate(frames):
        strip.alpha_composite(fit(f), (i * S, 0))
    strip.save(os.path.join(out_dir, f'spin_{sid}.webp'), quality=86, method=6)


if __name__ == '__main__':
    out = sys.argv[1] if len(sys.argv) > 1 else rb.OUT
    ids = sys.argv[2].split(',') if len(sys.argv) > 2 else list(rb.STYLES) + list(rs.NEW)
    os.makedirs(out, exist_ok=True)
    for sid in ids:
        render(sid, out)
        print('done', sid, flush=True)
