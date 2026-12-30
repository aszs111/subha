"""خرز بأشكال غير كروية (مضلّع، بكرة، نجمة، صنوبرة، هلال، صدفة) يُرسم بتتبّع الأشعة على دوال المسافة.

الاستعمال: python3 tools/render_shapes.py   (يكتب إلى app/src/main/res/drawable-nodpi)
يستعمل الإضاءة والمواد ورسم الفاصلة والمئذنة من render_beads.py.
"""
import os, sys
import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import render_beads as rb
from render_beads import mix, smooth, rot, shade, Noise

SS = 2
W = rb.W            # عرض الصورة النهائي
PAD = 1.18          # نصف عرض نافذة التصوير بوحدات الشكل

# ───────── أدوات ─────────

def roty(p, a):
    c, s = np.cos(a), np.sin(a)
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    return np.stack([c * x + s * z, y, -s * x + c * z], -1)


def rotx(p, a):
    c, s = np.cos(a), np.sin(a)
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    return np.stack([x, c * y - s * z, s * y + c * z], -1)


def extrude_round(d2, z, h, r):
    """يبثق شكلًا ثنائي الأبعاد بسماكة h (قد تتغير) وحواف مدوّرة نصف قطرها r."""
    qx = d2 + r
    qy = np.abs(z) - h + r
    out = np.sqrt(np.maximum(qx, 0) ** 2 + np.maximum(qy, 0) ** 2)
    return out + np.minimum(np.maximum(qx, qy), 0) - r


def star5(x, y, r, rf):
    """دالة مسافة نجمة خماسية (iq)."""
    k1x, k1y = 0.809016994375, -0.587785252292
    k2x, k2y = -k1x, k1y
    x = np.abs(x)
    d = np.minimum(k1x * x + k1y * y, 0) * 2
    x, y = x - d * k1x, y - d * k1y
    d = np.minimum(k2x * x + k2y * y, 0) * 2
    x, y = x - d * k2x, y - d * k2y
    x = np.abs(x)
    y = y - r
    bax, bay = rf * -k1y - 0, rf * k1x - 1
    h = np.clip((x * bax + y * bay) / (bax * bax + bay * bay), 0, r)
    dx, dy = x - bax * h, y - bay * h
    return np.sqrt(dx * dx + dy * dy) * np.sign(dy * bax - dx * bay)


def circle(x, y, cx, cy, r):
    return np.sqrt((x - cx) ** 2 + (y - cy) ** 2) - r

# ───────── الأشكال (المحور y هو اتجاه الخيط، ونصف العرض = ١ تقريبًا) ─────────

def sdf_fluted(p, ry=1.2, n=12, k=0.10, sharp=0.6):
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    rho = np.sqrt(x * x + z * z)
    phi = np.arctan2(z, x)
    R = np.sqrt(np.clip(1 - (y / ry) ** 2, 0, None))
    groove = (0.5 - 0.5 * np.cos(n * phi)) ** sharp
    d = (rho - R * (1 - k * (1 - groove))) * 0.55
    return np.maximum(d, np.abs(y) - ry * 0.985)


def sdf_spool(p, hy=0.72, waist=0.66, r=0.10):
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    rho = np.sqrt(x * x + z * z)
    t = np.clip(y / hy, -1, 1)
    R = waist + (1 - waist) * t ** 2 - r
    qx = rho - R
    qy = np.abs(y) - (hy - r)
    out = np.sqrt(np.maximum(qx, 0) ** 2 + np.maximum(qy, 0) ** 2)
    return (out + np.minimum(np.maximum(qx, qy), 0) - r) * 0.8


def sdf_star(p):
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    rho = np.sqrt(x * x + (y - 0.04) ** 2)
    th = np.arctan2(x, -(y - 0.04))                 # الرأس إلى الأعلى
    lobe = (0.5 + 0.5 * np.cos(5 * th)) ** 1.6
    d2 = (rho - (0.52 + 0.46 * lobe)) * 0.75
    h = 0.20 + 0.22 * np.clip(-d2 / 0.45, 0, 1) ** 0.7
    return extrude_round(d2, z, h, 0.14) * 0.7


def sdf_crescent(p):
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    d2 = np.maximum(circle(x, y, 0, 0, 1.0), -circle(x, y, 0.46, -0.36, 0.78))
    h = 0.16 + 0.30 * np.clip(-d2 / 0.35, 0, 1) ** 0.6
    return extrude_round(d2, z, h, 0.13) * 0.7


def shell_d2(x, y):
    fan = circle(x, y, 0, 0.05, 1.0)
    # يضيق نحو المفصل في الأسفل
    ang = np.arctan2(x, -(y - 1.05))
    cone = np.abs(ang) - 0.98
    body = np.maximum(fan, cone * 0.9)
    ears = np.maximum(np.abs(x) - 0.42, np.abs(y - 0.88) - 0.14)
    return np.minimum(body, ears)


def sdf_shell(p):
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    d2 = shell_d2(x, y)
    ang = np.arctan2(x, -(y - 1.05))
    dist = np.sqrt(x * x + (y - 1.05) ** 2)
    rib = 0.5 + 0.5 * np.cos(ang * 15)
    h = (0.12 + 0.30 * np.clip(-d2 / 0.5, 0, 1) ** 0.5) * (0.75 + 0.25 * rib * np.clip(dist / 1.2, 0, 1))
    zz = np.where(z > 0, z, z * 1.6)       # الخلف أسطح
    ridge = (0.5 + 0.5 * np.cos(ang * 15)) ** 0.7 * np.clip(dist / 0.9, 0, 1)
    return (extrude_round(d2, zz, h, 0.10) - 0.05 * ridge * (z > 0)) * 0.6


def pine_bump(p):
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    r = np.sqrt(x * x + y * y + z * z) + 1e-6
    lat = np.arcsin(np.clip(y / r, -1, 1))          # −π/2..π/2
    phi = np.arctan2(z, x)
    rows = 7.0
    v = lat / np.pi * rows * 1.0 + 0.5
    row = np.floor(v)
    u = phi / (2 * np.pi) * 13 + 0.5 * (row % 2)
    fu = u - np.floor(u) - 0.5
    fv = v - row
    # حرشفة: تعلو نحو حافتها السفلى وتنخفض عند حدودها
    edge = 1 - np.clip((np.abs(fu) * 2) ** 1.6 + (1 - fv) ** 2 * 0.0, 0, 1)
    scale = fv ** 1.4 * edge
    return scale, fv, fu


