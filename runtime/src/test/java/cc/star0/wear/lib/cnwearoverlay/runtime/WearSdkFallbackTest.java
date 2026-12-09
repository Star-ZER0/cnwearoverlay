package cc.star0.wear.lib.cnwearoverlay.runtime;

import static org.junit.Assert.*;

import android.icu.util.TimeZone;
import android.net.Uri;
import android.os.OutcomeReceiver;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PersistableBundle;
import com.google.wear.Sdk;
import com.google.wear.expression.ProtoLayoutDynamicFloat;
import com.google.wear.input.GestureEvent;
import com.google.wear.input.GestureInputManager;
import com.google.wear.modes.ModeManager;
import com.google.wear.services.ambient.AmbientManager;
import com.google.wear.services.ambient.AmbientOptions;
import com.google.wear.services.complications.ComplicationData;
import com.google.wear.services.complications.ComplicationsManager;
import com.google.wear.services.complications.PlainComplicationText;
import com.google.wear.services.complications.TimeFormatComplicationText;
import com.google.wear.services.media.MediaManager;
import com.google.wear.services.remoteinteractions.RemoteInteractionsManager;
import com.google.wear.services.tiles.TilesManager;
import com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Queue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** 使用真实 Android Parcel / ICU，覆盖缺失 SDK 后会被 AndroidX 直接调用的回退路径。 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
public class WearSdkFallbackTest {
    @Test
    public void missingSdkReportsNoGoogleCapabilities() {
        assertFalse(Sdk.hasApiFeature(Sdk.FEATURE_WEAR_GESTURE_DETECTION));
        assertFalse(Sdk.hasApiFeature(Sdk.FEATURE_WEAR_MATERIAL_3));
        assertFalse(Sdk.isApiVersionAtLeast(Sdk.VERSION_CODES.WEAR_TIRAMISU_1));
        assertEquals(0, Sdk.VERSION.RELEASE);
        assertEquals(0, Sdk.VERSION.WEAR_SDK_INT);
        assertFalse(Sdk.VERSION.isIncrementalRelease());
        assertTrue(Sdk.VERSION_CODES.WEAR_CINNAMON_BUN_0
                .compareTo(Sdk.VERSION_CODES.WEAR_TIRAMISU_1) > 0);
        assertNull(Sdk.getWearManager(String.class));
    }

    @Test
    public void directlyRequestedKnownManagersAreNonNull() {
        for (Class<?> manager : new Class<?>[] {AmbientManager.class, GestureInputManager.class,
                RemoteInteractionsManager.class, TilesManager.class, MediaManager.class,
                ModeManager.class, ComplicationsManager.class, WatchFacePushManager.class}) {
            assertTrue(manager.getName(), manager.isInstance(Sdk.getWearManager(null, manager)));
        }
    }

    @Test
    public void ambientControllerCanCompleteLifecycleWithoutGoogleServices() {
        AmbientManager manager = Sdk.getWearManager(AmbientManager.class);
        AmbientManager.Controller controller = manager.createController(null,
                AmbientOptions.makeActivityOptions(null, null, null, null));
        controller.setAmbientSupportLevel(AmbientOptions.AMBIENT_SUPPORT_TAKEOVER_DISPLAY);
        assertEquals(AmbientOptions.AMBIENT_SUPPORT_NONE, controller.getAmbientSupportLevel());
        assertFalse(controller.isAmbientSupportEnabled());
        assertFalse(controller.isComponentInAmbient());
        assertFalse(controller.isSystemInAmbient());
        controller.destroy();
        controller.destroy();
    }

    @Test
    public void unavailableStatusIsDeliveredOnCallerExecutor() {
        DeferredExecutor executor = new DeferredExecutor();
        AtomicInteger status = new AtomicInteger(-1);
        Sdk.getWearManager(RemoteInteractionsManager.class)
                .registerRemoteActivityHelperStatusListener(executor, status::set);
        assertEquals(-1, status.get());
        executor.drain();
        assertEquals(RemoteInteractionsManager.STATUS_UNAVAILABLE, status.get());
    }

    @Test
    public void unsupportedRemoteRequestTerminatesExactlyOnceWithFailure() {
        DeferredExecutor executor = new DeferredExecutor();
        RecordingReceiver<Void, Throwable> receiver = new RecordingReceiver<>();
        Sdk.getWearManager(RemoteInteractionsManager.class).startRemoteActivity(
                Uri.parse("https://example.com"), Collections.emptyList(), executor, receiver);
        assertEquals(0, receiver.calls);
        executor.drain();
        assertEquals(1, receiver.calls);
        assertTrue(receiver.error instanceof UnsupportedOperationException);
    }

