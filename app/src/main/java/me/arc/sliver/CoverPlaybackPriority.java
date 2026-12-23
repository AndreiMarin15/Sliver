package me.arc.sliver;

import java.util.Iterator;
import java.util.List;
import me.arc.sliver.CoverNowBar;
import me.arc.sliver.WidgetLiveMedia;

final class CoverPlaybackPriority {
    static String select(List<WidgetLiveMedia.Snapshot> list, List<WidgetLiveMedia.Snapshot> list2, CoverNowBar.Dismissed dismissed, String str) {
        boolean z;
        for (WidgetLiveMedia.Snapshot snapshot : list2) {
            if (snapshot.playing && !dismissed.has(snapshot.runKey())) {
                Iterator<WidgetLiveMedia.Snapshot> it = list.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        z = false;
                        break;
                    }
                    WidgetLiveMedia.Snapshot next = it.next();
                    if (next.playing && next.playbackRun == snapshot.playbackRun && next.key.equals(snapshot.key)) {
                        z = true;
                        break;
                    }
                }
                if (!z) {
                    return "media:" + snapshot.key;
                }
            }
        }
        return str;
    }

    private CoverPlaybackPriority() {
    }
}
