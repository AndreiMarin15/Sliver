package me.arc.sliver;

import me.arc.sliver.appearance.ScrubPalette;
import me.arc.sliver.clock.BatteryDisplay;
import me.arc.sliver.clock.CoverClockStyle;
import me.arc.sliver.widget.WidgetStatus;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

/** Render the chosen cover face without the A–Z header's unrelated controls. */
final class GridClockFace {
 private GridClockFace(){}
 static View create(Context c,ScrubPalette palette,boolean sample){
  int style=CoverClockStyle.valid(c.getSharedPreferences("sliver",Context.MODE_PRIVATE).getInt(CoverWidget.CLOCK_SKIN,0));
  try{
   View inflated=LayoutInflater.from(c).inflate(CoverClockStyle.layout(style),null);
   LinearLayout content=inflated.findViewById(R.id.widget_cover_content);
   View face=content.getChildAt(0);content.removeView(face);
   for(int id:new int[]{R.id.widget_search,R.id.widget_list_scrub,R.id.widget_agenda,
      R.id.widget_battery,R.id.widget_battery_inline,R.id.widget_split_battery_gap,
      R.id.widget_quick_capture,R.id.widget_quick_tool}){
    View part=face.findViewById(id);if(part!=null)part.setVisibility(View.GONE);
   }
   tint(face,R.id.widget_clock,palette.clock);tint(face,R.id.widget_date,palette.accent);
   for(int id:CoverClockStyle.tintExtras(style))tint(face,id,palette.clock);
   DynamicClockDetails.preview(c,face,style,true,palette.accent,palette.light,null,-1);
   bindBattery(c,face,style,palette,sample);
   if(sample)freeze(face);
   return face;
  }catch(RuntimeException unavailable){
   TextClock time=new TextClock(c);time.setTextColor(palette.clock);time.setTextSize(30);
   time.setFormat12Hour("h:mm");time.setFormat24Hour("HH:mm");if(sample)freeze(time);
   return time;
  }
 }
 private static void bindBattery(Context c,View face,int style,ScrubPalette palette,boolean sample){
  boolean enabled=CoverWidget.batteryMode(c)!=2;
  boolean inline=enabled&&CoverWidget.inlineBattery(c,true,CoverClockStyle.layout(style));
  View gap=face.findViewById(R.id.widget_split_battery_gap);
  if(gap!=null){
   gap.setVisibility(inline?View.VISIBLE:View.GONE);
   View date=face.findViewById(R.id.widget_date);
   if(!inline&&date!=null&&date.getParent() instanceof LinearLayout){
    LinearLayout strip=(LinearLayout)date.getParent();
    int dateAt=strip.indexOfChild(date);
    // Split's original spacer flexes to the edges when there are three metrics.
    // With two, keep time and date together instead of leaving a battery-sized void.
    if(dateAt>0){
     View spacer=strip.getChildAt(dateAt-1);
     if(spacer.getLayoutParams() instanceof LinearLayout.LayoutParams
       &&((LinearLayout.LayoutParams)spacer.getLayoutParams()).weight>0)spacer.setVisibility(View.GONE);
    }
    LinearLayout.LayoutParams dateParams=(LinearLayout.LayoutParams)date.getLayoutParams();
    dateParams.setMarginStart(Math.round(10*c.getResources().getDisplayMetrics().density));
    date.setLayoutParams(dateParams);strip.setGravity(Gravity.CENTER);
   }
  }
  if(!enabled)return;
  View target=face.findViewById(inline?R.id.widget_battery_inline:R.id.widget_battery);
  if(!(target instanceof TextView))return;
  TextView battery=(TextView)target;
  battery.setVisibility(View.VISIBLE);battery.setTextColor(palette.accent);
  if(sample){battery.setText("84%");battery.setContentDescription("Sample battery, 84 percent");}
  else{
   updateBattery(c,face);
   battery.setOnClickListener(v->updateBattery(c,face));
  }
 }
 static void updateBattery(Context c,View face){
  for(int id:new int[]{R.id.widget_battery_inline,R.id.widget_battery}){
   View target=face.findViewById(id);
   if(!(target instanceof TextView)||target.getVisibility()!=View.VISIBLE)continue;
   BatteryDisplay charge=WidgetStatus.battery(c);boolean details=WidgetStatus.batteryDetails(c);
   ((TextView)target).setText(id==R.id.widget_battery_inline?charge.inlineText():charge.text(details));
   target.setContentDescription(charge.description(details));
   break;
  }
 }
 private static void tint(View root,int id,int color){
  View part=root.findViewById(id);if(part instanceof TextView)((TextView)part).setTextColor(color);
 }
 private static void freeze(View view){
  if(view instanceof TextClock){
   TextClock clock=(TextClock)view;
   java.util.Calendar sample=new java.util.GregorianCalendar(2025,11,14,9,41);
   CharSequence format=clock.getFormat12Hour();
   if(format!=null){
    String text=android.text.format.DateFormat.format(format,sample).toString().replace("'","''");
    clock.setFormat12Hour("'"+text+"'");clock.setFormat24Hour("'"+text+"'");
   }
  }else if(view instanceof ViewGroup){
   ViewGroup group=(ViewGroup)view;
   for(int i=0;i<group.getChildCount();i++)freeze(group.getChildAt(i));
  }
 }
}
