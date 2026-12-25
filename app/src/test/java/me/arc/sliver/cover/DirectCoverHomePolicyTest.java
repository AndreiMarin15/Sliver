package me.arc.sliver.cover;
public final class DirectCoverHomePolicyTest{
 private static int checks;
 static void expect(boolean want,boolean got){if(want!=got)throw new AssertionError("check "+(checks+1));checks++;}
 public static void main(String[] args){
  expect(true,DirectCoverHomePolicy.show(true,false,false,false));
  expect(false,DirectCoverHomePolicy.show(false,false,false,false));
  expect(false,DirectCoverHomePolicy.show(true,true,false,false));
  expect(false,DirectCoverHomePolicy.show(true,false,true,false));
  expect(false,DirectCoverHomePolicy.show(true,false,false,true));
  String system="com.android.systemui";
  expect(true,DirectCoverHomePolicy.isCoverHome(system,"com.example.SubScreenMainActivity"));
  expect(false,DirectCoverHomePolicy.isCoverHome(system,"com.example.SubScreenNotificationMain"));
  expect(false,DirectCoverHomePolicy.isCoverHome(system,"com.example.CoverScreenKeyguardMain"));
  expect(false,DirectCoverHomePolicy.isCoverHome(system,"com.example.CoverScreenWalletHome"));
  expect(false,DirectCoverHomePolicy.isCoverHome(system,"com.example.CoverScreenPermissionHome"));
  expect(false,DirectCoverHomePolicy.isCoverHome("other.app","com.example.SubScreenMainActivity"));
  expect(false,DirectCoverHomePolicy.isCoverHome("com.sec.android.app.launcher","com.example.InnerHome"));
  expect(true,DirectCoverHomePolicy.isCoverHome(system,"com.android.systemui.subscreen.SubScreenActivity"));
  expect(true,DirectCoverHomePolicy.isCoverHome("com.samsung.android.app.aodservice","com.samsung.android.app.aodservice.CoverScreenHomeActivity"));
  expect(false,DirectCoverHomePolicy.isCoverHome("com.samsung.android.app.coverlauncher","com.samsung.android.app.coverlauncher.DialogActivity"));
  expect(true,DirectCoverHomePolicy.acceptHomeSignal(true,true,"homekey"));
  expect(true,DirectCoverHomePolicy.acceptHomeSignal(true,true,"home"));
  expect(false,DirectCoverHomePolicy.acceptHomeSignal(true,true,"recentapps"));
  expect(false,DirectCoverHomePolicy.acceptHomeSignal(true,true,null));
  expect(false,DirectCoverHomePolicy.acceptHomeSignal(false,true,"homekey"));
  expect(false,DirectCoverHomePolicy.acceptHomeSignal(true,false,"homekey"));
  expect(true,DirectCoverHomePolicy.acceptOverviewSignal(true,true,false,"recentapps"));
  expect(false,DirectCoverHomePolicy.acceptOverviewSignal(true,true,false,"homekey"));
  expect(false,DirectCoverHomePolicy.acceptOverviewSignal(false,true,true,"recentapps"));
  expect(false,DirectCoverHomePolicy.acceptOverviewSignal(true,false,false,"recentapps"));
  expect(true,DirectCoverHomePolicy.acceptOverviewSignal(true,false,true,"recent_apps"));
  expect(false,DirectCoverHomePolicy.acceptOverviewSignal(false,false,true,"recentapps"));
  expect(false,DirectCoverHomePolicy.acceptOverviewSignal(true,true,false,null));
  expect(false,DirectCoverHomePolicy.acceptOverviewSignal(true,true,false,"unknown"));
  expect(false,DirectCoverHomePolicy.isCoverHome(system,"com.example.SubScreenRecentsHomeActivity"));
  expect(false,DirectCoverHomePolicy.isCoverHome(system,"com.example.CoverScreenOverviewMain"));
  expect(true,DirectCoverHomePolicy.isOverviewActivity("com.example.Quickstep"));
  expect(false,DirectCoverHomePolicy.isOverviewActivity("com.example.CoverMainActivity"));
  expect(true,DirectCoverHomePolicy.usageStart(1000,false)==1000);
  expect(true,DirectCoverHomePolicy.usageStart(1000,true)==1350);
  expect(true,DirectCoverHomePolicy.homeDelay(true)==220&&DirectCoverHomePolicy.homeDelay(false)==60);
  expect(true,DirectCoverHomePolicy.yieldToExternal(true,false,"com.sec.android.app.camera","CameraActivity"));
  expect(true,DirectCoverHomePolicy.yieldToExternal(true,false,"chat.app","ThreadActivity"));
  expect(true,DirectCoverHomePolicy.yieldToExternal(true,false,system,"SubScreenNotificationActivity"));
  expect(true,DirectCoverHomePolicy.yieldToExternal(true,false,system,"SubScreenRecentsActivity"));
  expect(false,DirectCoverHomePolicy.yieldToExternal(false,false,"chat.app","ThreadActivity"));
  expect(false,DirectCoverHomePolicy.yieldToExternal(true,true,system,"SubScreenActivity"));
  expect(false,DirectCoverHomePolicy.yieldToExternal(true,false,system,"KeyguardTransition"));
  expect(false,DirectCoverHomePolicy.yieldToExternal(true,false,"android","ResolverActivity"));
  expect(true,DirectCoverHomePolicy.LAUNCH_REVEAL_MS>0&&DirectCoverHomePolicy.LAUNCH_REVEAL_MS<=200);
  System.out.println(checks+" cover home policy checks passed");
 }
}
