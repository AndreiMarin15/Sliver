package me.arc.sliver.notifications;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
final class NoticeExpansionTest {
 public static void main(String[] args){
  check(!NoticeExpansion.group(false,"A title on a direct chat"));
  check(NoticeExpansion.group(true,""));
  check(NoticeExpansion.group(null,"Weekend plans")&&!NoticeExpansion.group(null,""));
  NoticeExpansion.Conversation dm=new NoticeExpansion.Conversation(false);
  check(dm.line("+63","Hi").equals("Hi"));
  check(dm.line("+63","Are you free?").equals("Are you free?"));
  NoticeExpansion.Conversation group=new NoticeExpansion.Conversation(true);
  check(group.line("Ari","One").equals("Ari: One"));
  check(group.line("Ari","Two").equals("Two"));
  check(group.line("Bea","").isEmpty());
  check(group.line("Ari","Three").equals("Three"));
  check(group.line("Bea","Four").equals("Bea: Four"));
  check(group.line("Ari","Five").equals("Ari: Five"));
  check(!NoticeExpansion.exposesAdditionalText("Done", "Done"));
  check(!NoticeExpansion.exposesAdditionalText("One    line", "One\nline"));
  check(NoticeExpansion.exposesAdditionalText("Meet at…", "Meet at noon"));
  check(NoticeExpansion.exposesAdditionalText("Latest", "Earlier\nLatest"));
  check(!NoticeExpansion.exposesAdditionalText("Ari: Done", "Done"));
  check(NoticeExpansion.exposesAdditionalText("You have a new message", "Hi"));
  List<String> empty=Collections.emptyList();
  check(NoticeExpansion.body("Short", "Longer body", empty, empty).equals("Longer body"));
  check(NoticeExpansion.body("Plain text", "", empty, empty).equals("Plain text"));
  check(NoticeExpansion.body("2 emails", "", empty, Arrays.asList("First","Second")).equals("First\nSecond"));
  check(NoticeExpansion.body("Latest", "", Arrays.asList("A: Earlier","A: Latest"),empty).equals("A: Earlier\nA: Latest"));
  check(NoticeExpansion.body("", "", Arrays.asList("1","2","3","4","5","6","7","8","9"),empty).startsWith("2\n"));
  String large=String.join("",Collections.nCopies(5000,"x"));
  check(NoticeExpansion.body("", "", Arrays.asList(large,large),empty).length()<=NoticeExpansion.MAX);
  check(NoticeExpansion.plain("a😀z",2).equals("a"));
 }
 static void check(boolean ok){if(!ok)throw new AssertionError("Notification expansion text");}
}
