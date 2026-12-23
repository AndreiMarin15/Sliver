from pathlib import Path
import unittest

class CoverPlayerStrip(unittest.TestCase):
    def test_reuses_compact_widget_controls_and_checks_privacy_first(self):
        root = Path(__file__).resolve().parents[2]
        source = (root / "app/src/main/java/me/arc/sliver/DirectCoverOverlay.java").read_text()
        body = source.split("void updateMedia(){", 1)[1].split("private int dp", 1)[0]
        self.assertIn("R.layout.widget_live_controls", body)
        self.assertNotIn("pill(", body)
        self.assertLess(body.index("LabNotifications.unlocked(ctx)"), body.index("state.sameCover"))
        self.assertIn('"Dismiss paused track","dismiss",state,!state.playing', body)
        self.assertIn("WidgetLiveMedia.coverAction(ctx,cmd,state.key)", body)

    def test_player_is_in_lower_cover_not_clock_header(self):
        root = Path(__file__).resolve().parents[2]
        source = (root / "app/src/main/java/me/arc/sliver/DirectCoverOverlay.java").read_text()
        self.assertNotIn("header.addView(media)", source)
        self.assertLess(source.index("content.addView(body"), source.index("addView(media,mediaPosition)"))
        self.assertLess(source.index("addView(media,mediaPosition)"), source.index("content.addView(coverDock"))
        self.assertIn("CoverNowBar.contentReserve(mediaBottomPx", source)
        self.assertIn("mediaBottomPx-getPaddingBottom()", source)
        self.assertIn("Gravity.BOTTOM|Gravity.LEFT", source)
        self.assertIn("dismissBottomCard(dx<0?-1:1)", source)
        self.assertIn("dismissedNowCards.add(key)", source)
        self.assertIn("bottomMode()==CoverBottomSlot.SHORTCUTS", source)
        self.assertIn("bottomMode()==CoverBottomSlot.NOW", source)
        self.assertIn("stepBottomGesture(dy<0?1:-1)", source)
        self.assertIn("if(bottomCount()>0)stepBottomCard(direction);", source)
        self.assertIn("CoverFrost.bind(strip,frost,palette.base,palette.ink,dp(25)", source)
        self.assertIn("WidgetLiveMedia.current(ctx,state.key)", source)

    def test_art_uses_only_matching_local_media_and_is_not_put_in_widgets(self):
        root = Path(__file__).resolve().parents[2]
        overlay = (root / "app/src/main/java/me/arc/sliver/DirectCoverOverlay.java").read_text()
        source = (root / "app/src/main/java/me/arc/sliver/WidgetLiveMedia.java").read_text()
        body = source.split("static Drawable coverArtwork(", 1)[1].split("static MediaController current(", 1)[0]
        self.assertLess(body.index("!coverActive(c)"), body.index("getMetadata()"))
        self.assertIn("current(c,expected)", body)
        self.assertIn("sameTrack&&meta!=null", body)
        self.assertIn("METADATA_KEY_DISPLAY_ICON", body)
        self.assertIn("METADATA_KEY_ALBUM_ART", body)
        self.assertIn("notice.title.equals(s.displayTitle())", body)
        self.assertNotIn("openInputStream", body)
        self.assertNotIn("getApplicationIcon", body)
        self.assertIn("bindMediaAppIcon(artwork,state.key,4)", overlay)
        self.assertIn("getApplicationIcon(pkg)", overlay)
        self.assertIn("if(service!=null&&widgetChanged)", source)
        self.assertIn("artwork.setClipToOutline(true)", overlay)

    def test_dismissal_targets_only_current_clearable_notification(self):
        root = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"
        overlay = (root / "DirectCoverOverlay.java").read_text()
        source = (root / "LabNotifications.java").read_text()
        body = source.split("static boolean dismissNowNotice(", 1)[1].split("static int dismissBatch", 1)[0]
        self.assertIn("new String[]{shown.key}", body)
        self.assertIn("!shown.same(current)||!candidate.isClearable()||!visible(candidate)", body)
        self.assertIn("!token.equals(WidgetMediaNotice.token", body)
        self.assertNotIn("cancelAll", body)
        self.assertNotIn(".send(", body)
        self.assertIn("WidgetLiveMedia.dismissCoverNotice(ctx,dismissedMedia)", overlay)
        self.assertIn("LabNotifications.dismissNowNotice(ctx,dismissedLive.notice,null)", overlay)

    def test_next_event_is_idle_only_and_hides_while_scrubbing(self):
        source = (Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver/DirectCoverOverlay.java").read_text()
        self.assertIn("boolean scrubbing=railOwnsTouch||scrubPreview!=null||page!=HOME", source)
        self.assertIn("CoverIdleEvent.inSlot(idleCalendarMode(),!scrubbing&&activityCount==0&&idleEventEligible(idleCalendarEvent,now),activityCount,scrubbing)", source)
        self.assertIn("WidgetStatus.NextEvent next=lowerCalendar?null:event;", source)
        self.assertIn("reveal&&!event.title.isEmpty()", source)

    def test_idle_calendar_time_has_an_independent_line_and_tap_is_inline(self):
        root = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"
        source = (root / "DirectCoverOverlay.java").read_text()
        view = source.split("private void drawIdleEvent(", 1)[1].split("private void updateGlance", 1)[0]
        tap = source.split("private void toggleIdleCalendarEvent()", 1)[1].split("private void useInlineCalendarAction", 1)[0]
        self.assertIn("eventTime.setSingleLine(true)", view)
        self.assertLess(view.index("eventCard.addView(header"), view.index("eventCard.addView(eventTitle"))
        self.assertIn("eventTitle=text", view)
        self.assertIn("eventExpanded=true", tap)
        self.assertNotIn("actions.open", tap)
        self.assertIn("actions.openEvent(chosen)", source)
        self.assertIn("java.util.Objects.equals(seen,chosen.getData())", source)
        reader = (root / "CoverInlineEvent.java").read_text()
        self.assertIn('Instances.EVENT_ID+"=? AND "+Instances.BEGIN+"=? AND "+Instances.VISIBLE+"=1"', reader)

    def test_event_chevron_points_in_the_direction_of_the_next_action(self):
        root = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"
        source = (root / "DirectCoverOverlay.java").read_text()
        view = source.split("private void drawIdleEvent(", 1)[1].split("private void updateGlance", 1)[0]
        self.assertIn("eventChevron=new SliverGlyph(ctx,SliverGlyph.FORWARD", view)
        # The glyph faces right; Android rotates clockwise, so up is 270°.
        self.assertIn("eventChevron.setRotation(eventExpanded?90:270);", view)

    def test_inline_calendar_uses_regular_cover_launch_not_event_uri(self):
        root = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"
        source = (root / "CoverInlineEvent.java").read_text()
        self.assertIn("new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)", source)
        self.assertIn("DirectCoverDisplay.canLaunch(c,launch,display)", source)
        self.assertNotIn("ContentUris.withAppendedId", source)
        self.assertIn("actions.openEvent(launch)", (root / "DirectCoverOverlay.java").read_text())

    def test_animated_resize_reserves_final_space_and_charge_is_event_driven(self):
        root = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"
        source = (root / "DirectCoverOverlay.java").read_text()
        self.assertIn("ValueAnimator.ofInt(from,height)", source)
        self.assertIn("CoverNowBar.contentReserve(mediaBottomPx,nowBarHeight()", source)
        self.assertIn("!sticky&&Boolean.FALSE.equals(idleCharging)&&charging", source)
        self.assertIn("!SliverMotion.enabled()){dismiss.run();return;}", source)
        self.assertIn("putExtra(QuickCapture.LIBRARY,true).putExtra(GlanceSlot.OPEN,true)", source)

    def test_bottom_previews_do_not_read_private_record_sources(self):
        root = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"
        preview = (root / "CoverSlotPreview.java").read_text()
        self.assertNotIn("WidgetStatus.next(", preview)
        self.assertNotIn("GlanceSlot.pin(", preview)
        self.assertNotIn("WidgetLiveMedia", preview)
        settings = (root / "MainActivity.java").read_text()
        self.assertIn('settingsLink(activity,"◒","Now Bar & bottom slot"', settings)
        self.assertIn("favoriteSample.show(SettingsPreview.FAVORITES", settings)

    def test_cover_rediscovers_media_independently_of_widget_and_clears_when_hidden(self):
        root = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"
        media = (root / "WidgetLiveMedia.java").read_text()
        service = (root / "DirectCoverService.java").read_text()
        cover = (root / "DirectCoverOverlay.java").read_text()
        self.assertIn("DirectCoverService.active()&&coverEnabled(c)", media)
        self.assertIn("coverEnabled(c)&&DirectCoverService.mediaCoverVisible()&&LabNotifications.unlocked(c)", media)
        self.assertIn("if(service!=null&&coverActive(service))reconcile()", media)
        self.assertIn("WidgetLiveMedia.coverWindowShown()", service)
        self.assertIn("WidgetLiveMedia.coverWindowHidden()", service)
        self.assertIn("dismissedMediaRuns.has(state.runKey())", cover)
        self.assertIn("key+\":\"+playbackRun", media)