    @Test
    public void absentTilesAndWatchFaceSlotsReturnEmptyResults() {
        RecordingReceiver<java.util.List<com.google.wear.services.tiles.TileInstance>, Exception> tiles =
                new RecordingReceiver<>();
        Sdk.getWearManager(TilesManager.class).getActiveTiles(Runnable::run, tiles);
        assertEquals(1, tiles.calls);
        assertTrue(tiles.result.isEmpty());
        RecordingReceiver<com.google.wear.services.watchfaces.watchfacepush.ListWatchFaceSlotsResponse,
                WatchFacePushManager.ListException> receiver = new RecordingReceiver<>();
        Sdk.getWearManager(WatchFacePushManager.class).listWatchFaceSlots(Runnable::run, receiver);
        assertEquals(1, receiver.calls);
        assertNull(receiver.error);
        assertEquals(0, receiver.result.getAvailableSlotCount());
        assertTrue(receiver.result.getInstalledWatchFaceSlots().isEmpty());
    }

    @Test
    public void unsupportedWatchFaceInstallUsesTypedFailure() {
        RecordingReceiver<com.google.wear.services.watchfaces.watchfacepush.WatchFaceSlot,
                WatchFacePushManager.AddException> receiver = new RecordingReceiver<>();
        Sdk.getWearManager(WatchFacePushManager.class).addWatchFace(null, "token", Runnable::run, receiver);
        assertEquals(1, receiver.calls);
        assertEquals(WatchFacePushManager.AddException.ADD_UNKNOWN_ERROR, receiver.error.getErrorCode());
    }

    @Test
    public void gesturesAndModesStayUnsupported() {
        GestureInputManager gestures = Sdk.getWearManager(GestureInputManager.class);
        assertEquals(0, gestures.getSupportedActions().length);
        assertFalse(gestures.isActionEnabled(GestureEvent.ACTION_PRIMARY));
        AtomicInteger events = new AtomicInteger();
        gestures.addEnabledActionsChangeListener(Runnable::run, actions -> {
            assertTrue(actions.isEmpty());
            events.incrementAndGet();
        });
        assertEquals(1, events.get());
        ModeManager modes = Sdk.getWearManager(ModeManager.class);
        modes.addModeSupportStatusListener(Runnable::run,
                (mode, support) -> assertEquals(ModeManager.MODE_SUPPORT_STATUS_NOT_SUPPORTED, support.intValue()));
        assertFalse(modes.getAmbientMode().isActive());
    }

    @Test
    public void complicationDataAndNestedValuesSurviveLocalParcel() {
        int[] colors = {0xff123456, 0xffabcdef};
        PersistableBundle extras = new PersistableBundle();
        extras.putString("source", "local");
        ComplicationData data = new ComplicationData.Builder(3)
                .setShortText(new PlainComplicationText("hello"))
                .setColorRamp(colors).setColorRampInterpolated(true)
                .setExtras(extras).setRangedDynamicValue(ProtoLayoutDynamicFloat.fromBytes(new byte[] {1, 2}))
                .setStartDateTimeMillis(100).setEndDateTimeMillis(200).build();
        colors[0] = 0;
        extras.putString("source", "changed");
        ComplicationData result = roundTrip(data, ComplicationData.CREATOR);
        assertEquals("hello", ((PlainComplicationText) result.getShortText()).getText().toString());
        assertEquals(0xff123456, result.getColorRamp()[0]);
        assertEquals("local", result.getExtras().getString("source"));
        assertEquals(data.getRangedDynamicValue(), result.getRangedDynamicValue());
        assertTrue(result.isActiveAtMillis(150));
        assertFalse(result.isActiveAtMillis(99));
        assertTrue(result.hasDynamicValues());
    }

    @Test
    public void timeFormattingUsesAndroidIcuWithoutStubLinkageErrors() {
        TimeFormatComplicationText text = new TimeFormatComplicationText.Builder()
                .setFormat("HH:mm").setTimeZone(TimeZone.getTimeZone("UTC")).build();
        assertEquals("00:00", text.getFormat().format(new java.util.Date(0)));
        assertTrue(text.returnsSameTextAt(0, 1000));
        assertEquals(text, roundTrip(text, TimeFormatComplicationText.CREATOR));
        assertEquals(Long.MAX_VALUE, text.getNextChangeTimeMillis(Long.MAX_VALUE));
    }

    private static <T extends Parcelable> T roundTrip(T input, Parcelable.Creator<T> creator) {
        Parcel parcel = Parcel.obtain();
        try {
            input.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            return creator.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
    }

    private static final class DeferredExecutor implements Executor {
        private final Queue<Runnable> tasks = new ArrayDeque<>();

        @Override
        public void execute(Runnable task) { tasks.add(task); }

        void drain() { while (!tasks.isEmpty()) tasks.remove().run(); }
    }

    private static final class RecordingReceiver<R, E extends Throwable> implements OutcomeReceiver<R, E> {
        int calls;
        R result;
        E error;

        @Override
        public void onResult(R value) { calls++; result = value; }

        @Override
        public void onError(E value) { calls++; error = value; }
    }
}
