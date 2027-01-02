import unittest
from pathlib import Path

import render

SVG = render.SVG


class RenderTest(unittest.TestCase):

    def test_texts_come_from_the_table(self):
        table = "| File | Screen | Text |\n| `phone_1` | Start | Hi there |\n| `wear_1` | Start | |"
        self.assertEqual({"phone_1": "Hi there"}, render.read_texts(table))

    def test_announced_android_versions_do_not_count(self):
        versions = [
            {"cycle": "18", "releaseDate": "2027-06-15"},
            {"cycle": "17", "releaseDate": "2026-06-16"},
            {"cycle": "12.1", "releaseDate": "2022-03-07"},
        ]
        self.assertEqual(17, render.newest_android(versions, "2027-06-14"))
        self.assertEqual(18, render.newest_android(versions, "2027-06-15"))

    def test_screenshot_takes_the_place_of_the_bounds(self):
        root = render.fill_template(
            render.TEMPLATE.read_text(), Path("/raw.png"), "Some text", "18:00", Path("/font.ttf")
        )
        ids = [element.get("id") for element in root.iter()]
        self.assertNotIn("screenshot-bounds", ids)
        layer = list(root.find(f"{SVG}g"))
        index = [element.get("id") for element in layer].index("case-outline") + 1
        self.assertEqual("file:///raw.png", layer[index].get(render.XLINK + "href"))
        self.assertEqual("cutout", layer[index + 1].get("id"))

        def text(name):
            return "".join(root.find(f".//{SVG}text[@id='{name}']").itertext()).strip()

        self.assertEqual("Some text", text("description"))
        self.assertEqual("18:00", text("time"))

    def test_feature_graphic_shows_the_screenshot_instead_of_the_bounds(self):
        root = render.fill_template(
            render.FEATURED_TEMPLATE.read_text(), Path("/raw.png"), None, "18:00", Path("/f.ttf")
        )
        ids = [element.get("id") for element in root.iter()]
        self.assertNotIn("screenshot-bounds", ids)
        images = [image.get(render.XLINK + "href") for image in root.iter(f"{SVG}image")]
        self.assertIn("file:///raw.png", images)
        time = root.find(f".//{SVG}text[@id='time']")
        self.assertEqual("18:00", "".join(time.itertext()).strip())

    def test_reducing_keeps_the_brightness_and_the_position(self):
        rows = render.resampling(1280, 258, render.FEATURED_SHARPENING)
        self.assertEqual(258, len(rows))
        for index, row in enumerate(rows):
            self.assertAlmostEqual(1, sum(weight for _, weight in row))
            self.assertTrue(all(0 <= pixel < 1280 for pixel, _ in row))
            strongest = max(row, key=lambda entry: entry[1])[0]
            self.assertAlmostEqual((index + 0.5) * 1280 / 258, strongest + 0.5, delta=1)

    def test_feature_graphic_has_whole_pixels_for_the_screenshot(self):
        bounds = render.whole_bounds(render.FEATURED_TEMPLATE.read_text())
        raw_width, raw_height = render.png_size(render.FEATURED_RAW)
        self.assertTrue(all(isinstance(value, int) for value in bounds))
        self.assertAlmostEqual(raw_width / raw_height, bounds[2] / bounds[3], delta=0.002)

    def test_tablet_screenshots_are_16_9(self):
        self.assertTrue(render.is_tablet_size(2560, 1440))
        self.assertFalse(render.is_tablet_size(2560, 1600))
        self.assertFalse(render.is_tablet_size(1440, 2560))
        self.assertFalse(render.is_tablet_size(1280, 720))


if __name__ == "__main__":
    unittest.main()
