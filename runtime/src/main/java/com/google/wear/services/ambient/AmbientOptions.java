package com.google.wear.services.ambient;

import android.app.Activity;
import android.content.ComponentName;

/** 仅用于维持调用签名；回退对象不持有 Activity 或监听器，避免延长其生命周期。 */
public final class AmbientOptions {
    public static final int AMBIENT_SUPPORT_AUTORESUME_ONLY = 1;
    public static final int AMBIENT_SUPPORT_NONE = 0;
    public static final int AMBIENT_SUPPORT_TAKEOVER_DISPLAY = 2;

    private AmbientOptions() {}

    public static AmbientOptions makeActivityOptions(Activity activity,
            AmbientComponentState.ActivityStateRegistry registry,
            AmbientManager.AmbientComponentListener listener,
            AmbientManager.AmbientTransitionListener transitionListener) {
        return new AmbientOptions();
    }

    public static AmbientOptions makeWatchFaceOptions(ComponentName component,
            AmbientComponentState.WatchFaceStateRegistry registry,
            AmbientManager.AmbientComponentListener listener,
            AmbientManager.AmbientTransitionListener transitionListener) {
        return new AmbientOptions();
    }
}