def sdf_pine(p):
    q = p * np.array([1, 1 / 1.05, 1], np.float32)
    r = np.sqrt((q ** 2).sum(-1))
    b, _, _ = pine_bump(p)
    pole = np.clip(1 - (p[..., 1] / (r + 1e-6)) ** 2, 0, 1) ** 0.8
    return (r - 0.90 - 0.11 * b * pole) * 0.6



def sdf_sphere(p):
    return np.sqrt((p ** 2).sum(-1)) - 1.0


def sdf_barrel(p, hy=0.80, r=0.16):
    x, y, z = p[..., 0], p[..., 1], p[..., 2]
    rho = np.sqrt(x * x + z * z)
    t = np.clip(y / hy, -1, 1)
    R = 0.86 * (1 - 0.10 * t * t) - r
    qx = rho - R
    qy = np.abs(y) - (hy - r)
    out = np.sqrt(np.maximum(qx, 0) ** 2 + np.maximum(qy, 0) ** 2)
    return (out + np.minimum(np.maximum(qx, qy), 0) - r) * 0.85


def cap_parts(p):
    r = np.sqrt((p ** 2).sum(-1)) + 1e-6
    phi = np.arctan2(p[..., 2], p[..., 0])
    lat = np.abs(p[..., 1]) / r
    edge = 0.70 + 0.12 * (0.5 + 0.5 * np.cos(8 * phi)) ** 0.6
    return r, phi, lat, edge


def sdf_capped(p):
    r, phi, lat, edge = cap_parts(p)
    ball = r - 0.95
    fil = 0.5 + 0.5 * np.cos(np.hypot((phi * 8 / np.pi) % 2 - 1, (np.arcsin(np.clip(lat, 0, 1)) * 9) % 2 - 1) * 9)
    cap = np.maximum(r - (1.0 + 0.012 * fil), (edge - lat) * 1.2)
    return np.minimum(ball, cap) * 0.9

SHAPES = {
    'melon': (lambda p: sdf_fluted(p, ry=1.28, n=12, k=0.16, sharp=0.5), 1.32),
    'pumpkin': (lambda p: sdf_fluted(p, ry=0.95, n=14, k=0.16, sharp=0.45), 1.0),
    'spool': (sdf_spool, 0.98),
    'star': (sdf_star, 1.05),
    'pine': (sdf_pine, 1.12),
    'crescent': (sdf_crescent, 1.05),
    'shell': (sdf_shell, 1.08),
    'sphere': (sdf_sphere, 1.0),
    'barrel': (sdf_barrel, 1.0),
    'capped': (sdf_capped, 1.03),
    'oval': (lambda p: sdf_fluted(p, ry=1.22, n=1, k=0.0), 1.24),
}

# ───────── تتبّع الأشعة ─────────

def march(sdf, w, h, half_w, half_h, xform):
    ys, xs = np.mgrid[0:h, 0:w].astype(np.float32)
    X = (xs + 0.5 - w / 2) / (w / 2) * half_w
    Y = (ys + 0.5 - h / 2) / (h / 2) * half_h
    t = np.zeros_like(X); hit = np.zeros(X.shape, bool); alive = np.ones(X.shape, bool)
    z0 = 2.0
    idx = np.nonzero(alive)
    Xf, Yf = X.ravel(), Y.ravel(); tf = t.ravel(); hitf = hit.ravel()
    act = np.arange(Xf.size)
    for _ in range(140):
        if act.size == 0: break
        P = np.stack([Xf[act], Yf[act], z0 - tf[act]], -1)
        d = sdf(xform(P))
        tf[act] += np.maximum(d, 0.002)
        h_ = d < 0.0015
        hitf[act[h_]] = True
        keep = (~h_) & (tf[act] < 4.0)
        act = act[keep]
    hit = hitf.reshape(X.shape); t = tf.reshape(X.shape)
    P = np.stack([X, Y, z0 - t], -1)
    e = 0.0025
    def f(dp): return sdf(xform(P + np.array(dp, np.float32)))
    n = np.stack([f([e, 0, 0]) - f([-e, 0, 0]), f([0, e, 0]) - f([0, -e, 0]), f([0, 0, e]) - f([0, 0, -e])], -1)
    n /= np.linalg.norm(n, axis=-1, keepdims=True) + 1e-9
    return hit, n, P


