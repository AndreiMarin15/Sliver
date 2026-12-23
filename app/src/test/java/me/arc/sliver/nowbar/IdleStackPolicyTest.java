package me.arc.sliver.nowbar;
public final class IdleStackPolicyTest {
 static void equal(int a,int b){if(a!=b)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  int event=IdleStackPolicy.bit(0), battery=IdleStackPolicy.bit(2),queue=IdleStackPolicy.bit(5);
  int stack=event|battery|queue;
  equal(IdleStackPolicy.choose(stack,battery|queue,0),2);
  equal(IdleStackPolicy.choose(stack,battery|queue,5),5);
  equal(IdleStackPolicy.step(stack,0,-1),5);
  equal(IdleStackPolicy.step(stack,5,1),0);
  equal(IdleStackPolicy.step(stack,2,1),5);
  equal(IdleStackPolicy.toggle(stack,2),event|queue);
  equal(IdleStackPolicy.toggle(stack,4),stack);
  equal(IdleStackPolicy.eligible(stack,false),battery|queue);
  equal(IdleStackPolicy.eligible(stack,true),stack);
  equal(IdleStackPolicy.eligible(event|battery,false),battery);
  equal(IdleStackPolicy.step(IdleStackPolicy.eligible(stack,true),2,1),5);
  equal(IdleStackPolicy.step(IdleStackPolicy.eligible(stack,true),0,-1),5);
  equal(IdleStackPolicy.toggle(queue,5),0);
  equal(IdleStackPolicy.choose(IdleStackPolicy.eligible(0,true),stack,5),4);
  equal(IdleStackPolicy.choose(stack,0,5),4);
  equal(IdleStackPolicy.index(stack,5),3);
  System.out.println("Idle stack order, wrap, unavailable filtering, and clearing passed.");
 }
}
