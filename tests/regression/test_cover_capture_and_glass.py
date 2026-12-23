from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]/"app/src/main/java/me/arc/sliver"
def java(n):
    return (ROOT/(n+".java")).read_text()
class CoverCaptureAndGlass(unittest.TestCase):
    def test_home_reattach_cannot_inherit_secure_popup_flag(self):
        service=java("DirectCoverService")
        self.assertIn("overlay.closePrivatePanels()",service)
        self.assertIn("homeParams.flags&=~WindowManager.LayoutParams.FLAG_SECURE",service)
        overlay=java("DirectCoverOverlay")
        self.assertIn("if(!hasPrivatePanel())actions.privacy(false)",overlay)
        self.assertEqual(overlay.count("if(!actions.privacy(true))"),2)
    def test_partial_transparency_uses_source_over_not_an_opaque_base(self):
        source=java("CoverFrost")
        self.assertNotIn("fill.setColor(base)",source)
        self.assertIn("wallpaper.setAlpha(CoverGlassBlend.blur(strength))",source)
        self.assertIn("fill.setColor(canDraw?tint:fallbackTint)",source)
        self.assertIn("CoverGlassBlend.argb(smoke,alpha)",java("CoverPopupEdge"))
    def test_liquid_frost_is_a_local_surface(self):
        source=java("CoverFrost")
        self.assertIn("wallpaper.draw(canvas)",source)
        self.assertNotIn("v.draw(canvas)",source)
        self.assertIn("FrostBlur.soften",source)
        self.assertIn("matrix.postScale(1.025f,1.025f",source)
        self.assertIn("c.drawRoundRect(rect,radius,radius,sheen)",source)
if __name__=="__main__":
    unittest.main()
