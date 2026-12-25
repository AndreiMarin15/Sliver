package me.arc.sliver.cover;
public final class DirectCoverEnergyTest {
 public static void main(String[] args){
  if(!DirectCoverEnergy.displaySignal(0)||!DirectCoverEnergy.displaySignal(1)||DirectCoverEnergy.displaySignal(2))
   throw new AssertionError("keep only main and cover callbacks");
  if(DirectCoverEnergy.observeNoticeChanges(false,false)||!DirectCoverEnergy.observeNoticeChanges(true,false)||
     !DirectCoverEnergy.observeNoticeChanges(false,true))throw new AssertionError("Only observe when a cover feature needs updates");
  if(DirectCoverEnergy.glanceForNotification(false)||!DirectCoverEnergy.glanceForNotification(true))
   throw new AssertionError("only Live Updates need glance work on an unrelated notification");
  if(DirectCoverEnergy.FIRST_RETURN_CHECK_MS!=280||DirectCoverEnergy.fallbackHomeDelay(0)!=300||DirectCoverEnergy.fallbackHomeDelay(9999)!=300||
     DirectCoverEnergy.fallbackHomeDelay(10000)!=450||DirectCoverEnergy.fallbackHomeDelay(60000)!=650)
   throw new AssertionError("keep initial return fast and back off later");
  if(DirectCoverEnergy.agendaDelay(10_000,0)!=-1||DirectCoverEnergy.agendaDelay(10_000,20_000)!=10_250||
     DirectCoverEnergy.agendaDelay(10_000,9_000)!=300)
   throw new AssertionError("refresh only when a displayed event begins");
  System.out.println("Direct Cover battery scheduling checks passed.");
 }
}
