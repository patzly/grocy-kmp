#!/usr/bin/env python3
"""Makes the store screenshots and the feature graphic from the raw screenshots.

Puts assets/screenshots/raw/phone_*.png into the device frame of the template, with the texts from
the table in docs/architecture/ci.md. Writes two PNGs for each of them:

- generated/: the whole page, for the stores
- generated-rounded/: with round corners and a transparent margin, for the README

Tablet screenshots (raw/tablet_*.png) stay as they are, without frame and text. They are only
checked and written to generated/ without an alpha channel.

Also puts raw/phone_1.png into the device of assets/google-play/featured-template.svg and writes
Google Play's feature graphic to featured.png beside it.

generated/inputs.json remembers what each was made of, so only changed ones are rendered again.

Needs only Python and Chrome or Chromium (or its path in $CHROME), which renders every axis of
Google Sans Flex. The font is downloaded once, in a fixed version.
"""

import datetime
import hashlib
import json
import math
import os
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCREENSHOTS = ROOT / "assets/screenshots"
TEMPLATE = SCREENSHOTS / "screenshot-template.svg"
FEATURED_TEMPLATE = ROOT / "assets/google-play/featured-template.svg"
FEATURED = ROOT / "assets/google-play/featured.png"
FEATURED_RAW = SCREENSHOTS / "raw/phone_1.png"
INPUTS = SCREENSHOTS / "generated/inputs.json"
TEXTS = ROOT / "docs/architecture/ci.md"

HEIGHT = 2000
# Looked right at a height of 2500 px: corner radius 60, margin 32
CORNER_RADIUS = round(60 * HEIGHT / 2500)
MARGIN = round(32 * HEIGHT / 2500)
# Free space on both sides of the text, as a part of the page's width
MIN_TEXT_MARGIN = 0.07
# Google's minimum for large screens
MIN_TABLET_HEIGHT = 1080
# Google's fixed size of the feature graphic
FEATURED_SIZE = (1024, 500)
# The screenshot gets that small there that its text looks blurred without it. More draws halos
FEATURED_SHARPENING = 0.2

FONT_URL = (
    "https://raw.githubusercontent.com/google/fonts/"
    "fa826bb2a3e26df8c1bee99351fc0d039aeed7d2/ofl/googlesansflex/"
    + urllib.parse.quote("GoogleSansFlex[ROND,opsz,slnt,wdth,wght].ttf")
)
FONT_SHA256 = "a9ac770798857d5e8ac593ced42b22e40a7c08cec98319f92b0eccc2783a77ba"
ANDROID_VERSIONS_URL = "https://endoflife.date/api/android.json"

SVG = "{http://www.w3.org/2000/svg}"
XLINK = "{http://www.w3.org/1999/xlink}"


def main():
    chrome = find_chrome()
    font = load_font()
    texts = read_texts(TEXTS.read_text())
    time = status_bar_time()
    raws = sorted((SCREENSHOTS / "raw").glob("phone_*.png"))
    if not raws:
        sys.exit("No raw screenshots found")
    known = json.loads(INPUTS.read_text()) if INPUTS.exists() else {}
    with tempfile.TemporaryDirectory() as temp:
        for raw in raws:
            if raw.stem not in texts:
                sys.exit(f"{raw.name} has no text in {TEXTS.relative_to(ROOT)}")
            text = texts[raw.stem]
            template = TEMPLATE.read_bytes()
            inputs = hash_inputs(raw.read_bytes(), text.encode(), time.encode(), template)
            if known.get(raw.stem) == inputs and all(path.exists() for path in targets(raw)):
                print(f"{raw.stem}: unchanged")
                continue
            render(chrome, font, raw, text, time, Path(temp))
            known[raw.stem] = inputs
            print(f"{raw.stem}: {text}, {time}")
        for raw in sorted((SCREENSHOTS / "raw").glob("tablet_*.png")):
            inputs = hash_inputs(raw.read_bytes())
            target = SCREENSHOTS / "generated" / raw.name
            if known.get(raw.stem) == inputs and target.exists():
                print(f"{raw.stem}: unchanged")
                continue
            render_tablet(chrome, raw, target, Path(temp))
            known[raw.stem] = inputs
            print(f"{raw.stem}: without frame")
        template = FEATURED_TEMPLATE.read_bytes()
        inputs = hash_inputs(FEATURED_RAW.read_bytes(), time.encode(), template)
        if known.get("featured") == inputs and FEATURED.exists():
            print("featured: unchanged")
        else:
            render_featured(chrome, font, time, Path(temp))
            known["featured"] = inputs
            print(f"featured: {time}")
    INPUTS.write_text(json.dumps(known, indent=2, sort_keys=True) + "\n")


