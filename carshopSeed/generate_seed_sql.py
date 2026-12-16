#!/usr/bin/env python3
"""Generates SQL that loads the sample cars from cars.json together with drawn PNG photos.

Only the Python standard library is used. The photos are simple side views of a car (shape depends
on the body type) in a few different scenes, so every listing gets distinct dummy pictures.

Sample photos are recognised by their file name prefix (``seed-``); loading the data first removes
cars that own such photos, so the script can be run repeatedly without touching other cars.

Usage:
  generate_seed_sql.py --schema car_shop               # SQL that (re)loads the sample cars
  generate_seed_sql.py --schema car_shop --clean-only  # SQL that only removes them
  generate_seed_sql.py --dump-images DIR               # write the photos as files (preview)
"""

import argparse
import base64
import json
import math
import os
import struct
import zlib

WIDTH, HEIGHT = 960, 600
SEED_PREFIX = "seed-"
HERE = os.path.dirname(os.path.abspath(__file__))

# Scenes: sky gradient (top, bottom), ground colour, horizon (share of height), car scale and offset.
SCENES = [
    {"sky": ((92, 160, 220), (205, 232, 250)), "ground": (120, 124, 128), "horizon": 0.62, "scale": 1.00, "dx": 0.00},
    {"sky": ((255, 140, 66), (120, 60, 140)), "ground": (70, 62, 72), "horizon": 0.64, "scale": 0.86, "dx": -0.08},
    {"sky": ((12, 20, 48), (44, 62, 110)), "ground": (36, 38, 46), "horizon": 0.63, "scale": 0.92, "dx": 0.07},
    {"sky": ((236, 236, 232), (206, 206, 200)), "ground": (186, 186, 180), "horizon": 0.66, "scale": 1.08, "dx": 0.00},
]

# Side profiles relative to car length: body height, cabin height, cabin bottom/top x ranges.
PROFILES = {
    "sedan": {"body": 0.17, "cabin": 0.15, "bottom": (0.22, 0.80), "top": (0.34, 0.65)},
    "combi": {"body": 0.17, "cabin": 0.15, "bottom": (0.22, 0.90), "top": (0.33, 0.88)},
    "hatchback": {"body": 0.18, "cabin": 0.16, "bottom": (0.24, 0.86), "top": (0.36, 0.80)},
    "suv": {"body": 0.22, "cabin": 0.17, "bottom": (0.20, 0.90), "top": (0.30, 0.87)},
    "minivan": {"body": 0.21, "cabin": 0.21, "bottom": (0.10, 0.92), "top": (0.24, 0.90)},
    "bus": {"body": 0.24, "cabin": 0.24, "bottom": (0.04, 0.96), "top": (0.08, 0.94)},
    "coupe": {"body": 0.15, "cabin": 0.12, "bottom": (0.26, 0.80), "top": (0.40, 0.62)},
    "cabriolet": {"body": 0.15, "cabin": 0.0, "bottom": (0.30, 0.70), "top": (0.36, 0.64)},
    "limousine": {"body": 0.17, "cabin": 0.15, "bottom": (0.18, 0.84), "top": (0.28, 0.72)},
}


def hex_to_rgb(value):
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


