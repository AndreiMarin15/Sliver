package me.arc.sliver.notifications;
import java.util.*;
public final class NoticeThreadsTest {
 private static NoticeThreads.Line<String> line(String source,String sender,String text,long when){
  return new NoticeThreads.Line<>(source,sender,text,when);
 }
 private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 public static void main(String[] args){
  NoticeThreads.Line<String> a=line("new","Ana","Hello",100);
  NoticeThreads.Line<String> b=line("new","Ana","Hello",101);
  NoticeThreads.Line<String> c=line("new","Ana","See you soon",102);
  NoticeThreads.Line<String> d=line("old","Ana","Earlier",90);
  List<NoticeThreads.Line<String>> ordered=NoticeThreads.merge(Arrays.asList(
   Arrays.asList(a,b,c),Arrays.asList(d,line("old","Ana","Hello",100))));
  check(ordered.size()==4,"overlapping snapshots are not duplicated");
  check(ordered.get(0)==d&&ordered.get(1)==a&&ordered.get(2)==b&&ordered.get(3)==c,"chronology and newest live source retained");
  check(NoticeThreads.merge(Arrays.asList(Arrays.asList(a,a),Arrays.asList(a))).size()==2,"even identical messages in one bundle survive");
  check(NoticeThreads.merge(Arrays.asList(Arrays.asList(a,line("new","Bea","Hello",100)))).size()==2,"distinct senders survive");
  check(NoticeThreads.merge(Collections.<List<NoticeThreads.Line<String>>>emptyList()).isEmpty(),"no history is invented");
  String ana=NoticeThreads.senderKey(null,"",false,"","Ana","notice-1");
  check(ana.equals(NoticeThreads.senderKey(null,"",false,"","Ana","notice-2")),"same person with distinct notifications");
  check(!ana.equals(NoticeThreads.senderKey(null,"",false,"","Bea","notice-3")),"different people");
  check(!NoticeThreads.senderKey("same-chat","Group",true,"ana-id","Ana","notice-1")
   .equals(NoticeThreads.senderKey("same-chat","Group",true,"bea-id","Bea","notice-1")),"different senders within one bundle");
  check(!NoticeThreads.senderKey("chat-a","",false,"","Ana","notice-1")
   .equals(NoticeThreads.senderKey("chat-b","",false,"","Ana","notice-2")),"same-name direct chats kept separate");
  String full="First line\n"+String.join("",Collections.nCopies(9000,"x"))+"\nLast line";
  check(full.equals(NoticeThreads.fullText(new StringBuilder(full))),"full text and line breaks preserved beyond old caps");
  check(NoticeThreads.fullText(null).isEmpty(),"no text is invented");
  System.out.println("Notification conversation merge tests passed.");
 }
}
