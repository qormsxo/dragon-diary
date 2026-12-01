"""
asset/ 폴더의 원본 그림을 앱 리소스(app/src/main/res/drawable-nodpi)로 변환한다.

  - asset/dragon/<감정>.png    → dragon_<키>.webp  (흰 종이 바탕을 지운 투명 512px)
  - asset/background/<방>.png  → room_<키>.webp    (1080px)

사용법 (프로젝트 루트에서):
  pip install pillow numpy scipy
  python tools/convert_assets.py

새 감정이나 방을 추가하면 아래 표와 Models.kt 의 DragonEmotion / Room 에 같은 키를 넣는다.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi")

DRAGONS = {
    "감동": "moved", "감사": "gratitude", "결심": "determination", "공감": "empathy",
    "그리움": "longing", "기대감": "anticipation", "기쁨": "joy", "긴장": "nervous",
    "놀라움": "surprise", "답답함": "frustration", "두려움": "fear", "만족": "satisfaction",
    "멍함": "daze", "무기력": "lethargy", "부끄러움": "shyness", "분노": "anger",
    "불안": "anxiety", "슬픔": "sadness", "아쉬움, 씁쓸함": "bittersweet", "안도": "relief",
    "애정과 호감": "affection", "외로움": "loneliness", "자부심": "pride", "죄책감": "guilt",
    "질투": "jealousy", "짜증": "irritation", "탈진": "exhaustion", "평온함": "calm",
    "호기심": "curiosity", "혼란": "confusion", "후회": "regret", "흥분": "excitement",
    "희망": "hope",
}

ROOMS = {
    "감성적인 카페": "cafe", "따뜻한 거실": "living_room", "아늑한 주방": "kitchen",
    "아늑한 침실": "bedroom", "욕실과 휴식공간": "bath", "책상과 작업공간": "desk",
    "판타지 도서관": "library",
}


def cutout(src: str, lo: int = 212, sat: int = 34) -> Image.Image:
    """
    종이 바탕을 지운다.
    - 가장자리와 이어진 밝은 바탕은 모두 지운다.
    - 날개와 몸 사이처럼 외곽선에 갇힌 틈은, 넓고(1500px 이상) 색이 거의 없으며(채도 10 이하)
      그림 아래쪽(높이 42% 아래)에 있을 때만 지운다. 크림색 배·날개막과 눈 흰자는 남는다.
    """
    im = Image.open(src).convert("RGB")
    a = np.asarray(im).astype(np.int16)
    mn, mx = a.min(axis=2), a.max(axis=2)
    chroma = mx - mn
    paper = (mn > lo) & (chroma < sat)
    lab, n = ndimage.label(paper)
    idx = np.arange(1, n + 1)
    edge_ids = np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))
    area = ndimage.sum(np.ones_like(lab), lab, idx)
    mean_chroma = ndimage.mean(chroma, lab, idx)
    center = ndimage.center_of_mass(np.ones_like(lab), lab, idx)
    h = lab.shape[0]
    remove = set(int(i) for i in edge_ids if i > 0)
    for i, ar, mc, (cy, _) in zip(idx, area, mean_chroma, center):
        if ar >= 1500 and mc <= 10 and cy >= 0.42 * h:
            remove.add(int(i))
    bg = np.isin(lab, list(remove))
    alpha = Image.fromarray(np.where(bg, 0, 255).astype(np.uint8), "L").copy()
    alpha = alpha.filter(ImageFilter.MinFilter(3)).filter(ImageFilter.GaussianBlur(0.8))
    out = im.convert("RGBA")
    out.putalpha(alpha)
    out = out.crop(alpha.point(lambda v: 255 if v > 8 else 0).getbbox())
    # 정사각 캔버스, 가운데 아래 정렬 (발이 바닥에 닿도록)
    side = max(out.size) + 16
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(out, ((side - out.width) // 2, side - out.height - 8), out)
    return canvas


def main() -> int:
    os.makedirs(OUT, exist_ok=True)
    missing = []
    for name, key in DRAGONS.items():
        src = os.path.join(ROOT, "asset", "dragon", f"{name}.png")
        if not os.path.exists(src):
            missing.append(src)
            continue
        img = cutout(src).resize((512, 512), Image.LANCZOS)
        img.save(os.path.join(OUT, f"dragon_{key}.webp"), "WEBP", quality=85, method=6)
    for name, key in ROOMS.items():
        src = os.path.join(ROOT, "asset", "background", f"{name}.png")
        if not os.path.exists(src):
            missing.append(src)
            continue
        img = Image.open(src).convert("RGB").resize((1080, 806), Image.LANCZOS)
        img.save(os.path.join(OUT, f"room_{key}.webp"), "WEBP", quality=80, method=6)
    for m in missing:
        print("없는 파일:", m)
    print(f"완료: {OUT}")
    return 1 if missing else 0


if __name__ == "__main__":
    sys.exit(main())