class Canvas:
    """Row-based RGB canvas: shapes are drawn as horizontal spans, which keeps pure Python fast."""

    def __init__(self, width, height):
        self.width, self.height = width, height
        self.rows = [bytearray(width * 3) for _ in range(height)]

    def span(self, y, x0, x1, color):
        if y < 0 or y >= self.height:
            return
        x0, x1 = max(0, int(round(x0))), min(self.width, int(round(x1)))
        if x1 > x0:
            self.rows[y][x0 * 3:x1 * 3] = bytes(color) * (x1 - x0)

    def rect(self, x0, y0, x1, y1, color):
        for y in range(int(y0), int(y1)):
            self.span(y, x0, x1, color)

    def ellipse(self, cx, cy, rx, ry, color):
        for y in range(int(cy - ry), int(cy + ry) + 1):
            dy = (y - cy) / ry
            if abs(dy) <= 1:
                half = rx * math.sqrt(1 - dy * dy)
                self.span(y, cx - half, cx + half, color)

    def rounded_rect(self, x0, y0, x1, y1, radius, color):
        for y in range(int(y0), int(y1)):
            inset = 0.0
            if y < y0 + radius:
                d = y0 + radius - y
                inset = radius - math.sqrt(max(0.0, radius * radius - d * d))
            elif y > y1 - radius:
                d = y - (y1 - radius)
                inset = radius - math.sqrt(max(0.0, radius * radius - d * d))
            self.span(y, x0 + inset, x1 - inset, color)

    def trapezoid(self, top, bottom, top_x, bottom_x, color):
        """Vertical trapezoid between rows top..bottom; x ranges interpolate from top_x to bottom_x."""
        height = max(1, bottom - top)
        for y in range(int(top), int(bottom)):
            t = (y - top) / height
            self.span(y, top_x[0] + (bottom_x[0] - top_x[0]) * t, top_x[1] + (bottom_x[1] - top_x[1]) * t, color)

    def png(self):
        raw = b"".join(b"\x00" + bytes(row) for row in self.rows)

        def chunk(kind, data):
            body = kind + data
            return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

        header = struct.pack(">IIBBBBB", self.width, self.height, 8, 2, 0, 0, 0)
        return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header)
                + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def draw_photo(car, scene_index):
    scene = SCENES[scene_index % len(SCENES)]
    canvas = Canvas(WIDTH, HEIGHT)
    horizon = int(HEIGHT * scene["horizon"])

    sky_top, sky_bottom = scene["sky"]
    for y in range(horizon):
        canvas.span(y, 0, WIDTH, mix(sky_top, sky_bottom, y / horizon))
    for y in range(horizon, HEIGHT):
        canvas.span(y, 0, WIDTH, mix(scene["ground"], (0, 0, 0), 0.25 * (y - horizon) / (HEIGHT - horizon)))
    if scene_index % len(SCENES) == 0:
        canvas.ellipse(WIDTH * 0.84, HEIGHT * 0.16, 46, 46, (255, 236, 160))
    if scene_index % len(SCENES) != 3:
        lane_y = horizon + (HEIGHT - horizon) * 0.78
        for x in range(0, WIDTH, 120):
            canvas.rect(x + 20, lane_y, x + 80, lane_y + 6, (230, 230, 220))

    profile = PROFILES.get(car["bodyType"], PROFILES["sedan"])
    color = hex_to_rgb(car["color"])
    shade = mix(color, (0, 0, 0), 0.35)
    length = WIDTH * 0.64 * scene["scale"]
    x0 = (WIDTH - length) / 2 + WIDTH * scene["dx"]
    x1 = x0 + length
    wheel_r = length * 0.085
    ground_y = horizon + (HEIGHT - horizon) * 0.55
    body_bottom = ground_y - wheel_r * 0.55
    body_top = body_bottom - length * profile["body"]
    cabin_top = body_top - length * profile["cabin"]

    canvas.ellipse((x0 + x1) / 2, ground_y + 4, length * 0.55, wheel_r * 0.45, mix(scene["ground"], (0, 0, 0), 0.5))

    if profile["cabin"] > 0:
        bottom_x = (x0 + length * profile["bottom"][0], x0 + length * profile["bottom"][1])
        top_x = (x0 + length * profile["top"][0], x0 + length * profile["top"][1])
        canvas.trapezoid(cabin_top, body_top + 2, top_x, bottom_x, color)
        glass = mix((150, 190, 215), (20, 30, 40), 0.25 if scene_index % len(SCENES) != 2 else 0.7)
        margin = length * 0.018
        window_top = cabin_top + margin
        window_bottom = body_top - margin * 0.4
        t = (window_top - cabin_top) / max(1, body_top - cabin_top)
        win_top_x = (top_x[0] + (bottom_x[0] - top_x[0]) * t + margin, top_x[1] + (bottom_x[1] - top_x[1]) * t - margin)
        canvas.trapezoid(window_top, window_bottom, win_top_x, (bottom_x[0] + margin * 1.6, bottom_x[1] - margin * 1.6), glass)
        pillar = (bottom_x[0] + bottom_x[1]) / 2 + length * 0.03
        canvas.rect(pillar - margin * 0.6, window_top, pillar + margin * 0.6, window_bottom, color)
    else:
        canvas.trapezoid(body_top - length * 0.07, body_top, (x0 + length * 0.36, x0 + length * 0.38),
                         (x0 + length * 0.33, x0 + length * 0.39), mix((150, 190, 215), (20, 30, 40), 0.3))

    canvas.rounded_rect(x0, body_top, x1, body_bottom, (body_bottom - body_top) * 0.35, color)
    canvas.rect(x0 + length * 0.04, body_bottom - (body_bottom - body_top) * 0.18, x1 - length * 0.04, body_bottom, shade)
    door_x = x0 + length * 0.5
    canvas.rect(door_x - 1, body_top + 4, door_x + 1, body_bottom - 6, shade)
    canvas.rect(door_x + length * 0.03, body_top + (body_bottom - body_top) * 0.35,
                door_x + length * 0.07, body_top + (body_bottom - body_top) * 0.35 + 4, shade)

    light_h = (body_bottom - body_top) * 0.22
    head = (255, 250, 210) if scene_index % len(SCENES) != 2 else (255, 255, 240)
    canvas.rounded_rect(x1 - length * 0.035, body_top + light_h, x1 - 2, body_top + light_h * 2.2, light_h * 0.5, head)
    canvas.rounded_rect(x0 + 2, body_top + light_h, x0 + length * 0.03, body_top + light_h * 2.2, light_h * 0.5, (200, 30, 30))

    for wx in (x0 + length * 0.19, x0 + length * 0.81):
        canvas.ellipse(wx, ground_y - wheel_r, wheel_r * 1.12, wheel_r * 1.12, shade)
        canvas.ellipse(wx, ground_y - wheel_r, wheel_r, wheel_r, (28, 28, 30))
        canvas.ellipse(wx, ground_y - wheel_r, wheel_r * 0.58, wheel_r * 0.58, (190, 192, 196))
        canvas.ellipse(wx, ground_y - wheel_r, wheel_r * 0.18, wheel_r * 0.18, (60, 62, 66))

    return canvas.png()