def targets(raw):
    return [SCREENSHOTS / folder / raw.name for folder in ("generated", "generated-rounded")]


def hash_inputs(*inputs):
    parts = (*inputs, Path(__file__).read_bytes())
    digests = b"".join(hashlib.sha256(part).digest() for part in parts)
    return hashlib.sha256(digests).hexdigest()


def read_texts(markdown):
    """The texts by file name, from the rows "| `phone_1` | Screen | Text |"."""
    rows = re.findall(r"^\| `(\w+)` \|[^|]*\|([^|]*)\|$", markdown, re.MULTILINE)
    return {name: text.strip() for name, text in rows if text.strip()}


def newest_android(versions, today):
    """The newest stable version: a later one is listed before its release."""
    return max(
        int(version["cycle"])
        for version in versions
        if version["cycle"].isdigit() and version["releaseDate"] <= today
    )


def status_bar_time():
    """Like in Google's own pictures: the newest stable Android version as hour."""
    request = urllib.request.Request(ANDROID_VERSIONS_URL, headers={"User-Agent": "curl"})
    with urllib.request.urlopen(request, timeout=30) as response:
        version = newest_android(json.load(response), datetime.date.today().isoformat())
    return f"{min(version, 23)}:00"


def fill_template(template, screenshot, text, time, font):
    """The template as SVG root with everything of one screenshot filled in.

    The feature graphic's template has no text (None).
    """
    root = ET.fromstring(template)
    by_id = {element.get("id"): element for element in root.iter()}
    parents = {child: parent for parent in root.iter() for child in parent}

    # In the same place of the same layer, so below the camera cutout and the status bar
    bounds = by_id["screenshot-bounds"]
    place = {key: bounds.get(key) for key in ("x", "y", "width", "height")}
    image = ET.Element(SVG + "image", place)
    image.set("preserveAspectRatio", "none")
    image.set(XLINK + "href", screenshot.as_uri())
    layer = parents[bounds]
    layer[list(layer).index(bounds)] = image

    if text is not None:
        fill_description(by_id, text)

    list(by_id["time"].iter(SVG + "tspan"))[-1].text = time

    css = ET.Element(SVG + "style")
    css.text = (
        "@font-face { font-family: 'Google Sans Flex'; font-weight: 1 1000; "
        f"src: url('{font.as_uri()}'); }}"
    )
    root.insert(0, css)
    return root


def fill_description(by_id, text):
    """Browsers ignore Inkscape's text boxes, so the line is centered on the page here."""
    description = by_id["description"]
    line = next(iter(description))
    style = next(iter(line)).get("style")
    baseline = line.get("y")
    box = by_id[re.search(r"shape-inside:url\(#([\w-]+)\)", description.get("style")).group(1)]
    for child in list(description):
        description.remove(child)
    span = ET.SubElement(description, SVG + "tspan", {"style": style, "y": baseline})
    span.set("x", str(float(box.get("x")) + float(box.get("width")) / 2))
    span.text = text


def render(chrome, font, raw, text, time, temp):
    root = fill_template(TEMPLATE.read_text(), raw, text, time, font)
    view_box = [float(value) for value in root.get("viewBox").split()]
    width = round(HEIGHT * view_box[2] / view_box[3])
    root.set("width", str(width))
    root.set("height", str(HEIGHT))
    svg = temp / f"{raw.stem}.svg"
    svg.write_bytes(ET.tostring(root))
    check_text(chrome, root, width, temp)

    generated, rounded = targets(raw)
    screenshot(chrome, svg, generated, width, HEIGHT)

    page = temp / f"{raw.stem}.html"
    page.write_text(
        f"<!doctype html><body style='margin:0'><img src='{generated.as_uri()}' "
        f"style='display:block;margin:{MARGIN}px;border-radius:{CORNER_RADIUS}px'>"
    )
    screenshot(chrome, page, rounded, width + 2 * MARGIN, HEIGHT + 2 * MARGIN)


