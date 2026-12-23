from java_source import java_file
from unittest import TestCase

SOURCE = java_file("MainActivity.java").read_text()


class SettingsPermissions(TestCase):
    def test_shortcuts_are_above_the_featured_rows_and_require_a_tap(self):
        self.assertLess(SOURCE.index("addPermissionSetup(host);"), SOURCE.index('settingsSection(host,"YOUR COVER")'))
        shortcut = SOURCE.split("private void addPermissionSetup", 1)[1].split("private void openPermissionSettings", 1)[0]
        self.assertIn("if(missing==0)return;", shortcut)
        self.assertIn("this::requestAgendaAccess", shortcut)
        self.assertIn("ACTION_NOTIFICATION_LISTENER_SETTINGS", shortcut)
        self.assertNotIn("requestPermissions(", shortcut)

    def test_calendar_denial_does_not_erase_feature_choice(self):
        callback = SOURCE.split("void onRequestPermissionsResult", 1)[1].split("private void coverRoutingCheck", 1)[0]
        self.assertNotIn("setAgenda(", callback)
        status = java_file("WidgetStatus.java").read_text()
        self.assertIn("&&ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED", status)