def render_shape(shape, alb_fn, var, gloss=1.0, shin=110, trans=False, yaw=0.0, tilt=0.0):
    sdf, hy = SHAPES[shape]
    half_w, half_h = PAD, max(hy, 0.6) * PAD / 1.0 * 1.0
    w = W * SS
    h = int(round(w * half_h / half_w))
    a = yaw + var * (0.15 if shape in ('star', 'crescent', 'shell') else 0.45)
    xform = lambda P: roty(rotx(P, tilt), a)
    mask, n, P = march(sdf, w, h, half_w, half_h, xform)
    po = xform(P)                                       # نقطة السطح في إحداثيات الشكل
    nimg = n                                            # الصورة: y للأسفل كما في render_beads
    alb = alb_fn(po, nimg, var)
    col = shade(mask, nimg, alb, gloss=gloss, shin=shin, amb=0.35 if trans else 0.24)
    if trans:
        col = col * 0.8 + alb * 0.35
    rgba = np.concatenate([np.clip(col, 0, 1), mask[..., None].astype(np.float32)], -1)
    rgba[~mask] = 0
    im = Image.fromarray((rgba * 255).astype(np.uint8), 'RGBA')
    # قصّ متماثل حول محور الخيط
    ys, xs = np.nonzero(mask)
    cx = w / 2
    hw = int(np.ceil(max(cx - xs.min(), xs.max() + 1 - cx))) + 2
    im = im.crop((int(cx - hw), max(ys.min() - 2, 0), int(cx + hw), min(ys.max() + 3, h)))
    nw = W * im.width // (W * SS)
    return im.resize((max(nw, 8), max(im.height * nw // im.width, 8)), Image.LANCZOS)

# ───────── المواد ─────────

def m_amber(nz, seed):
    def f(p, n, var):
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        return rb.translucent((0.30, 0.06, 0.01), (0.80, 0.36, 0.04), (1.0, 0.74, 0.25), (x * 0.8, y * 0.6, z), p, nz, seed + var, clouds=0.55)
    return f


def m_ebony(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        g = nz.fbm(q[..., 0] * 1.2, q[..., 1] * 12, q[..., 2] * 1.2, 3)
        streak = smooth(0.55, 0.8, nz.fbm(q[..., 0] * 3 + 9, q[..., 1] * 30, q[..., 2] * 3, 2))
        base = mix((0.035, 0.025, 0.02), (0.16, 0.09, 0.05), g)
        return mix(base, (0.25, 0.15, 0.09), streak * 0.35)
    return f


def m_ivory(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        g = nz.fbm(q[..., 0] * 2, q[..., 1] * 2, q[..., 2] * 2, 3)
        lines = smooth(0.62, 0.72, nz.fbm(q[..., 0] * 1, q[..., 1] * 18, q[..., 2] * 1, 2))
        base = mix((0.84, 0.77, 0.60), (0.96, 0.92, 0.80), g)
        return mix(base, (0.78, 0.68, 0.50), lines * 0.25)
    return f


def m_turq(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        blot = nz.fbm(q[..., 0] * 2.5, q[..., 1] * 2.5, q[..., 2] * 2.5, 4)
        base = mix((0.10, 0.52, 0.50), (0.28, 0.74, 0.68), blot)
        vn = nz.fbm(q[..., 0] * 3.4 + 40, q[..., 1] * 3.4, q[..., 2] * 3.4, 4)
        ridge = 1 - np.abs(vn - 0.5) * 2
        veins = smooth(0.94, 0.98, ridge) * smooth(0.40, 0.70, nz.fbm(q[..., 0] * 1.3 + 7, q[..., 1] * 1.3, q[..., 2] * 1.3, 2))
        return mix(base, (0.42, 0.30, 0.16), veins * 0.95)
    return f


def m_pine(nz, seed):
    def f(p, n, var):
        b, fv, fu = pine_bump(p)
        R = rot(seed + var); q = p @ R.T
        g = nz.fbm(q[..., 0] * 6, q[..., 1] * 6, q[..., 2] * 6, 3)
        base = mix((0.30, 0.15, 0.07), (0.50, 0.29, 0.14), g)
        base = mix(base, (0.58, 0.36, 0.18), smooth(0.5, 1.0, b) * 0.6)
        return mix(base, (0.10, 0.05, 0.02), smooth(0.25, 0.0, b) * 0.85)
    return f


def m_carnelian(nz, seed):
    def f(p, n, var):
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        return rb.translucent((0.16, 0.01, 0.01), (0.50, 0.05, 0.03), (0.92, 0.28, 0.14), (x * 0.8, y * 0.8, z * 2), p, nz, seed + var, clouds=0.35)
    return f


def m_jade(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        c = nz.fbm(q[..., 0] * 2.2, q[..., 1] * 2.2, q[..., 2] * 2.2, 4)
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        t = rb.translucent((0.30, 0.36, 0.15), (0.55, 0.62, 0.33), (0.80, 0.86, 0.58), (x * 0.7, y * 0.7, z), p, nz, seed + var, clouds=0.3)
        return t * 0.7 + mix((0.50, 0.58, 0.32), (0.70, 0.76, 0.50), c) * 0.3
    return f


def m_pearl(nz, seed):
    def f(p, n, var):
        t = n[..., 2]
        base = mix((0.86, 0.83, 0.77), (0.99, 0.97, 0.93), t)
        irid = 0.05 * np.stack([np.sin(t * 9 + p[..., 1] * 3), np.sin(t * 9 + 2), np.sin(t * 9 + 4)], -1)
        return base + irid
    return f


def m_pearl_gold(nz, seed):
    pearl = m_pearl(nz, seed)
    def f(p, n, var):
        r, phi, lat, edge = cap_parts(p)
        base = pearl(p, n, var)
        gold = np.array((1.0, 0.78, 0.32), np.float32)
        fil = 0.5 + 0.5 * np.cos(np.hypot((phi * 8 / np.pi) % 2 - 1, (np.arcsin(np.clip(lat, 0, 1)) * 9) % 2 - 1) * 9)
        g = mix(gold * 0.45, gold, smooth(0.25, 0.6, fil))
        return mix(base, g, smooth(0.962, 0.975, r))
    return f


def m_onyx_gold(nz, seed):
    def f(p, n, var):
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        phi = np.arctan2(z, x)
        u = phi / np.pi * 4 + var * 0.3
        v = y * 2.6
        # نقش هندسي: معيّنات ونجوم متداخلة
        a = np.abs(np.sin(u * np.pi + v * np.pi) * np.sin(u * np.pi - v * np.pi))
        b = np.abs(np.cos(u * np.pi * 2) * np.cos(v * np.pi * 2))
        lines = np.maximum(smooth(0.10, 0.02, a), smooth(0.93, 0.99, b))
        rings = smooth(0.05, 0.0, np.abs(np.abs(y) - 0.58)) + smooth(0.03, 0.0, np.abs(np.abs(y) - 0.66))
        cut = smooth(0.66, 0.70, np.abs(y))       # الطرفان أسودان بلا نقش
        gold = np.clip(lines * (1 - cut) + rings, 0, 1)
        black = mix((0.02, 0.02, 0.02), (0.07, 0.065, 0.06), nz.fbm(x * 3, y * 3, z * 3, 2))
        return mix(black, (0.95, 0.74, 0.32), gold)
    return f


def m_lapis_royal(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        b = nz.fbm(q[..., 0] * 2.6, q[..., 1] * 2.6, q[..., 2] * 2.6, 4)
        base = mix((0.04, 0.07, 0.30), (0.12, 0.20, 0.58), b)
        sp = nz(q[..., 0] * 34 + 1, q[..., 1] * 34, q[..., 2] * 34)
        cl = smooth(0.55, 0.75, nz.fbm(q[..., 0] * 4 + 5, q[..., 1] * 4, q[..., 2] * 4, 2))
        base = mix(base, (0.85, 0.70, 0.30), smooth(0.86, 0.93, sp) * (0.4 + 0.6 * cl))
        return mix(base, (0.30, 0.32, 0.40), smooth(0.7, 0.85, nz.fbm(q[..., 0] * 3 + 9, q[..., 1] * 3, q[..., 2] * 3, 2)) * 0.3)
    return f


def m_oud(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T * 0.3 + p * 0.7
        g = nz.fbm(q[..., 0] * 9, q[..., 1] * 0.8, q[..., 2] * 9, 3)
        dark = smooth(0.5, 0.75, nz.fbm(q[..., 0] * 18 + 3, q[..., 1] * 1.5, q[..., 2] * 18, 2))
        base = mix((0.24, 0.14, 0.08), (0.42, 0.27, 0.16), g)
        return mix(base, (0.10, 0.06, 0.03), dark * 0.75)
    return f


def m_jade_green(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        c = nz.fbm(q[..., 0] * 2.4, q[..., 1] * 2.4, q[..., 2] * 2.4, 4)
        t = rb.translucent((0.01, 0.20, 0.05), (0.06, 0.45, 0.12), (0.45, 0.85, 0.40), (p[..., 0] * 0.8, p[..., 1] * 0.8, p[..., 2]), p, nz, seed + var, clouds=0.6)
        return t * 0.65 + mix((0.04, 0.32, 0.10), (0.18, 0.58, 0.24), c) * 0.3
    return f


def m_tiger(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        w = nz.fbm(q[..., 0] * 1.2, q[..., 1] * 1.2, q[..., 2] * 1.2, 3)
        w2 = nz.fbm(q[..., 0] * 6 + 4, q[..., 1] * 1.5, q[..., 2] * 6, 2)
        band = 0.5 + 0.5 * np.sin((q[..., 1] * 3.2 + w * 1.6 + w2 * 0.6) * np.pi)
        sheen = np.clip(np.abs(n[..., 0] * 0.8 + n[..., 1] * 0.5), 0, 1)   # بريق يتغير مع الاتجاه
        dark = (0.30, 0.15, 0.04); gold = (0.72, 0.47, 0.14); light = (0.96, 0.76, 0.36)
        c = mix(dark, gold, smooth(0.15, 0.85, band))
        return mix(c, light, smooth(0.5, 1.0, band) * sheen * 0.7)
    return f


def m_amber_barrel(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        w = nz.fbm(q[..., 0] * 1.4, q[..., 1] * 1.4, q[..., 2] * 1.4, 4)
        sw = 0.5 + 0.5 * np.sin((q[..., 0] * 2.5 + q[..., 1] * 1.5 + w * 6) * np.pi)
        c = mix((0.72, 0.34, 0.07), (0.92, 0.62, 0.20), sw)
        return mix(c, (0.98, 0.78, 0.38), smooth(0.8, 1.0, sw) * 0.5)
    return f


def m_malachite(nz, seed):
    def f(p, n, var):
        R = rot(seed + var); q = p @ R.T
        w = nz.fbm(q[..., 0] * 1.5, q[..., 1] * 1.5, q[..., 2] * 1.5, 3)
        d = np.sqrt((q[..., 0] + 0.6) ** 2 + (q[..., 1] - 0.3) ** 2) + w * 0.6
        band = 0.5 + 0.5 * np.sin(d * 26)
        c = mix((0.01, 0.20, 0.12), (0.06, 0.48, 0.30), smooth(0.2, 0.8, band))
        return mix(c, (0.40, 0.80, 0.62), smooth(0.88, 0.99, band) * 0.7)
    return f


def _q(p, seed, var):
    return p @ rot(seed + var).T


def m_tiger_purple(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        w = nz.fbm(q[..., 0] * 1.3, q[..., 1] * 1.3, q[..., 2] * 1.3, 3)
        band = 0.5 + 0.5 * np.sin((q[..., 1] * 3.6 + w * 2.2) * np.pi)
        sheen = np.clip(np.abs(n[..., 0] * 0.8 + n[..., 1] * 0.5), 0, 1)
        c = mix((0.08, 0.04, 0.16), (0.30, 0.16, 0.52), smooth(0.15, 0.85, band))
        return mix(c, (0.55, 0.50, 1.0), smooth(0.5, 1.0, band) * sheen * 0.75)
    return f


def m_obsidian(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        band = 0.5 + 0.5 * np.sin((q[..., 1] * 7 + nz.fbm(q[..., 0] * 2, q[..., 1] * 2, q[..., 2] * 2, 2) * 3) * np.pi)
        sheen = np.clip(np.abs(n[..., 0]) * 1.2, 0, 1)
        return mix((0.015, 0.015, 0.02), (0.22, 0.22, 0.26), band * sheen * 0.6)
    return f


def m_turq_african(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        b = nz.fbm(q[..., 0] * 2.5, q[..., 1] * 2.5, q[..., 2] * 2.5, 4)
        base = mix((0.24, 0.66, 0.70), (0.48, 0.86, 0.86), b)
        spots = smooth(0.70, 0.76, nz.fbm(q[..., 0] * 7 + 3, q[..., 1] * 7, q[..., 2] * 7, 3))
        brown = smooth(0.74, 0.80, nz.fbm(q[..., 0] * 5 + 11, q[..., 1] * 5, q[..., 2] * 5, 3))
        base = mix(base, (0.05, 0.14, 0.17), spots * 0.9)
        return mix(base, (0.40, 0.28, 0.16), brown * 0.8)
    return f


def m_hematite(nz, seed):
    def f(p, n, var):
        sky = smooth(-0.15, 0.35, -n[..., 1])               # انعكاس سماء معدنية: أعلى فاتح وأسفل داكن
        rim = smooth(0.5, 0.95, 1 - n[..., 2])
        c = mix((0.07, 0.07, 0.08), (0.62, 0.64, 0.68), sky)
        return mix(c, (0.30, 0.31, 0.34), rim * 0.4)
    return f


def m_onyx(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        return mix((0.01, 0.012, 0.025), (0.05, 0.06, 0.11), nz.fbm(q[..., 0] * 2, q[..., 1] * 2, q[..., 2] * 2, 3))
    return f


def m_kyanite(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        fib = nz.fbm(q[..., 0] * 1.2, q[..., 1] * 10, q[..., 2] * 1.2, 4)
        base = mix((0.05, 0.12, 0.40), (0.22, 0.40, 0.80), fib)
        light = smooth(0.62, 0.72, nz.fbm(q[..., 0] * 1.5 + 6, q[..., 1] * 14, q[..., 2] * 1.5, 3))
        dark = smooth(0.72, 0.78, nz.fbm(q[..., 0] * 6 + 9, q[..., 1] * 6, q[..., 2] * 6, 3))
        base = mix(base, (0.55, 0.65, 0.88), light * 0.5)
        return mix(base, (0.03, 0.04, 0.10), dark * 0.85)
    return f


def m_agate_purple(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        w = nz.fbm(q[..., 0] * 1.6, q[..., 1] * 1.6, q[..., 2] * 1.6, 4)
        band = 0.5 + 0.5 * np.sin((q[..., 0] * 2 + q[..., 1] * 3 + w * 5) * np.pi)
        c = mix((0.50, 0.36, 0.66), (0.82, 0.72, 0.92), band)
        vein = smooth(0.70, 0.80, nz.fbm(q[..., 0] * 3 + 2, q[..., 1] * 3, q[..., 2] * 3, 3))
        return mix(c, (0.28, 0.12, 0.42), vein * 0.8)
    return f


def m_ruby(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        t = rb.translucent((0.10, 0.0, 0.02), (0.36, 0.02, 0.07), (0.72, 0.12, 0.20), (p[..., 0] * 0.8, p[..., 1] * 0.8, p[..., 2]), p, nz, seed + var, clouds=0.5)
        inc = smooth(0.70, 0.78, nz.fbm(q[..., 0] * 5, q[..., 1] * 5, q[..., 2] * 5, 3))
        return mix(t, (0.10, 0.0, 0.02), inc * 0.6)
    return f


def m_agate_green(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        b = nz.fbm(q[..., 0] * 2.2, q[..., 1] * 2.2, q[..., 2] * 2.2, 4)
        c = mix((0.06, 0.32, 0.22), (0.26, 0.58, 0.42), b)
        white = smooth(0.62, 0.74, nz.fbm(q[..., 0] * 3 + 4, q[..., 1] * 3, q[..., 2] * 3, 3))
        return mix(c, (0.80, 0.88, 0.84), white * 0.75)
    return f


def m_labradorite(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        b = nz.fbm(q[..., 0] * 2.5, q[..., 1] * 2.5, q[..., 2] * 2.5, 4)
        c = mix((0.30, 0.33, 0.36), (0.58, 0.61, 0.63), b)
        streak = smooth(0.62, 0.70, nz.fbm(q[..., 0] * 1.5, q[..., 1] * 9, q[..., 2] * 1.5, 3))
        c = mix(c, (0.10, 0.11, 0.13), streak * 0.7)
        patch = smooth(0.48, 0.66, nz.fbm(q[..., 0] * 1.8 + 7, q[..., 1] * 1.8, q[..., 2] * 1.8, 3))
        view = np.clip(1.2 - np.abs(n[..., 2] - 0.55) * 1.8, 0, 1)
        return mix(c, (0.22, 0.58, 1.0), patch * view)
    return f


def m_emerald(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        b = nz.fbm(q[..., 0] * 2.4, q[..., 1] * 2.4, q[..., 2] * 2.4, 4)
        c = mix((0.02, 0.26, 0.15), (0.10, 0.52, 0.30), b)
        pale = smooth(0.64, 0.74, nz.fbm(q[..., 0] * 2 + 5, q[..., 1] * 6, q[..., 2] * 2, 3))
        dark = smooth(0.74, 0.80, nz.fbm(q[..., 0] * 7 + 1, q[..., 1] * 7, q[..., 2] * 7, 2))
        c = mix(c, (0.66, 0.84, 0.76), pale * 0.6)
        return mix(c, (0.01, 0.08, 0.05), dark * 0.8)
    return f


def m_billiard(nz, seed):
    """بلياردو عنابي وكريمي: الخرزة الأولى نصفان، والثانية عنابية، والثالثة كريمية بحزام عنابي."""
    def f(p, n, var):
        q = _q(p, seed, 0)
        g = nz.fbm(q[..., 0] * 3, q[..., 1] * 3, q[..., 2] * 3, 2)
        red = mix((0.50, 0.12, 0.14), (0.66, 0.22, 0.24), g)
        cream = mix((0.90, 0.84, 0.66), (0.98, 0.94, 0.80), g)
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        if var == 1:
            return red
        if var == 0:
            split = smooth(-0.02, 0.02, x * 0.85 + y * 0.5)
        else:
            split = 1 - smooth(0.30, 0.34, np.abs(y * 0.9 - x * 0.35))
        return mix(cream, red, split)
    return f


def m_sorental(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        w = nz.fbm(q[..., 0] * 1.4, q[..., 1] * 1.4, q[..., 2] * 1.4, 4)
        teal = smooth(0.52, 0.70, nz.fbm(q[..., 0] * 1.8 + 3, q[..., 1] * 1.8, q[..., 2] * 1.8, 4))
        c = mix((0.04, 0.02, 0.02), (0.10, 0.05, 0.04), w)
        c = mix(c, (0.04, 0.22, 0.26), teal * 0.9)
        vn = nz.fbm(q[..., 0] * 2.2 + 21, q[..., 1] * 2.2, q[..., 2] * 2.2, 4)
        vein = smooth(0.93, 0.985, 1 - np.abs(vn - 0.5) * 2) * smooth(0.45, 0.65, teal + 0.3)
        return mix(c, (0.86, 0.76, 0.56), vein)
    return f


def m_faturan_green(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        b = nz.fbm(q[..., 0] * 1.6, q[..., 1] * 1.6, q[..., 2] * 1.6, 4)
        c = mix((0.48, 0.48, 0.32), (0.70, 0.70, 0.54), b)
        w = nz.fbm(q[..., 0] * 1.2 + 9, q[..., 1] * 1.2, q[..., 2] * 1.2, 3)
        swirl = smooth(0.46, 0.66, nz.fbm(q[..., 0] * 2.5 + w * 2, q[..., 1] * 2.5, q[..., 2] * 2.5, 4))
        c = mix(c, (0.74, 0.50, 0.18), swirl * 0.9)
        core = smooth(0.72, 0.85, nz.fbm(q[..., 0] * 3 + 5, q[..., 1] * 3, q[..., 2] * 3, 3))
        return mix(c, (0.55, 0.30, 0.10), core * swirl * 0.8)
    return f


def m_bowling_blue(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        return mix((0.08, 0.36, 0.72), (0.16, 0.48, 0.84), nz.fbm(q[..., 0] * 2, q[..., 1] * 2, q[..., 2] * 2, 2))
    return f


def m_rainbow_wood(nz, seed):
    """خشب كافور ملوّن بطبقات: أحمر وأخضر وبني داكن، حلقات حول محور مائل."""
    def f(p, n, var):
        a = 0.5 + var * 0.35
        ax = np.array([np.sin(a) * 0.55, np.cos(a) * 0.35, 0.76], np.float32)
        ax /= np.linalg.norm(ax)
        d = p @ ax
        w = nz.fbm(p[..., 0] * 1.5, p[..., 1] * 1.5, p[..., 2] * 1.5, 3) * 0.25
        t = (d + w * 0.5) * 17
        k = np.floor(t) % 3
        fr = t - np.floor(t)
        red = np.array((0.78, 0.20, 0.10), np.float32); green = np.array((0.42, 0.62, 0.18), np.float32); dark = np.array((0.16, 0.10, 0.06), np.float32)
        c = np.where((k == 0)[..., None], red, np.where((k == 1)[..., None], green, dark))
        grain = nz.fbm(p[..., 0] * 30, p[..., 1] * 30, p[..., 2] * 30, 2)
        c = c * (0.85 + 0.3 * grain[..., None])
        edge = smooth(0.0, 0.08, fr) * smooth(1.0, 0.92, fr)
        return c * (0.6 + 0.4 * edge[..., None])
    return f


def m_faturan_apricot(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        w = nz.fbm(q[..., 0] * 1.3, q[..., 1] * 1.3, q[..., 2] * 1.3, 4)
        sw = 0.5 + 0.5 * np.sin((q[..., 0] * 3 + q[..., 1] * 2 + w * 7) * np.pi)
        c = mix((0.78, 0.22, 0.10), (0.92, 0.40, 0.20), w)
        return mix(c, (1.0, 0.66, 0.48), smooth(0.7, 1.0, sw) * 0.65)
    return f


def m_yusr_inlay(nz, seed):
    """يسر مطعّم: أسود بنقاط فضية كثيفة، وفيه رقع كهرمان في وسط كل منها حبة لازورد أو مرجان."""
    t = 1 / np.sqrt(3)
    dirs0 = np.array([[t, t, t], [t, -t, -t], [-t, t, -t], [-t, -t, t]], np.float32)
    def f(p, n, var):
        R = rot(seed + var * 7)
        dirs = dirs0 @ R.T
        u = p / (np.linalg.norm(p, axis=-1, keepdims=True) + 1e-6)
        dots = u @ dirs.T                       # (…,4)
        k = np.argmax(dots, -1)
        best = np.max(dots, -1)
        w = nz.fbm(u[..., 0] * 3, u[..., 1] * 3, u[..., 2] * 3, 2) * 0.05
        patch = smooth(0.80, 0.82, best + w)
        rim = smooth(0.77, 0.79, best + w) - patch
        stone = smooth(0.952, 0.96, best)
        # نقاط الفضة
        a = 78
        jit = nz.fbm(u[..., 0] * 9, u[..., 1] * 9, u[..., 2] * 9, 2) * 1.5
        sd = np.sin(u[..., 0] * a + jit) * np.sin(u[..., 1] * a + jit) * np.sin(u[..., 2] * a)
        silver = smooth(0.50, 0.68, np.abs(sd))
        black = mix((0.02, 0.02, 0.02), (0.06, 0.05, 0.045), nz.fbm(p[..., 0] * 3, p[..., 1] * 3, p[..., 2] * 3, 2))
        c = mix(black, (0.82, 0.82, 0.84), silver * 0.9)
        amb = mix((0.80, 0.42, 0.06), (0.95, 0.66, 0.18), nz.fbm(p[..., 0] * 4, p[..., 1] * 4, p[..., 2] * 4, 3))
        c = mix(c, (0.03, 0.03, 0.03), rim)
        c = mix(c, amb, patch)
        blue = np.array((0.10, 0.20, 0.62), np.float32); red = np.array((0.78, 0.12, 0.10), np.float32)
        gem = np.where(((k + var) % 2 == 0)[..., None], blue, red)
        return mix(c, gem, stone)
    return f


def m_blue_gold_resin(nz, seed):
    """راتنج شفاف: كحلي عميق تتخلله خيوط ودوّامات صفراء كهرمانية ومناطق صافية."""
    def f(p, n, var):
        q = _q(p, seed, var)
        w = nz.fbm(q[..., 0] * 1.2, q[..., 1] * 1.2, q[..., 2] * 1.2, 3)
        depth = np.clip(p[..., 2], 0, 1)
        base = mix((0.01, 0.015, 0.07), (0.05, 0.08, 0.32), nz.fbm(q[..., 0] * 1.8, q[..., 1] * 1.8, q[..., 2] * 1.8, 3))
        base = mix(base, (0.10, 0.18, 0.55), smooth(0.6, 0.8, nz.fbm(q[..., 0] * 3 + 4, q[..., 1] * 3, q[..., 2] * 3, 3)) * 0.6)
        r = nz.fbm(q[..., 0] * 2.0 + w * 2.2 + 7, q[..., 1] * 2.0, q[..., 2] * 2.0, 4)
        wisp = smooth(0.90, 0.98, 1 - np.abs(r - 0.5) * 2) * smooth(0.45, 0.65, w)
        blob = smooth(0.67, 0.74, nz.fbm(q[..., 0] * 2.6 + 13, q[..., 1] * 2.6, q[..., 2] * 2.6, 4))
        gold = mix((0.45, 0.32, 0.03), (0.90, 0.74, 0.18), depth)
        c = mix(base, gold, np.clip(wisp * 0.8 + blob * 0.85, 0, 1))
        clear = smooth(0.70, 0.80, nz.fbm(q[..., 0] * 1.6 + 30, q[..., 1] * 1.6, q[..., 2] * 1.6, 3))
        return mix(c, (0.42, 0.46, 0.55), clear * 0.45)
    return f


def _marble(nz, q, lo, hi, vein, freq=2.0, warp=5.0, vthr=(0.82, 0.97), amount=0.85):
    w = nz.fbm(q[..., 0] * 1.3, q[..., 1] * 1.3, q[..., 2] * 1.3, 4)
    c = mix(lo, hi, nz.fbm(q[..., 0] * 2.2 + 3, q[..., 1] * 2.2, q[..., 2] * 2.2, 3))
    band = 0.5 + 0.5 * np.sin((q[..., 0] * freq + q[..., 1] * freq * 0.7 + w * warp) * np.pi)
    return mix(c, vein, smooth(vthr[0], vthr[1], band) * amount)


def m_bk_coral(nz, seed):
    def f(p, n, var):
        return _marble(nz, _q(p, seed, var), (1.0, 0.62, 0.52), (1.0, 0.80, 0.68), (1.0, 0.94, 0.84), freq=1.6, vthr=(0.70, 0.95))
    return f


def m_bk_sky(nz, seed):
    def f(p, n, var):
        return _marble(nz, _q(p, seed, var), (0.22, 0.55, 0.88), (0.45, 0.74, 0.97), (0.90, 0.95, 1.0), freq=2.4, vthr=(0.80, 0.97))
    return f


def m_bk_raspberry(nz, seed):
    def f(p, n, var):
        return _marble(nz, _q(p, seed, var), (0.80, 0.18, 0.30), (0.94, 0.36, 0.46), (0.98, 0.88, 0.88), freq=2.0, warp=6.0, vthr=(0.72, 0.95), amount=0.9)
    return f


def m_bk_apple(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        c = mix((0.50, 0.58, 0.22), (0.74, 0.80, 0.40), nz.fbm(q[..., 0] * 2.5, q[..., 1] * 2.5, q[..., 2] * 2.5, 4))
        dark = smooth(0.66, 0.76, nz.fbm(q[..., 0] * 4 + 8, q[..., 1] * 4, q[..., 2] * 4, 3))
        light = smooth(0.66, 0.78, nz.fbm(q[..., 0] * 3 + 2, q[..., 1] * 3, q[..., 2] * 3, 3))
        c = mix(c, (0.32, 0.38, 0.12), dark * 0.7)
        return mix(c, (0.88, 0.90, 0.62), light * 0.6)
    return f


def m_bk_chernobyl(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        c = _marble(nz, q, (0.52, 0.58, 0.54), (0.76, 0.81, 0.77), (0.95, 0.96, 0.93), freq=2.2, vthr=(0.65, 0.92), amount=0.8)
        dk = smooth(0.70, 0.80, nz.fbm(q[..., 0] * 3 + 21, q[..., 1] * 3, q[..., 2] * 3, 3))
        return mix(c, (0.25, 0.28, 0.30), dk * 0.7)
    return f


def m_bk_multicolor(nz, seed):
    pal = np.array([(0.78, 0.12, 0.10), (0.95, 0.72, 0.10), (0.12, 0.25, 0.65), (0.15, 0.50, 0.25), (0.45, 0.24, 0.10), (0.92, 0.86, 0.72), (0.55, 0.15, 0.40)], np.float32)
    def f(p, n, var):
        q = _q(p, seed, var)
        w = nz.fbm(q[..., 0] * 1.5, q[..., 1] * 1.5, q[..., 2] * 1.5, 3)
        v = nz.fbm(q[..., 0] * 2.0 + w * 2, q[..., 1] * 2.0, q[..., 2] * 2.0, 3)
        k = np.clip((v * 1.6 - 0.3) * len(pal), 0, len(pal) - 1).astype(int)
        c = pal[k]
        return c * (0.85 + 0.3 * nz.fbm(q[..., 0] * 9, q[..., 1] * 9, q[..., 2] * 9, 2))[..., None]
    return f


def m_bk_yellow(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        c = mix((0.96, 0.74, 0.06), (1.0, 0.86, 0.28), nz.fbm(q[..., 0] * 2, q[..., 1] * 2, q[..., 2] * 2, 3))
        return mix(c, (1.0, 0.94, 0.62), smooth(0.68, 0.80, nz.fbm(q[..., 0] * 3 + 6, q[..., 1] * 3, q[..., 2] * 3, 3)) * 0.5)
    return f


def m_bk_goldleaf(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        t = rb.translucent((0.35, 0.14, 0.01), (0.82, 0.46, 0.06), (1.0, 0.78, 0.30), (p[..., 0] * 0.8, p[..., 1] * 0.8, p[..., 2]), p, nz, seed + var, clouds=0.3)
        flake = smooth(0.70, 0.74, nz.fbm(q[..., 0] * 11, q[..., 1] * 11, q[..., 2] * 11, 3))
        return mix(t, (1.0, 0.86, 0.40), flake)
    return f


def m_bk_tortoise(nz, seed):
    def f(p, n, var):
        q = _q(p, seed, var)
        c = mix((0.55, 0.30, 0.09), (0.84, 0.55, 0.22), nz.fbm(q[..., 0] * 2.2, q[..., 1] * 2.2, q[..., 2] * 2.2, 4))
        sp = smooth(0.62, 0.72, nz.fbm(q[..., 0] * 3.4 + 4, q[..., 1] * 3.4, q[..., 2] * 3.4, 4))
        return mix(c, (0.16, 0.08, 0.03), sp * 0.85)
    return f


NEW = {
    # id: شكل، مادة، لمعان، شفاف، فاصلة، ميل
    'amber_melon':   dict(shape='melon', mat=m_amber, gloss=1.0, trans=True, disc='same', tilt=0.0),
    'ebony_spool':   dict(shape='spool', mat=m_ebony, gloss=0.85, trans=False, disc='silver', tilt=0.32),
    'ivory_pumpkin': dict(shape='pumpkin', mat=m_ivory, gloss=0.55, trans=False, disc='gold', tilt=0.0),
    'turq_star':     dict(shape='star', mat=m_turq, gloss=0.6, trans=False, disc='silver', tilt=0.0),
    'pine_wood':     dict(shape='pine', mat=m_pine, gloss=0.45, trans=False, disc='woodred', tilt=0.0),
    'crescent':      dict(shape='crescent', mat=m_carnelian, gloss=1.0, trans=True, disc='same', tilt=0.0),
    'jade_spool':    dict(shape='spool', mat=m_jade, gloss=0.9, trans=True, disc='gold', tilt=0.32),
    'shell_pearl':   dict(shape='shell', mat=m_pearl, gloss=0.75, trans=False, disc='gold', tilt=0.0),
    'pearl_gold':    dict(shape='capped', mat=m_pearl_gold, gloss=0.85, trans=False, disc='gold', tilt=0.0),
    'onyx_gold':     dict(shape='barrel', mat=m_onyx_gold, gloss=0.55, trans=False, disc='gold', tilt=0.22),
    'lapis_royal':   dict(shape='sphere', mat=m_lapis_royal, gloss=0.95, trans=False, disc='gold', tilt=0.0),
    'oud_barrel':    dict(shape='barrel', mat=m_oud, gloss=0.45, trans=False, disc='woodred', tilt=0.22),
    'jade_green':    dict(shape='sphere', mat=m_jade_green, gloss=1.0, trans=True, disc='silver', tilt=0.0),
    'tiger_eye':     dict(shape='sphere', mat=m_tiger, gloss=1.0, trans=False, disc='silver', tilt=0.0),
    'amber_barrel':  dict(shape='barrel', mat=m_amber_barrel, gloss=0.9, trans=False, disc='same', tilt=0.22),
    'malachite':     dict(shape='sphere', mat=m_malachite, gloss=1.0, trans=False, disc='gold', tilt=0.0),
    'tiger_purple':  dict(shape='sphere', mat=m_tiger_purple, gloss=1.0, trans=False, disc='silver', tilt=0.0),
    'obsidian':      dict(shape='sphere', mat=m_obsidian, gloss=1.2, trans=False, disc='silver', tilt=0.0),
    'turq_african':  dict(shape='sphere', mat=m_turq_african, gloss=0.7, trans=False, disc='silver', tilt=0.0),
    'hematite':      dict(shape='sphere', mat=m_hematite, gloss=1.4, trans=False, disc='silver', tilt=0.0),
    'onyx':          dict(shape='sphere', mat=m_onyx, gloss=1.1, trans=False, disc='silver', tilt=0.0),
    'kyanite':       dict(shape='sphere', mat=m_kyanite, gloss=0.9, trans=False, disc='gold', tilt=0.0),
    'agate_purple':  dict(shape='sphere', mat=m_agate_purple, gloss=0.9, trans=False, disc='silver', tilt=0.0),
    'ruby':          dict(shape='sphere', mat=m_ruby, gloss=1.0, trans=False, disc='gold', tilt=0.0),
    'agate_green':   dict(shape='sphere', mat=m_agate_green, gloss=0.9, trans=False, disc='silver', tilt=0.0),
    'labradorite':   dict(shape='sphere', mat=m_labradorite, gloss=0.9, trans=False, disc='silver', tilt=0.0),
    'emerald':       dict(shape='sphere', mat=m_emerald, gloss=1.0, trans=False, disc='gold', tilt=0.0),
    'billiard':      dict(shape='sphere', mat=m_billiard, gloss=1.0, trans=False, disc='same', tilt=0.0),
    'sorental':      dict(shape='sphere', mat=m_sorental, gloss=1.2, trans=False, disc='same', tilt=0.0),
    'faturan_green': dict(shape='sphere', mat=m_faturan_green, gloss=0.9, trans=False, disc='same', tilt=0.0),
    'bowling_blue':  dict(shape='sphere', mat=m_bowling_blue, gloss=1.1, trans=False, disc='same', tilt=0.0),
    'rainbow_wood':  dict(shape='sphere', mat=m_rainbow_wood, gloss=1.0, trans=False, disc='same', tilt=0.0),
    'faturan_apricot': dict(shape='sphere', mat=m_faturan_apricot, gloss=1.0, trans=False, disc='same', tilt=0.0),
    'yusr_inlay':    dict(shape='sphere', mat=m_yusr_inlay, gloss=1.0, trans=False, disc='same', tilt=0.0),
    'blue_gold':     dict(shape='sphere', mat=m_blue_gold_resin, gloss=1.2, trans=False, disc='same', tilt=0.0),
    'bk_coral':      dict(shape='oval', mat=m_bk_coral, gloss=1.0, trans=False, disc='same', tilt=0.0),
    'bk_sky':        dict(shape='barrel', mat=m_bk_sky, gloss=1.0, trans=False, disc='same', tilt=0.22),
    'bk_raspberry':  dict(shape='sphere', mat=m_bk_raspberry, gloss=1.0, trans=False, disc='same', tilt=0.0),
    'bk_apple':      dict(shape='sphere', mat=m_bk_apple, gloss=0.95, trans=False, disc='same', tilt=0.0),
    'bk_chernobyl':  dict(shape='barrel', mat=m_bk_chernobyl, gloss=0.9, trans=False, disc='same', tilt=0.22),
    'bk_multicolor': dict(shape='barrel', mat=m_bk_multicolor, gloss=1.0, trans=False, disc='gold', tilt=0.22),
    'bk_yellow':     dict(shape='oval', mat=m_bk_yellow, gloss=1.0, trans=False, disc='same', tilt=0.0),
    'bk_goldleaf':   dict(shape='barrel', mat=m_bk_goldleaf, gloss=1.1, trans=True, disc='gold', tilt=0.22),
    'bk_tortoise':   dict(shape='sphere', mat=m_bk_tortoise, gloss=1.0, trans=False, disc='same', tilt=0.0),
}


def render_disc(sid, st, nz, alb):
    w = int(W * 0.92) * rb.SS
    h = int(w * 0.30)
    mask, n, p, xyz = rb.ellipsoid(w, h, ax=1.0, ay=0.30)
    kind = st['disc']
    if kind == 'same':
        a = alb(p, n, 9) * 0.8
        col = shade(mask, n, a, gloss=0.9, shin=60)
    else:
        lo, hi = rb.DISC_MATS[kind]
        x, y, z = xyz
        metal = kind != 'woodred'
        a = mix(lo, hi, 0.5 + 0.5 * n[..., 1] * -1)
        if metal:
            ang = np.arctan2(x, z)
            gran = (np.cos(ang * 34) * 0.5 + 0.5) * smooth(0.2, 0.0, np.abs(y))
            a = mix(a, hi, gran) * (0.75 + 0.35 * gran[..., None])
        col = shade(mask, n, a, gloss=1.2 if metal else 0.8, shin=60)
    return rb.to_img(col, mask, w, h)


def render_imam(sid, st, nz, alb):
    w = W * rb.SS
    h = int(w * 2.6)
    mask, n, p, xyz = rb.revolve(w, h, rb.imam_profile)
    a = alb(p * np.array([1, 0.6, 1], np.float32), n, 5)
    col = shade(mask, n, a, gloss=st['gloss'], shin=120, amb=0.35 if st['trans'] else 0.22)
    if st['trans']:
        col = col * 0.8 + a * 0.35
    return rb.to_img(col, mask, w, h)


if __name__ == '__main__':
    out = sys.argv[1] if len(sys.argv) > 1 else rb.OUT
    only = sys.argv[2].split(',') if len(sys.argv) > 2 else None
    os.makedirs(out, exist_ok=True)
    nz = Noise(5)
    for sid, st in NEW.items():
        if only and sid not in only: continue
        alb = st['mat'](nz, 300 + sum(map(ord, sid)) % 97)
        for v in range(3):
            im = render_shape(st['shape'], alb, v, gloss=st['gloss'], trans=st['trans'], tilt=st['tilt'])
            im.save(os.path.join(out, f'bead_{sid}_{v}.webp'), quality=88, method=6)
        render_disc(sid, st, nz, alb).save(os.path.join(out, f'disc_{sid}.webp'), quality=88, method=6)
        render_imam(sid, st, nz, alb).save(os.path.join(out, f'imam_{sid}.webp'), quality=88, method=6)
        print('done', sid, flush=True)
