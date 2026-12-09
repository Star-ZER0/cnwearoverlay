package com.google.wear.input;

import java.util.Objects;

/** 可供应用和 SDK 回调签名加载的手势值对象。 */
public final class GestureEvent {
    public static final int ACTION_DISMISS = 2;
    public static final int ACTION_PRIMARY = 1;
    public static final int GESTURE_DOUBLE_PINCH = 1;
    public static final int GESTURE_UNKNOWN = -1;
    public static final int GESTURE_WRIST_TURN = 2;

    private final long eventTime;
    private final int gesture;
    private final int action;

    public GestureEvent(long eventTime, int gesture, int action) {
        this.eventTime = eventTime;
        this.gesture = gesture;
        this.action = action;
    }

    public int getAction() { return action; }

    public long getEventTime() { return eventTime; }

    public int getGesture() { return gesture; }

    public static String actionToString(int action) {
        switch (action) {
            case ACTION_PRIMARY: return "ACTION_PRIMARY";
            case ACTION_DISMISS: return "ACTION_DISMISS";
            default: return Integer.toString(action);
        }
    }

    public static String gestureToString(int gesture) {
        switch (gesture) {
            case GESTURE_DOUBLE_PINCH: return "GESTURE_DOUBLE_PINCH";
            case GESTURE_WRIST_TURN: return "GESTURE_WRIST_TURN";
            case GESTURE_UNKNOWN: return "GESTURE_UNKNOWN";
            default: return Integer.toString(gesture);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof GestureEvent)) return false;
        GestureEvent event = (GestureEvent) other;
        return eventTime == event.eventTime && gesture == event.gesture && action == event.action;
    }

    @Override
    public int hashCode() { return Objects.hash(eventTime, gesture, action); }

    @Override
    public String toString() {
        return "GestureEvent{" + eventTime + ", " + gestureToString(gesture) + ", " + actionToString(action) + "}";
    }
}
