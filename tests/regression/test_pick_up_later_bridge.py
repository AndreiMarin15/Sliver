from pathlib import Path
import unittest


class PickUpLaterBridgeTests(unittest.TestCase):
    def text(self, name):
        return Path('app/src/main/java/me/arc/sliver', name + '.java').read_text()

    def test_idle_priority_and_visibility_guards(self):
        bridge = self.text('PickUpLaterBridge')
        overlay = self.text('DirectCoverOverlay')
        self.assertIn('choice!=CHOICE||!canShow||activities!=0', bridge)
        self.assertIn('bottomMode()==CoverBottomSlot.NOW&&connected&&!closed&&!searching&&!scrubbing', overlay)
        self.assertIn('PickUpLaterBridge.watch(this,ctx,IdleStackSupport.queueChoice(prefs),canShow,activityCount)', overlay)
        self.assertIn('row.isShown()&&LabNotifications.unlocked(w.context)', bridge)

    def test_refresh_is_event_driven_and_detach_has_cleanup(self):
        bridge = self.text('PickUpLaterBridge')
        overlay = self.text('DirectCoverOverlay')
        self.assertIn('registerContentObserver(URI,false,this)', bridge)
        self.assertIn('unregisterContentObserver(this)', bridge)
        self.assertNotIn('postDelayed', bridge)
        self.assertIn('PickUpLaterBridge.detach(this);', overlay)
