from pathlib import Path
import unittest

SRC = Path(__file__).resolve().parents[2] / 'app/src/main/java/me/arc/sliver'

class GridNativeWidgetsTest(unittest.TestCase):
    def test_builtins_do_not_bind_or_delete_platform_widget_ids(self):
        picker = (SRC / 'CoverGridWidgetSettings.java').read_text()
        native_add = picker.split('private void addNative(int id)',1)[1].split('private void finishAdd',1)[0]
        self.assertIn('CoverGridPolicy.nativeId(id)', native_add)
        self.assertIn('CoverGridWidgets.state(this).edit()', native_add)
        self.assertNotIn('allocateAppWidgetId', native_add)
        self.assertNotIn('bindAppWidgetIdIfAllowed', native_add)
        self.assertIn('private void deleteId(int id){if(id<=0)return;', picker)
        self.assertIn('m==null||id<=0?null:m.getAppWidgetInfo(id)', (SRC / 'CoverGridWidgets.java').read_text())

    def test_media_updates_are_visible_event_only_and_reuse_existing_guard(self):
        grid = (SRC / 'DirectCoverGrid.java').read_text()
        native = (SRC / 'GridNativeWidget.java').read_text()
        self.assertIn('if(active&&!drawering&&nativeMedia!=null)nativeMedia.updateMedia()', grid)
        self.assertIn('if(remote&&manager!=null)', grid)
        self.assertIn('LabNotifications.unlocked(c)&&p.getBoolean(SliverLab.WIDGET_MEDIA,false)&&LabNotifications.granted(c)', native)
        self.assertIn('InnerSurface.live(getContext()))WidgetLiveMedia.action', native)
        self.assertNotIn('postDelayed', native)
        self.assertNotIn('MediaSessionManager', native)
        self.assertIn('if(preview||id!=CoverGridPolicy.NATIVE_MEDIA',native)

    def test_picker_frost_only_renders_owned_wallpaper(self):
        picker = (SRC / 'CoverGridWidgetSettings.java').read_text()
        frost = picker.split('private void showFrosted',1)[1].split('private void addProviderCard',1)[0]
        self.assertIn('DirectCoverWallpaper.apply(this,wallpaper,color)',frost)
        self.assertIn('new CoverFrost(wallpaper)',frost)
        self.assertNotIn('PixelCopy',frost)
        self.assertNotIn('MediaProjection',frost)
