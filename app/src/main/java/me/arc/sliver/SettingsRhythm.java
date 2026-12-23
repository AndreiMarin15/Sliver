package me.arc.sliver;

/** Shared spacing and target tokens for settings, independent of theme colors. */
final class SettingsRhythm {
 static final int TARGET=48, ROW=58, PAGE_TOP=8, PAGE_BOTTOM=24, SECTION=20, CORNER=16;
 static int shellInset(boolean compact){return compact?10:14;}
 static int contentInset(boolean compact){return compact?8:12;}
 static int pageInset(boolean compact){return shellInset(compact)+contentInset(compact);}
 private SettingsRhythm(){}
}
