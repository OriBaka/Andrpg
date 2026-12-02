#!/usr/bin/env python3
"""Vẽ biểu tượng ứng dụng (một khối cỏ kiểu pixel) rồi lưu thành file PNG.

Cách chạy (trên máy tính):  python3 tools/make_icons.py
Kết quả: android/src/main/res/drawable-*/ic_launcher_foreground.png

Script này chỉ cần đến thư viện chuẩn của Python, không cần cài thêm gì.
"""
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "android", "src", "main", "res")

GRASS = [(0x5D, 0xA8, 0x3A), (0x6F, 0xBA, 0x45), (0x4E, 0x93, 0x31)]
DIRT = [(0x86, 0x60, 0x43), (0x96, 0x6C, 0x4A), (0x74, 0x53, 0x39)]
SIDE_HEIGHT = 6


def noise(x, y, salt=0):
    """Số ngẫu nhiên 0..1 nhưng luôn cho cùng kết quả với cùng (x, y)."""
    h = (x * 374761393 + y * 668265263 + salt * 362437) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFF) / 255.0


def pick(palette, x, y, salt):
    return palette[int(noise(x, y, salt) * len(palette)) % len(palette)]


def shade(rgb, k):
    return tuple(max(0, min(255, int(c * k))) for c in rgb)


def draw_block():
    """Trả về ảnh 16x16 (list các hàng, mỗi ô là (r, g, b, a))."""
    size = 16
    img = [[(0, 0, 0, 0)] * size for _ in range(size)]

    # Mặt trên: hình thoi rộng dần rồi hẹp dần
    half_widths = [1, 3, 5, 7, 5, 3, 1]
    for i, hw in enumerate(half_widths):
        row = 1 + i
        for x in range(8 - hw, 8 + hw):
            img[row][x] = pick(GRASS, x, row, 1) + (255,)

    # Hai mặt bên (trái sáng hơn, phải tối hơn)
    for x in range(1, 15):
        if x <= 7:
            top_row = 4 + (x - 1) // 2
            brightness = 0.85
        else:
            top_row = 4 + (14 - x) // 2
            brightness = 0.62
        grass_depth = 2 + (1 if noise(x, 0, 7) > 0.5 else 0)
        for dy in range(1, SIDE_HEIGHT + 1):
            row = top_row + dy
            if dy <= grass_depth:
                color = shade(pick(GRASS, x, row, 2), brightness)
            else:
                color = shade(pick(DIRT, x, row, 3), brightness)
            img[row][x] = color + (255,)
    return img


def write_png(path, width, height, pixels):
    """pixels: danh sách (r, g, b, a) theo thứ tự từng hàng, từ trái sang phải."""
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for x in range(width):
            raw.extend(pixels[y * width + x])

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


def main():
    block = draw_block()
    # Biểu tượng thích ứng (adaptive icon) có khung 108dp; khối cỏ nằm ở giữa.
    for density, canvas in [("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)]:
        scale = max(1, round(canvas * (44 / 108) / 16))
        offset = (canvas - 16 * scale) // 2
        pixels = [(0, 0, 0, 0)] * (canvas * canvas)
        for y in range(16):
            for x in range(16):
                color = block[y][x]
                if color[3] == 0:
                    continue
                for sy in range(scale):
                    for sx in range(scale):
                        px = offset + x * scale + sx
                        py = offset + y * scale + sy
                        pixels[py * canvas + px] = color
        out = os.path.join(RES, "drawable-" + density, "ic_launcher_foreground.png")
        write_png(out, canvas, canvas, pixels)
        print("Đã tạo", os.path.relpath(out, ROOT))


if __name__ == "__main__":
    main()