def sql_text(value):
    return "'" + str(value).replace("'", "''") + "'"


def clean_sql(schema):
    return (
        f"DELETE FROM {schema}.car c WHERE EXISTS (SELECT 1 FROM {schema}.car_image i "
        f"WHERE i.car_id = c.id AND i.filename LIKE '{SEED_PREFIX}%');\n"
    )


def load_cars():
    with open(os.path.join(HERE, "cars.json"), encoding="utf-8") as f:
        return json.load(f)


def photos(cars):
    for number, car in enumerate(cars, start=1):
        for index in range(car["photos"]):
            name = f"{SEED_PREFIX}{number:02d}-{index + 1}.png"
            yield number, car, index, name, draw_photo(car, index)


def seed_sql(schema, cars):
    out = ["BEGIN;\n", clean_sql(schema)]
    images = {}
    for number, _car, index, name, data in photos(cars):
        images.setdefault(number, []).append((name, data, index == 0))

    for number, car in enumerate(cars, start=1):
        values = ", ".join([
            sql_text(car["make"]), sql_text(car["model"]), str(car["yearOfProduction"]), str(car["mileage"]),
            sql_text(car["fuelType"].upper()), str(car["power"]), str(car["capacity"]), str(car["doorCount"]),
            sql_text(car["gearboxType"].upper()), sql_text(car["bodyType"].upper()), sql_text(car["description"]),
            str(car["price"]), "true" if car["isDraft"] else "false",
        ])
        rows = ",\n  ".join(
            f"({sql_text(name)}, {len(data)}, {'true' if main else 'false'}, "
            f"{sql_text(base64.b64encode(data).decode('ascii'))})"
            for name, data, main in images[number]
        )
        out.append(
            f"WITH new_car AS (\n"
            f"  INSERT INTO {schema}.car (make, model, year_of_production, mileage, fuel_type, power, capacity,\n"
            f"    door_count, gearbox_type, body_type, description, price, is_draft)\n"
            f"  VALUES ({values}) RETURNING id\n)\n"
            f"INSERT INTO {schema}.car_image (car_id, filename, content_type, size, is_main, data)\n"
            f"SELECT new_car.id, p.filename, 'image/png', p.size, p.is_main, decode(p.data, 'base64')\n"
            f"FROM new_car, (VALUES\n  {rows}\n) AS p(filename, size, is_main, data)\nORDER BY p.filename;\n"
        )
    out.append("COMMIT;\n")
    return "".join(out)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--schema", default="car_shop")
    parser.add_argument("--clean-only", action="store_true", help="only remove previously loaded sample cars")
    parser.add_argument("--dump-images", metavar="DIR", help="write the generated photos to DIR and exit")
    args = parser.parse_args()

    if not args.schema.replace("_", "").isalnum():
        parser.error("invalid schema name")

    cars = load_cars()
    if args.dump_images:
        os.makedirs(args.dump_images, exist_ok=True)
        for _number, _car, _index, name, data in photos(cars):
            with open(os.path.join(args.dump_images, name), "wb") as f:
                f.write(data)
        return

    print(clean_sql(args.schema) if args.clean_only else seed_sql(args.schema, cars), end="")


if __name__ == "__main__":
    main()
