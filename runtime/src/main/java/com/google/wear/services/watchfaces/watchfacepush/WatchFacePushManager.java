package com.google.wear.services.watchfaces.watchfacepush;

import android.os.OutcomeReceiver;
import android.os.ParcelFileDescriptor;
import java.util.concurrent.Executor;

/** 无 Google 表盘安装服务；操作通过指定 Executor 失败，不伪装安装成功。 */
public final class WatchFacePushManager {
    public WatchFacePushManager() {}

    public void addWatchFace(ParcelFileDescriptor file, String token, Executor executor,
            OutcomeReceiver<WatchFaceSlot, AddException> receiver) {
        executor.execute(() -> receiver.onError(new AddException(AddException.ADD_UNKNOWN_ERROR)));
    }

    public void updateWatchFace(String slot, ParcelFileDescriptor file, String token, Executor executor,
            OutcomeReceiver<WatchFaceSlot, UpdateException> receiver) {
        executor.execute(() -> receiver.onError(new UpdateException(UpdateException.UPDATE_UNKNOWN_ERROR)));
    }

    public void removeWatchFace(String slot, Executor executor, OutcomeReceiver<Void, RemoveException> receiver) {
        executor.execute(() -> receiver.onError(new RemoveException(RemoveException.REMOVE_UNKNOWN_ERROR)));
    }

    public void setWatchFaceAsActive(String slot, Executor executor, OutcomeReceiver<Void, SetActiveException> receiver) {
        executor.execute(() -> receiver.onError(new SetActiveException(SetActiveException.SET_ACTIVE_UNKNOWN_ERROR)));
    }

    public void isWatchFaceActive(String slot, Executor executor, OutcomeReceiver<Boolean, IsActiveException> receiver) {
        executor.execute(() -> receiver.onError(new IsActiveException(IsActiveException.IS_ACTIVE_UNKNOWN_ERROR)));
    }

    public void listWatchFaceSlots(Executor executor, OutcomeReceiver<ListWatchFaceSlotsResponse, ListException> receiver) {
        executor.execute(() -> receiver.onResult(new ListWatchFaceSlotsResponse()));
    }

    public static class AddException extends RuntimeException {
        public static final int ADD_UNKNOWN_ERROR = 1;
        public static final int ADD_SECURITY_ERROR = 2;
        public static final int ADD_INVALID_PACKAGE_NAME_ERROR = 3;
        public static final int ADD_INVALID_CONTENT_ERROR = 4;
        public static final int ADD_SLOT_LIMIT_REACHED_ERROR = 5;
        public static final int ADD_INVALID_VALIDATION_TOKEN_ERROR = 6;
        private final int errorCode;

        public AddException(int code) { super("Google Wear watch face push unavailable"); errorCode = code; }
        public AddException(Throwable cause) { super(cause); errorCode = ADD_UNKNOWN_ERROR; }
        public int getErrorCode() { return errorCode; }
    }

    public static class UpdateException extends RuntimeException {
        public static final int UPDATE_UNKNOWN_ERROR = 1;
        public static final int UPDATE_SECURITY_ERROR = 2;
        public static final int UPDATE_INVALID_PACKAGE_NAME_ERROR = 3;
        public static final int UPDATE_INVALID_CONTENT_ERROR = 4;
        public static final int UPDATE_INVALID_SLOT_ID_ERROR = 5;
        public static final int UPDATE_INVALID_VALIDATION_TOKEN_ERROR = 6;
        private final int errorCode;

        public UpdateException(int code) { super("Google Wear watch face push unavailable"); errorCode = code; }
        public UpdateException(Throwable cause) { super(cause); errorCode = UPDATE_UNKNOWN_ERROR; }
        public int getErrorCode() { return errorCode; }
    }

    public static class RemoveException extends RuntimeException {
        public static final int REMOVE_UNKNOWN_ERROR = 1;
        public static final int REMOVE_INVALID_SLOT_ID_ERROR = 2;
        private final int errorCode;

        public RemoveException(int code) { super("Google Wear watch face push unavailable"); errorCode = code; }
        public RemoveException(Throwable cause) { super(cause); errorCode = REMOVE_UNKNOWN_ERROR; }
        public int getErrorCode() { return errorCode; }
    }

    public static class SetActiveException extends RuntimeException {
        public static final int SET_ACTIVE_UNKNOWN_ERROR = 1;
        public static final int SET_ACTIVE_MAXIMUM_ATTEMPTS_REACHED_ERROR = 2;
        public static final int SET_ACTIVE_INVALID_SLOT_ID_ERROR = 3;
        private final int errorCode;

        public SetActiveException(int code) { super("Google Wear watch face push unavailable"); errorCode = code; }
        public SetActiveException(Throwable cause) { super(cause); errorCode = SET_ACTIVE_UNKNOWN_ERROR; }
        public int getErrorCode() { return errorCode; }
    }

    public static class IsActiveException extends RuntimeException {
        public static final int IS_ACTIVE_UNKNOWN_ERROR = 1;
        public static final int IS_ACTIVE_FORBIDDEN_ERROR = 2;
        private final int errorCode;

        public IsActiveException(int code) { super("Google Wear watch face push unavailable"); errorCode = code; }
        public IsActiveException(Throwable cause) { super(cause); errorCode = IS_ACTIVE_UNKNOWN_ERROR; }
        public int getErrorCode() { return errorCode; }
    }

    public static class ListException extends RuntimeException {
        public static final int LIST_UNKNOWN_ERROR = 1;
        private final int errorCode;

        public ListException(int code) { super("Google Wear watch face push unavailable"); errorCode = code; }
        public ListException(Throwable cause) { super(cause); errorCode = LIST_UNKNOWN_ERROR; }
        public int getErrorCode() { return errorCode; }
    }

    public static final class ReceiverConnectionException extends RuntimeException {
        private ReceiverConnectionException() {}
    }
}
