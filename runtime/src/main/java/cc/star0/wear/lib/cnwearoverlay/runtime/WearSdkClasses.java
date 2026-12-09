package cc.star0.wear.lib.cnwearoverlay.runtime;

/**
 * Android 37 的 optional/wear-sdk.jar 公开类清单（含嵌套类型）。
 * 基类型排在派生类型之前；发现首个缺失类便停止探测，避免提前解析其依赖类。
 * 这里只检查应用可见性，不参与 boot 平台识别，也不触发任何静态初始化。
 */
public final class WearSdkClasses {
    private static final String[] NAMES = {
        "com.google.wear.R",
        "com.google.wear.Manifest",
        "com.google.wear.Manifest$permission",
        "com.google.wear.WearApiVersion",
        "com.google.wear.Sdk",
        "com.google.wear.Sdk$VERSION",
        "com.google.wear.Sdk$VERSION_CODES",
        "com.google.wear.input.WearHapticFeedbackConstants",
        "com.google.wear.input.GestureEvent",
        "com.google.wear.input.ForegroundGestureSubscriptionParams",
        "com.google.wear.input.ForegroundGestureSubscriptionParams$Builder",
        "com.google.wear.input.GestureInputManager",
        "com.google.wear.services.ambient.AmbientComponentState",
        "com.google.wear.services.ambient.AmbientComponentState$ActivityStateRegistry",
        "com.google.wear.services.ambient.AmbientComponentState$WatchFaceStateRegistry",
        "com.google.wear.services.ambient.AmbientManager",
        "com.google.wear.services.ambient.AmbientManager$AmbientComponentListener",
        "com.google.wear.services.ambient.AmbientManager$AmbientTransitionListener",
        "com.google.wear.services.ambient.AmbientManager$AmbientTransitionFinishedNotifier",
        "com.google.wear.services.ambient.AmbientManager$ConfigurationDetails",
        "com.google.wear.services.ambient.AmbientManager$TransitionDetails",
        "com.google.wear.services.ambient.AmbientManager$Controller",
        "com.google.wear.services.ambient.AmbientOptions",
        "com.google.wear.services.remoteinteractions.RemoteInteractionsManager",
        "com.google.wear.services.tiles.TilesManager",
        "com.google.wear.services.tiles.TileInstance",
        "com.google.wear.services.tiles.TileProvider",
        "com.google.wear.services.media.MediaManager",
        "com.google.wear.services.watchfaces.WatchFaceId",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager$AddException",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager$UpdateException",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager$RemoveException",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager$SetActiveException",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager$IsActiveException",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager$ListException",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager$ReceiverConnectionException",
        "com.google.wear.services.watchfaces.watchfacepush.WatchFaceSlot",
        "com.google.wear.services.watchfaces.watchfacepush.ListWatchFaceSlotsResponse",
        "com.google.wear.expression.ProtoLayoutDynamicFloat",
        "com.google.wear.expression.ProtoLayoutDynamicString",
        "com.google.wear.services.complications.ComplicationText",
        "com.google.wear.services.complications.TimeDependentText",
        "com.google.wear.services.complications.PlainComplicationText",
        "com.google.wear.services.complications.DynamicComplicationText",
        "com.google.wear.services.complications.TimeFormatComplicationText",
        "com.google.wear.services.complications.TimeFormatComplicationText$Builder",
        "com.google.wear.services.complications.TimeDifferenceComplicationText",
        "com.google.wear.services.complications.TimeDifferenceComplicationText$Builder",
        "com.google.wear.services.complications.ComplicationData",
        "com.google.wear.services.complications.ComplicationData$Builder",
        "com.google.wear.services.complications.ComplicationSlotConfig",
        "com.google.wear.services.complications.ComplicationSlotConfig$Builder",
        "com.google.wear.services.complications.ActiveComplicationConfig",
        "com.google.wear.services.complications.TargetWatchFaceSafety",
        "com.google.wear.services.complications.ComplicationsManager",
        "com.google.wear.modes.ModeManager",
        "com.google.wear.modes.AmbientMode",
        "com.google.wear.modes.BatterySaverMode",
        "com.google.wear.modes.BedtimeMode",
        "com.google.wear.modes.DoNotDisturbMode",
        "com.google.wear.modes.DowntimeMode",
        "com.google.wear.modes.SchoolMode",
        "com.google.wear.modes.TheaterMode",
        "com.google.wear.modes.TiltToWake",
        "com.google.wear.modes.TouchLockMode",
        "com.google.wear.settings.WearSettings"
    };

    private WearSdkClasses() {}

    public static String[] names() { return NAMES.clone(); }

    public static boolean isComplete(ClassLoader loader) {
        try {
            verify(loader);
            return true;
        } catch (ClassNotFoundException | LinkageError missing) {
            return false;
        }
    }

    public static void verify(ClassLoader loader) throws ClassNotFoundException {
        for (String name : NAMES) Class.forName(name, false, loader);
    }
}
