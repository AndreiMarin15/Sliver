from java_source import java_file
import unittest

class PocketListAndReturn(unittest.TestCase):
    service = java_file('DirectCoverService.java').read_text()
    overlay = java_file('DirectCoverOverlay.java').read_text()
    card = java_file('PocketListCard.java').read_text()
    home_return = java_file('DirectCoverReturn.java').read_text()
    def test_return_is_immediate_but_requires_eligible_cover(self):
        self.assertIn('DirectCoverDisplay.current(DirectCoverService.this)==null', self.service)
        self.assertIn('main.postDelayed(checkReturn,DirectCoverEnergy.FIRST_RETURN_CHECK_MS)', self.service)
        self.assertIn('if(!main.hasCallbacks(restoreFromHomeSignal))', self.service)
        self.assertIn('returnWatch.sawHome',self.service)
        self.assertIn('setEventTypes(UsageEvents.Event.ACTIVITY_RESUMED)',self.home_return)
    def test_pocket_actions_expand_even_empty(self):
        self.assertIn('note==null?"Pocket list":note.line', self.card)
        self.assertIn('note==null?"No pinned note":note.status', self.card)
        self.assertIn('SliverPress.control(header,true,v->toggle.run())',self.card)
        self.assertIn('PocketListPresentation.of(note!=null,note!=null&&note.mark>=0,expanded)',self.card)
        self.assertIn('pocketCard.bind(note,pocketExpanded)',self.overlay)
    def test_pocket_actions_are_guarded_and_collapse(self):
        self.assertIn('LabNotifications.unlocked(ctx)&&bottomCount()==0',self.overlay)
        self.assertIn('if(!canShow||activityCount>0||choice!=CoverIdleChoice.POCKET)hidePocketActions()',self.overlay)
        self.assertIn('CoverIdleChoice.completePinned(prefs,pin,note.mark)',self.overlay)
        self.assertIn('putExtra(QuickCapture.LIBRARY,choose)',self.overlay)
        self.assertIn('if(!choose&&pinned)target.putExtra(GlanceSlot.OPEN,true)',self.overlay)
        self.assertIn('if(noticePopup==null&&!searching&&pocketExpanded)',self.overlay)

if __name__ == '__main__': unittest.main()
