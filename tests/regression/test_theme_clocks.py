import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / 'app/src/main/java/me/arc/sliver'


class ThemeClockTest(unittest.TestCase):
    def test_all_presets_have_real_clock_choices(self):
        palette = (SRC / 'SliverTheme.java').read_text()
        clocks = (SRC / 'CoverClockStyle.java').read_text()
        themes = re.search(r'\bTHEMES=\{(.*?)\}', palette, re.S).group(1)
        names = re.findall(r'"([^"]+)"', themes)
        mappings = re.search(r'\bPRESET_CLOCKS=\{(.*?)\}', clocks, re.S).group(1)
        mapped = re.findall(r'\b[A-Z_]+\b', mappings)
        self.assertEqual(len(names), len(mapped))
        self.assertGreaterEqual(len(set(mapped)), 16)
        declared = set(re.findall(r'\b([A-Z_]+)=\d+', clocks))
        self.assertLessEqual(set(mapped), declared)
        pairing = dict(zip(names, mapped))
        self.assertEqual(pairing['Silver Orbit'], 'ETCH')
        self.assertEqual(pairing['Phosphor'], 'TERMINAL')
        self.assertEqual(pairing['Amber CRT'], 'LCD')
        self.assertEqual(pairing['Strawberry Pixels'], 'PIXEL_PRINCESS')

    def test_themes_preview_and_apply_a_draft_clock(self):
        activity = (SRC / 'MainActivity.java').read_text().split(' private void themeSettings(){', 1)[1]
        self.assertIn('showCoverPreview(preview,clockVisible,themeClock[0]);', activity)
        self.assertIn('themeClock[0]=CoverClockStyle.forTheme(preset)', activity)
        self.assertIn('.putInt(CoverWidget.CLOCK_SKIN,themeClock[0])', activity)
        self.assertIn('if(CoverClockStyle.known(recipe.clock))', activity)
