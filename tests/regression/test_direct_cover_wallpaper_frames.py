"""Host checks of renderer state and the apply-to-overlay path, without Samsung hardware."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]/"app/src/main/java/me/arc/sliver"
def java(name):
    return (ROOT/(name+".java")).read_text()
class CoverWallpaperFrames(unittest.TestCase):
    def test_shader_paint_never_gets_translucent_line_color(self):
        source=java("DirectCoverWallpapers")
        self.assertIn("fillPaint.setShader(base);c.drawRect(0,0,w,h,fillPaint)",source)
        self.assertIn("linePaint.setColor(stroke)",source)
        self.assertNotIn("fillPaint.setColor",source)
        self.assertNotIn("fillPaint.setAlpha",source)
    def test_theme_replaces_previous_frame_before_drawing_art(self):
        s=java("DirectCoverWallpaper")
        self.assertIn("new ThemeFrame(p.base",s)
        self.assertIn("this.base=base|0xff000000",s)
        self.assertLess(s.index("PorterDuff.Mode.SRC"),s.index("artwork.draw(canvas)"))
    def test_applied_photo_or_theme_updates_active_and_parked_windows(self):
        self.assertIn("if(saved)DirectCoverService.wallpaperChanged()",java("DirectCoverWallpaperSettings"))
        s=java("DirectCoverService")
        self.assertIn("s.overlay.reloadWallpaper()",s)
        self.assertIn("s.parkedWallpaperDirty=true",s)
        self.assertIn("parkedWallpaperDirty=false;overlay.reloadWallpaper()",s)
if __name__=="__main__":
    unittest.main()
