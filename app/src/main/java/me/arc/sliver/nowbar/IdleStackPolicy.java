package me.arc.sliver.nowbar;

/** Pure ordering and migration rules for the camera-safe idle slot. */
public final class IdleStackPolicy {
 public static final int EVENT=0, BLANK=4, QUEUE=5;
 public static final int MASK=(1<<0)|(1<<1)|(1<<2)|(1<<3)|(1<<5);
 public static int visibleIndex(int choice){return choice<0||choice>QUEUE||choice==BLANK?-1:choice>=BLANK?choice-1:choice;}
 public static int bit(int which){return which>=0&&which<=QUEUE&&which!=BLANK?1<<which:0;}
 public static int choose(int selected,int available,int favored){
  int eligible=selected&available&MASK;
  return eligible==0?BLANK:(eligible&bit(favored))!=0?favored:Integer.numberOfTrailingZeros(eligible);
 }
 public static int eligible(int selected,boolean eventAvailable){
  // Pick Up Later owns a real empty/loading state, so data never changes its swipe position.
  return selected & (eventAvailable?MASK:MASK&~bit(EVENT));
 }
 public static int toggle(int selected,int choice){return (selected^bit(choice))&MASK;}
 public static int step(int selectable,int chosen,int direction){
  int eligible=selectable&MASK;
  if(eligible==0)return BLANK;
  int base=choose(eligible,eligible,chosen);
  for(int n=1;n<=6;n++){
   int candidate=Math.floorMod(base+(direction<0?-n:n),6);
   if((eligible&bit(candidate))!=0)return candidate;
  }
  return base;
 }
 public static int index(int mask,int current){
  int bit=bit(current);
  return bit==0||(mask&bit)==0?0:Integer.bitCount(mask&(bit-1))+1;
 }
 private IdleStackPolicy(){}
}
