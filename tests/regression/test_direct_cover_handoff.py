from pathlib import Path
import unittest


class DirectCoverHandoffTest(unittest.TestCase):
    service = Path('app/src/main/java/me/arc/sliver/DirectCoverService.java').read_text()

    def between(self, start, end):
        return self.service.split(start, 1)[1].split(end, 1)[0]

    def test_app_start_is_not_delayed(self):
        launcher = self.between('private void openFromOverlay(', 'private void watchReturn(')
        notify = self.between('private void openNoticeFromOverlay(', 'private void beginHandoff(')
        self.assertLess(launcher.index('DirectCoverDisplay.launch('), launcher.index('revealAfterLaunch('))
        self.assertLess(notify.index('action.send('), notify.index('revealAfterLaunch('))
        reveal = self.between('private void revealAfterLaunch(', 'private void showSamsungCover(')
        self.assertIn('main.postDelayed(revealLaunch,DirectCoverHomePolicy.LAUNCH_REVEAL_MS)', reveal)
        self.assertIn('DirectCoverDisplay.current(this)!=null', reveal)

    def test_external_check_only_runs_with_visible_cover_and_access(self):
        watch = self.between('private void watchExternal(', 'private void stopExternalWatch(')
        self.assertIn('!DirectCoverReturn.granted(this)', watch)
        check = self.between('private final Runnable checkExternal', 'private final Runnable retry')
        self.assertIn('DirectCoverDisplay.current(DirectCoverService.this)==null', check)
        self.assertIn('!DirectCoverReturn.granted(DirectCoverService.this)', check)
        self.assertIn('stopExternalWatch();', self.between('private void detach(', 'void onDestroy('))

    def test_manual_samsung_home_is_not_immediately_covered(self):
        self.assertIn('pausedForSamsung=appHandoff=true', self.between('private void showSamsungCover(', 'private void refresh('))
        self.assertIn('if(appHandoff&&!pausedForSamsung&&returnWatch==null', self.service)
        self.assertIn('if(pausedForSamsung)clearHandoff();', self.service)