def render_featured(chrome, font, time, temp):
    template = FEATURED_TEMPLATE.read_text()
    x, y, width, height = whole_bounds(template)
    small = temp / "featured-screenshot.png"
    reduce(chrome, FEATURED_RAW, small, width, height, FEATURED_SHARPENING, temp)

    root = fill_template(template, small, None, time, font)
    image = next(
        image for image in root.iter(SVG + "image") if image.get(XLINK + "href") == small.as_uri()
    )
    # Pixel by pixel, Chrome must not scale it again
    for key, value in zip(("x", "y", "width", "height"), (x, y, width, height)):
        image.set(key, str(value))
    image.set("style", "image-rendering:pixelated")
    svg = temp / "featured.svg"
    svg.write_bytes(ET.tostring(root))
    measure_text(chrome, root, "time", temp)
    # The blurred picture fades out a little at the edge, Google allows no transparency
    screenshot(chrome, svg, FEATURED, *FEATURED_SIZE, background="ffffffff")


def whole_bounds(template):
    """The place of the screenshot in whole pixels, the frame below covers the rest."""
    root = ET.fromstring(template)
    size = tuple(float(value) for value in root.get("viewBox").split())
    if size != (0, 0, *FEATURED_SIZE) or (root.get("width"), root.get("height")) != tuple(
        str(value) for value in FEATURED_SIZE
    ):
        sys.exit(f"{FEATURED_TEMPLATE.name} is not {FEATURED_SIZE} px large")
    bounds = root.find(f".//{SVG}rect[@id='screenshot-bounds']")
    return [round(float(bounds.get(key))) for key in ("x", "y", "width", "height")]


def resampling(source, target, sharpening, lobes=3):
    """For each pixel of the target, the source's pixels and their weights (Lanczos)."""
    def lanczos(x):
        if x == 0:
            return 1
        if abs(x) >= lobes:
            return 0
        return lobes * math.sin(math.pi * x) * math.sin(math.pi * x / lobes) / (math.pi * x) ** 2

    def sharpened(x):
        neighbors = lanczos(x - 1) + lanczos(x + 1)
        return (1 + 2 * sharpening) * lanczos(x) - sharpening * neighbors

    scale = source / target
    rows = []
    for index in range(target):
        middle = (index + 0.5) * scale
        reach = (lobes + 1) * scale
        pixels = range(math.floor(middle - reach), math.ceil(middle + reach))
        weights = [sharpened((pixel + 0.5 - middle) / scale) for pixel in pixels]
        total = sum(weights)
        rows.append([
            [min(max(pixel, 0), source - 1), weight / total]
            for pixel, weight in zip(pixels, weights)
        ])
    return rows


def reduce(chrome, source, target, width, height, sharpening, temp):
    """Reduces a picture sharply and keeps its transparency. Chrome's own filter blurs it."""
    source_width, source_height = png_size(source)
    columns = json.dumps(resampling(source_width, width, sharpening))
    rows = json.dumps(resampling(source_height, height, sharpening))
    page = temp / "reduce.html"
    page.write_text(
        "<!doctype html><body style='margin:0'>"
        f"<canvas width='{width}' height='{height}' style='display:block'></canvas>"
        f"<img src='{source.as_uri()}' style='display:none'>"
        f"<script>{REDUCE_SCRIPT % (columns, rows)}</script>"
    )
    if "data-done" not in run(chrome, "--dump-dom", page):
        sys.exit(f"{source.name} could not be reduced")
    screenshot(chrome, page, target, width, height)


# First the columns, then the rows. It runs when the picture is loaded, before the screenshot
REDUCE_SCRIPT = """onload = () => {
  const columns = %s, rows = %s;
  const image = document.querySelector('img');
  const fullWidth = image.naturalWidth, fullHeight = image.naturalHeight, width = columns.length;
  const large = new OffscreenCanvas(fullWidth, fullHeight).getContext('2d');
  large.drawImage(image, 0, 0);
  const source = large.getImageData(0, 0, fullWidth, fullHeight).data;
  // Colors are multiplied by their opacity, or the transparent corners would darken the edge
  const narrow = new Float32Array(width * fullHeight * 4);
  for (let y = 0; y < fullHeight; y++) columns.forEach((pixels, x) => {
    const to = (y * width + x) * 4;
    for (const [pixel, weight] of pixels) {
      const from = (y * fullWidth + pixel) * 4;
      const alpha = source[from + 3] / 255 * weight;
      for (let color = 0; color < 3; color++) narrow[to + color] += source[from + color] * alpha;
      narrow[to + 3] += alpha;
    }
  });
  const result = new ImageData(width, rows.length);
  rows.forEach((pixels, y) => {
    for (let x = 0; x < width; x++) {
      const sum = [0, 0, 0, 0];
      for (const [pixel, weight] of pixels) {
        const from = (pixel * width + x) * 4;
        for (let part = 0; part < 4; part++) sum[part] += narrow[from + part] * weight;
      }
      const alpha = sum[3];
      if (alpha < 0.002) continue;
      const color = sum.slice(0, 3).map(value => value / alpha);
      result.data.set([...color, alpha * 255], (y * width + x) * 4);
    }
  });
  document.querySelector('canvas').getContext('2d').putImageData(result, 0, 0);
  document.body.dataset.done = '';
}"""


