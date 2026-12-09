package com.google.wear.services.media;

/** 没有 Google 媒体服务时状态未知，不启动不存在的设置 Activity。 */
public final class MediaManager {
    public static final String ACTION_REMOTE_MEDIA_ACTIVITY = "com.google.wear.services.media.action.REMOTE_MEDIA_ACTIVITY";
    public static final int MEDIA_AUTO_LAUNCH_STATE_DISABLED = 1;
    public static final int MEDIA_AUTO_LAUNCH_STATE_ENABLED = 2;
    public static final int MEDIA_AUTO_LAUNCH_STATE_UNKNOWN = 0;

    public MediaManager() {}

    public int getMediaAutoLaunchState() { return MEDIA_AUTO_LAUNCH_STATE_UNKNOWN; }

    public boolean showMediaAutoLaunchSettings() { return false; }
}
