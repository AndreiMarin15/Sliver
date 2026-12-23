from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"

class CoverUsabilityRules(unittest.TestCase):
    def test_idle_choices_do_not_override_bottom_slot_mode(self):
        source = (ROOT / "CoverShortcutsSettings.java").read_text()
        self.assertIn("nowOptions.setVisibility(mode==CoverBottomSlot.NOW?View.VISIBLE:View.GONE)", source)
        idle = source.split("IdleStackSupport.toggle(prefs,choice)", 1)[1].split("idleRows.addView", 1)[0]
        self.assertNotIn("CoverBottomSlot.KEY", idle)
        bridge = (ROOT / "IdleStackSupport.java").read_text().split("static void toggle(",1)[1].split("static int resolve(",1)[0]
        self.assertNotIn("CoverBottomSlot.KEY", bridge)
        self.assertIn("requestFocus()", idle)
        self.assertIn("preview.setVisibility(mode==CoverBottomSlot.NONE?View.GONE:View.VISIBLE)", source)

    def test_app_search_distinguishes_loading_empty_and_retry(self):
        source = (ROOT / "DirectCoverOverlay.java").read_text()
        self.assertIn("Loading apps…", source)
        self.assertIn("No matching apps. Try a shorter name or clear your search.", source)
        self.assertIn("Couldn’t load apps. Tap to retry.", source)
        self.assertIn("status.setClickable(retryApps)", source)
        self.assertIn("retryApps?dp(48):0", source)

    def test_shared_buttons_have_visible_focus_and_minimum_touch_height(self):
        source = (ROOT / "PopupStyle.java").read_text()
        self.assertIn("android.R.attr.state_focused", source)
        self.assertIn("focused.setStroke(dp(2)", source)
        self.assertIn("v.setMinHeight(dp(48))", source)

    def test_cover_search_requires_a_query_without_favorite_suggestions(self):
        source = (ROOT / "DirectCoverOverlay.java").read_text()
        search = source.split("private void render(){", 1)[1].split("}else if(page==DRAWER)", 1)[0]
        self.assertIn("if(!query.text.isEmpty())", search)
        self.assertIn("!hiddenFromDrawer", search)
        self.assertNotIn("CoverFavoriteActions", search)
        self.assertIn('blankSearch?"Type an app name to find it."', source)

    def test_settings_search_keeps_gutters_and_touch_target(self):
        source = (ROOT / "MainActivity.java").read_text()
        search = source.split("private void renderSettingsFind(", 1)[1].split("private void addPermissionSetup", 1)[0]
        self.assertIn("SettingsRhythm.contentInset(compact)", source)
        self.assertIn("searchRow.setPaddingRelative", search)
        self.assertIn("input.setPaddingRelative", search)
        self.assertIn("input.setMinHeight(dp(48))", search)
        self.assertIn("fieldSpace.topMargin", search)
        self.assertIn("fieldSpace.bottomMargin", search)

    def test_studio_landing_has_inline_search_and_staged_layout_choice(self):
        source = (ROOT / "MainActivity.java").read_text()
        studio = source.split("case SETTINGS_LAYOUT:{", 1)[1].split("case SETTINGS_APPS:", 1)[0]
        self.assertIn("renderSettingsFind(search,dashboard)", source)
        self.assertIn("dashboard.setVisibility(blank?View.VISIBLE:View.GONE)", source)
        self.assertIn("CoverLayoutArtwork", source)
        self.assertIn("draft[0]=useGrid;renderChoice.run();", studio)
        self.assertIn("putBoolean(CoverGridPolicy.ENABLED,draft[0]).apply()", studio)
        self.assertIn("apply.setVisibility(draft[0]==installed?View.GONE:View.VISIBLE)", studio)
        self.assertIn('settingsSection(host,"YOUR COVER")', source)

    def test_frost_and_grid_controls_are_dedicated_destinations(self):
        setup = (ROOT / "DirectCoverSetup.java").read_text()
        self.assertIn("if(frost){addPanelOpacity", setup)
        self.assertIn("if(gestures){gridGestures", setup)
        self.assertLess(setup.index("if(frost){"),setup.index("LinearLayout launch="))
        self.assertLess(setup.index("if(gestures){"),setup.index("LinearLayout launch="))
        self.assertNotIn("pickGridGesture", setup)

    def test_deep_editors_use_a_persistent_footer_and_collapsible_preview(self):
        source = (ROOT / "MainActivity.java").read_text()
        editor = source.split("private LinearLayout customizePanel(", 1)[1].split("private Switch previewToggle", 1)[0]
        self.assertIn('SettingsSurface.footer(root,controls,inset,"Cancel"', editor)
        self.assertIn('SliverMotion.disclosure(detail,on)', editor)
        self.assertIn('editorSection(customize,"Wallpaper & frost"', source)
        self.assertIn('new String[]{"Favorites","A–Z list"}', source)

    def test_archived_theme_filter_does_not_change_current_preference(self):
        source = (ROOT / "MainActivity.java").read_text()
        redraw = source.split("final Runnable filterPresets", 1)[1].split("familyPicker.setOnCheckedChangeListener", 1)[0]
        self.assertIn("SliverTheme.showInCollection(i,families[filter])", redraw)
        self.assertNotIn("prefs.edit", redraw)

    def test_live_thumb_arc_matches_preview_without_widening_hit_area(self):
        overlay = (ROOT / "DirectCoverOverlay.java").read_text()
        preview = (ROOT / "ScrubStylePreview.java").read_text()
        for shared in ("ThumbArc.reach", "ThumbArc.falloff", "ThumbArc.badgeRadius"):
            self.assertIn(shared, overlay)
            self.assertIn(shared, preview)
        self.assertIn("edge<padding+listInset", overlay)
        self.assertIn("post(this::refreshScrubStyle)", overlay)
        self.assertIn("DirectOverlayPolicy.releasedLetter(lastPreview,key)", overlay)