def render_tablet(chrome, raw, target, temp):
    width, height = png_size(raw)
    if not is_tablet_size(width, height):
        sys.exit(f"{raw.name} is {width} x {height} px, not 16:9 with at least 1080 px height")
    page = temp / f"{raw.stem}.html"
    page.write_text(
        f"<!doctype html><body style='margin:0'><img src='{raw.as_uri()}' style='display:block'>"
    )
    rendered = temp / raw.name
    screenshot(chrome, page, rendered, width, height)
    if has_alpha(rendered):
        sys.exit(f"{raw.name} has transparent parts, e.g. round corners")
    shutil.copyfile(rendered, target)


def is_tablet_size(width, height):
    return width * 9 == height * 16 and height >= MIN_TABLET_HEIGHT


def png_size(path):
    return struct.unpack(">II", path.read_bytes()[16:24])


def has_alpha(path):
    """Chrome writes an alpha channel only if something is transparent."""
    return path.read_bytes()[25] in (4, 6)


def check_text(chrome, root, width, temp):
    """Stops if the text does not fit into one line with a margin."""
    left, right = measure_text(chrome, root, "description", temp)
    margin = min(left, width - right) / width
    if margin < MIN_TEXT_MARGIN:
        text = "".join(root.find(f".//{SVG}text[@id='description']").itertext())
        sys.exit(f"Too long for one line: {text} (margin {margin:.1%})")


def measure_text(chrome, root, element_id, temp):
    """The left and right edge of a text. Stops if the font is missing."""
    page = temp / "check.html"
    page.write_text(
        "<!doctype html><body style='margin:0'>" + ET.tostring(root, encoding="unicode")
        .replace("ns0:", "").replace("xmlns:ns0", "xmlns").replace("ns1:href", "href")
        + """<script>document.fonts.ready.then(() => {
          const box = document.getElementById('ELEMENT_ID').getBoundingClientRect();
          const font = [...document.fonts].every(font => font.status === 'loaded');
          document.body.innerHTML = `<p>font=${font} left=${box.left} right=${box.right}</p>`;
        })</script>""".replace("ELEMENT_ID", element_id)
    )
    dom = run(chrome, "--dump-dom", page)
    result = re.search(r"font=(\w+) left=([-\d.]+) right=([-\d.]+)", dom)
    if not result or result.group(1) != "true":
        sys.exit("Google Sans Flex was not loaded")
    return float(result.group(2)), float(result.group(3))


def screenshot(chrome, page, target, width, height, background="00000000"):
    target.parent.mkdir(exist_ok=True)
    run(
        chrome,
        f"--screenshot={target}",
        page,
        f"--window-size={width},{height}",
        f"--default-background-color={background}",
    )
    size = png_size(target)
    if size != (width, height):
        sys.exit(f"{target.name} is {size}, not {(width, height)}")


def run(chrome, action, page, *flags):
    command = [chrome, "--headless", "--hide-scrollbars", "--force-device-scale-factor=1"]
    # Lets the local page load the local font
    command += ["--allow-file-access-from-files", "--virtual-time-budget=10000", *flags]
    result = subprocess.run(
        [*command, action, page.as_uri()], capture_output=True, text=True, timeout=120
    )
    if result.returncode != 0:
        sys.exit(f"Chrome failed:\n{result.stderr}")
    return result.stdout


def find_chrome():
    names = ("google-chrome", "chromium", "chromium-browser")
    chrome = os.environ.get("CHROME") or next(filter(None, map(shutil.which, names)), None)
    return chrome or sys.exit("Chrome or Chromium is needed, or its path in $CHROME")


def load_font():
    cache = Path(os.environ.get("XDG_CACHE_HOME") or Path.home() / ".cache")
    font = cache / "grocy-store-screenshots" / f"GoogleSansFlex-{FONT_SHA256[:8]}.ttf"
    if not font.exists():
        with urllib.request.urlopen(FONT_URL, timeout=60) as response:
            data = response.read()
        if hashlib.sha256(data).hexdigest() != FONT_SHA256:
            sys.exit("The downloaded font is not the expected version")
        font.parent.mkdir(parents=True, exist_ok=True)
        font.write_bytes(data)
    return font


if __name__ == "__main__":
    main()
