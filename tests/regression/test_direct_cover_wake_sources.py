from pathlib import Path
import unittest


class DirectCoverWakeClockTest(unittest.TestCase):
    service = Path('app/src/main/java/me/arc/sliver/DirectCoverService.java').read_text()

    def test_sleep_clock_includes_suspend(self):
        self.assertIn('wake.screenOff(SystemClock.elapsedRealtime())', self.service)
        self.assertIn('wake.takeSleepGap(SystemClock.elapsedRealtime())', self.service)
        self.assertIn('elapsed=SystemClock.elapsedRealtime()', self.service)
        self.assertIn('if(wake.hasSleepGap(elapsed))slept=wake.takeSleepGap(elapsed)', self.service)

    def test_restore_stays_behind_display_and_before_new_app_probe(self):
        refresh = self.service.split('private void refresh(boolean signal)', 1)[1]
        self.assertLess(refresh.index('if(outer==null)'), refresh.index('wake.shouldRestoreAfterGap('))
        self.assertLess(refresh.index('wake.shouldRestoreAfterGap('), refresh.index('if(slept&&overlay==null)coverUnlock.present(now)'))
        self.assertLess(refresh.index('coverUnlock.takeProbe()'), refresh.index('showOverlay(outer,'))

    def test_late_unlock_checks_are_gated_to_visible_locked_cover(self):
        refresh = self.service.split('private void refresh(boolean signal)', 1)[1]
        self.assertIn('boolean lockedCover=locked&&DirectCoverDisplay.coverAwake(this)', refresh)
        self.assertLess(refresh.index('if(outer==null)'), refresh.index('retryWake(lockedCover,now)'))
        self.assertIn('if(ineligibleSince>=0&&!wake.pending()){wake.begin();attachAttempts=0;}', refresh)
        self.assertIn('if(delay<0&&lockedCover)delay=wake.lateUnlockDelay(now)', refresh)
