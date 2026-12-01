package app.nowplaying;

import android.content.ComponentName;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;

import java.util.ArrayList;
import java.util.List;

/** Tracks the system media sessions and keeps {@link #playing} pointing at the one that is playing.
 *  Being a notification listener is just what Android requires to read sessions of other apps. */
public class Listener extends NotificationListenerService {

    /** The session currently playing, or null. Read by Overlay on the main thread. */
    static MediaController playing;

    final Handler main = new Handler(Looper.getMainLooper());
    final List<MediaController> watched = new ArrayList<>();
    MediaSessionManager msm;

    final MediaSessionManager.OnActiveSessionsChangedListener onSessions = this::watch;

    final MediaController.Callback onChange = new MediaController.Callback() {
        @Override public void onPlaybackStateChanged(PlaybackState s) { pick(); }
        @Override public void onMetadataChanged(MediaMetadata m) { pick(); }
        @Override public void onSessionDestroyed() { pick(); }
    };

    @Override
    public void onListenerConnected() {
        msm = getSystemService(MediaSessionManager.class);
        ComponentName me = new ComponentName(this, Listener.class);
        msm.addOnActiveSessionsChangedListener(onSessions, me, main);
        watch(msm.getActiveSessions(me));
    }

    @Override
    public void onListenerDisconnected() {
        if (msm != null) msm.removeOnActiveSessionsChangedListener(onSessions);
        watch(null);
    }

    void watch(List<MediaController> sessions) {
        for (MediaController c : watched) c.unregisterCallback(onChange);
        watched.clear();
        if (sessions != null) for (MediaController c : sessions) {
            c.registerCallback(onChange, main);
            watched.add(c);
        }
        pick();
    }

    void pick() {
        MediaController now = null;
        for (MediaController c : watched) {
            PlaybackState s = c.getPlaybackState();
            if (s != null && s.getState() == PlaybackState.STATE_PLAYING && c.getMetadata() != null) { now = c; break; }
        }
        playing = now;
        Overlay.refreshNow();
    }
}
