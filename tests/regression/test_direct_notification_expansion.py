from pathlib import Path
from unittest import TestCase

SOURCE = (Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver/DirectNotificationPopup.java").read_text()


class NotificationExpansionIntegration(TestCase):
    def test_text_and_picture_share_an_inline_disclosure(self):
        self.assertIn('expanded?"Collapse notification":"Expand notification"', SOURCE)
        self.assertIn('if(!expanded){detail.setMaxLines(2)', SOURCE)
        self.assertIn('expanded?NoticePicture.FULL_EDGE:NoticePicture.THUMB_EDGE', SOURCE)
        self.assertIn('card.addView(pictureView(picture,true)', SOURCE)

    def test_open_and_expand_are_separate_and_expansion_rechecks_current_notice(self):
        self.assertIn('if(fresh!=null)open.accept(fresh)', SOURCE)
        self.assertIn('()->toggleExpansion(notice,expanded)', SOURCE)
        toggle = SOURCE.split('private void toggleExpansion', 1)[1].split('private void dismissItem', 1)[0]
        self.assertIn('currentActionNotice(notice)', toggle)
        self.assertIn('clearExpansion();refresh();return;', toggle)

    def test_smaller_action_fill_preserves_touch_target(self):
        self.assertIn("new android.graphics.drawable.InsetDrawable(pill,0,dp(7),0,dp(7))", SOURCE)
        self.assertIn("strip.addView(buttons.get(i),new LinearLayout.LayoutParams(-2,dp(appPress?48:44)))", SOURCE)
        self.assertIn("messages.add(conversation.line(sender,value))", SOURCE)

    def test_chevron_cannot_create_its_own_overflow(self):
        self.assertIn("show=ellipsized(title)||ellipsized(body)", SOURCE)
        self.assertIn("MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(w),MeasureSpec.EXACTLY)", SOURCE)
        self.assertIn("disclosure.circle(android.graphics.Color.TRANSPARENT", SOURCE)
        self.assertNotIn("||!body.isEmpty()||", SOURCE)
