from pathlib import Path
from unittest import TestCase

ROOT = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"


class CoverHapticsIntegration(TestCase):
    def test_system_and_local_haptic_preferences_are_respected(self):
        haptics = (ROOT / "CoverHaptics.java").read_text()
        self.assertIn("view.isAttachedToWindow()&&enabled(view.getContext())", haptics)
        self.assertIn("view.performHapticFeedback(effect)", haptics)
        self.assertNotIn("FLAG_IGNORE", haptics)
        self.assertIn('previewToggle(shared,"Cover haptics"', (ROOT / "MainActivity.java").read_text())

    def test_feedback_follows_a_committed_gesture_or_accepted_action(self):
        overlay = (ROOT / "DirectCoverOverlay.java").read_text()
        self.assertIn("if(target!=0)CoverHaptics.tick(this);", overlay)
        self.assertNotIn("swipedPastThreshold", overlay)
        notices = (ROOT / "DirectNotificationPopup.java").read_text()
        self.assertIn("next.actionIntent.send(context,0,fill);\n     CoverHaptics.confirm(this);", notices)
        self.assertIn("dismissBatch(getContext(),new ArrayList<>(clearCandidates))>0", notices)
        grid = (ROOT / "DirectCoverGrid.java").read_text()
        self.assertIn("if(moved)CoverHaptics.confirm(this);", grid)
