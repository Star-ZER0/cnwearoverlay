package com.google.wear.services.complications;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.graphics.drawable.Icon;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PersistableBundle;
import com.google.wear.expression.ProtoLayoutDynamicFloat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 本地数据容器，保留 SDK 的 Builder / getter 契约。不会向 Google 或厂商服务发送数据。
 * Parcel 只保证本实现之间往返，不冒充 Google 的私有 IPC 格式。
 */
public final class ComplicationData implements Parcelable {
    public static final int IMAGE_STYLE_PHOTO = 1;
    public static final int IMAGE_STYLE_ICON = 2;
    public static final Parcelable.Creator<ComplicationData> CREATOR = new Parcelable.Creator<>() {
        @SuppressWarnings("unchecked")
        public ComplicationData createFromParcel(Parcel source) {
            int type = source.readInt();
            Map<String, Object> values = source.readHashMap(ComplicationData.class.getClassLoader());
            return new Builder(type, values == null ? Collections.emptyMap() : values).build();
        }
        public ComplicationData[] newArray(int size) { return new ComplicationData[size]; }
    };
    private final int type;
    private final Map<String, Object> values;

    private ComplicationData(Builder builder) {
        type = builder.type;
        values = copyValues(builder.values);
    }

    private static Map<String, Object> copyValues(Map<String, Object> input) {
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, Object> entry : input.entrySet()) result.put(entry.getKey(), copyValue(entry.getValue()));
        return result;
    }

    private static Object copyValue(Object value) {
        if (value instanceof int[]) return ((int[]) value).clone();
        if (value instanceof float[]) return ((float[]) value).clone();
        if (value instanceof PersistableBundle) return new PersistableBundle((PersistableBundle) value);
        if (value instanceof Collection<?>) return new ArrayList<>((Collection<?>) value);
        return value;
    }

    private int integer(String key, int fallback) {
        Object value = values.get(key);
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    private long longValue(String key, long fallback) {
        Object value = values.get(key);
        return value instanceof Number ? ((Number) value).longValue() : fallback;
    }

    private float floating(String key) {
        Object value = values.get(key);
        return value instanceof Number ? ((Number) value).floatValue() : 0f;
    }

    public int getType() { return type; }
    public Icon getBurnInProtectionIcon() { return (Icon) values.get("burnInProtectionIcon"); }
    public Icon getBurnInProtectionSmallImage() { return (Icon) values.get("burnInProtectionSmallImage"); }
    public int[] getColorRamp() { return (int[]) copyValue(values.get("colorRamp")); }
    public ComplicationText getContentDescription() { return (ComplicationText) values.get("contentDescription"); }
    public ComponentName getDataSource() { return (ComponentName) values.get("dataSource"); }
    public int getDisplayPolicy() { return integer("displayPolicy", 0); }
    public int getElementBackgroundColor() { return integer("elementBackgroundColor", 0); }
    public int[] getElementColors() { return (int[]) copyValue(values.get("elementColors")); }
    public float[] getElementWeights() { return (float[]) copyValue(values.get("elementWeights")); }
    public long getEndDateTimeMillis() { return longValue("endDateTimeMillis", Long.MAX_VALUE); }
    public PersistableBundle getExtras() {
        PersistableBundle extras = (PersistableBundle) values.get("extras");
        return extras == null ? new PersistableBundle() : new PersistableBundle(extras);
    }
    public Icon getIcon() { return (Icon) values.get("icon"); }
    public ComplicationData getInvalidatedData() { return (ComplicationData) values.get("invalidatedData"); }
    public Icon getLargeImage() { return (Icon) values.get("largeImage"); }
    public ComplicationText getLongText() { return (ComplicationText) values.get("longText"); }
    public ComplicationText getLongTitle() { return (ComplicationText) values.get("longTitle"); }
    public int getPersistencePolicy() { return integer("persistencePolicy", 0); }
    public ComplicationData getPlaceholder() { return (ComplicationData) values.get("placeholder"); }
    public ProtoLayoutDynamicFloat getRangedDynamicValue() { return (ProtoLayoutDynamicFloat) values.get("rangedDynamicValue"); }
    public float getRangedMaxValue() { return floating("rangedMaxValue"); }
    public float getRangedMinValue() { return floating("rangedMinValue"); }
    public float getRangedValue() { return floating("rangedValue"); }
    public int getRangedValueType() { return integer("rangedValueType", 0); }
    public ComplicationText getShortText() { return (ComplicationText) values.get("shortText"); }
    public ComplicationText getShortTitle() { return (ComplicationText) values.get("shortTitle"); }
    public Icon getSmallImage() { return (Icon) values.get("smallImage"); }
    public int getSmallImageStyle() { return integer("smallImageStyle", IMAGE_STYLE_PHOTO); }
    public long getStartDateTimeMillis() { return longValue("startDateTimeMillis", 0L); }
    public PendingIntent getTapAction() { return (PendingIntent) values.get("tapAction"); }
    public float getTargetValue() { return floating("targetValue"); }
    public long getTimelineEndEpochSecond() { return longValue("timelineEndEpochSecond", Long.MAX_VALUE); }
    @SuppressWarnings("unchecked")
    public List<ComplicationData> getTimelineEntries() {
        List<ComplicationData> entries = (List<ComplicationData>) values.get("timelineEntries");
        return entries == null ? Collections.emptyList() : Collections.unmodifiableList(entries);
    }
    public long getTimelineStartEpochSecond() { return longValue("timelineStartEpochSecond", 0L); }
    public boolean hasBurnInProtectionIcon() { return values.containsKey("burnInProtectionIcon"); }
    public boolean hasBurnInProtectionSmallImage() { return values.containsKey("burnInProtectionSmallImage"); }
    public boolean hasColorRamp() { return values.containsKey("colorRamp"); }
    public boolean hasContentDescription() { return values.containsKey("contentDescription"); }
    public boolean hasElementBackgroundColor() { return values.containsKey("elementBackgroundColor"); }
    public boolean hasElementColors() { return values.containsKey("elementColors"); }
    public boolean hasElementWeights() { return values.containsKey("elementWeights"); }
    public boolean hasExtras() { return values.containsKey("extras"); }
    public boolean hasIcon() { return values.containsKey("icon"); }
    public boolean hasInvalidatedData() { return values.containsKey("invalidatedData"); }
    public boolean hasIsColorRampInterpolated() { return values.containsKey("colorRampInterpolated"); }
    public boolean hasLargeImage() { return values.containsKey("largeImage"); }
    public boolean hasLongText() { return values.containsKey("longText"); }
    public boolean hasLongTitle() { return values.containsKey("longTitle"); }
    public boolean hasPlaceholder() { return values.containsKey("placeholder"); }
    public boolean hasRangedDynamicValue() { return values.containsKey("rangedDynamicValue"); }
    public boolean hasRangedMaxValue() { return values.containsKey("rangedMaxValue"); }
    public boolean hasRangedMinValue() { return values.containsKey("rangedMinValue"); }
    public boolean hasRangedValue() { return values.containsKey("rangedValue"); }
    public boolean hasRangedValueType() { return values.containsKey("rangedValueType"); }
    public boolean hasShortText() { return values.containsKey("shortText"); }
    public boolean hasShortTitle() { return values.containsKey("shortTitle"); }
    public boolean hasSmallImage() { return values.containsKey("smallImage"); }
    public boolean hasTapAction() { return values.containsKey("tapAction"); }
    public boolean hasTargetValue() { return values.containsKey("targetValue"); }
    public boolean hasTimelineEntries() { return values.containsKey("timelineEntries"); }
    public boolean isColorRampInterpolated() { return Boolean.TRUE.equals(values.get("colorRampInterpolated")); }
    public boolean isTapActionLostDueToSerialization() { return Boolean.TRUE.equals(values.get("tapActionLostDueToSerialization")); }
    public boolean isActiveAtMillis(long time) { return time >= getStartDateTimeMillis() && time <= getEndDateTimeMillis(); }

    public boolean hasDynamicValues() {
        for (Object value : values.values()) {
            if (value instanceof ProtoLayoutDynamicFloat || value instanceof DynamicComplicationText) return true;
        }
        return false;
    }

    public boolean isTimeDependent() {
        if (hasTimelineEntries()) return true;
        for (Object value : values.values()) if (value instanceof TimeDependentText) return true;
        return false;
    }

    public void clearTimelineEndEpochSecond() { values.remove("timelineEndEpochSecond"); }
    public void clearTimelineStartEpochSecond() { values.remove("timelineStartEpochSecond"); }
    public void stripExtras() { values.remove("extras"); }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel dest, int flags) { dest.writeInt(type); dest.writeMap(values); }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof ComplicationData)) return false;
        ComplicationData data = (ComplicationData) other;
        if (type != data.type || !values.keySet().equals(data.values.keySet())) return false;
        for (String key : values.keySet()) if (!Objects.deepEquals(values.get(key), data.values.get(key))) return false;
        return true;
    }

    @Override
    public int hashCode() {
        int result = type;
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            result += entry.getKey().hashCode() ^ Arrays.deepHashCode(new Object[] {entry.getValue()});
        }
        return result;
    }

    @Override
    public String toString() { return "ComplicationData{type=" + type + ", fields=" + values.keySet() + "}"; }

    public static final class Builder {
        private final int type;
        private final Map<String, Object> values;

        public Builder(int type) { this(type, Collections.emptyMap()); }
        public Builder(int type, Map<String, Object> fields) { this.type = type; values = copyValues(fields); }
        public Builder(ComplicationData data) { this(data.type, data.values); }
        public ComplicationData build() { return new ComplicationData(this); }

        private Builder set(String key, Object value) {
            if (value == null) values.remove(key); else values.put(key, copyValue(value));
            return this;
        }
        public Builder clearColorRampInterpolated() { return set("colorRampInterpolated", null); }
        public Builder clearEndDateTime() { return set("endDateTimeMillis", null); }
        public Builder clearRangedMaxValue() { return set("rangedMaxValue", null); }
        public Builder clearRangedMinValue() { return set("rangedMinValue", null); }
        public Builder clearRangedValue() { return set("rangedValue", null); }
        public Builder clearStartDateTime() { return set("startDateTimeMillis", null); }
        public Builder clearTargetValue() { return set("targetValue", null); }
        public Builder setBurnInProtectionIcon(Icon value) { return set("burnInProtectionIcon", value); }
        public Builder setBurnInProtectionSmallImage(Icon value) { return set("burnInProtectionSmallImage", value); }
        public Builder setColorRamp(int[] value) { return set("colorRamp", value); }
        public Builder setColorRampInterpolated(boolean value) { return set("colorRampInterpolated", value); }
        public Builder setContentDescription(ComplicationText value) { return set("contentDescription", value); }
        public Builder setDataSource(ComponentName value) { return set("dataSource", value); }
        public Builder setDisplayPolicy(int value) { return set("displayPolicy", value); }
        public Builder setElementBackgroundColor(int value) { return set("elementBackgroundColor", value); }
        public Builder setElementColors(int[] value) { return set("elementColors", value); }
        public Builder setElementWeights(float[] value) { return set("elementWeights", value); }
        public Builder setEndDateTimeMillis(long value) { return set("endDateTimeMillis", value); }
        public Builder setExtras(PersistableBundle value) { return set("extras", value); }
        public Builder setIcon(Icon value) { return set("icon", value); }
        public Builder setInvalidatedData(ComplicationData value) { return set("invalidatedData", value); }
        public Builder setLargeImage(Icon value) { return set("largeImage", value); }
        public Builder setLongText(ComplicationText value) { return set("longText", value); }
        public Builder setLongTitle(ComplicationText value) { return set("longTitle", value); }
        public Builder setPersistencePolicy(int value) { return set("persistencePolicy", value); }
        public Builder setPlaceholder(ComplicationData value) { return set("placeholder", value); }
        public Builder setRangedDynamicValue(ProtoLayoutDynamicFloat value) { return set("rangedDynamicValue", value); }
        public Builder setRangedMaxValue(float value) { return set("rangedMaxValue", value); }
        public Builder setRangedMinValue(float value) { return set("rangedMinValue", value); }
        public Builder setRangedValue(float value) { return set("rangedValue", value); }
        public Builder setRangedValueType(int value) { return set("rangedValueType", value); }
        public Builder setShortText(ComplicationText value) { return set("shortText", value); }
        public Builder setShortTitle(ComplicationText value) { return set("shortTitle", value); }
        public Builder setSmallImage(Icon value) { return set("smallImage", value); }
        public Builder setSmallImageStyle(int value) { return set("smallImageStyle", value); }
        public Builder setStartDateTimeMillis(long value) { return set("startDateTimeMillis", value); }
        public Builder setTapAction(PendingIntent value) { return set("tapAction", value); }
        public Builder setTapActionLostDueToSerialization(boolean value) { return set("tapActionLostDueToSerialization", value); }
        public Builder setTargetValue(float value) { return set("targetValue", value); }
        public Builder setTimelineEndEpochSecond(long value) { return set("timelineEndEpochSecond", value); }
        public Builder setTimelineEntries(Collection<ComplicationData> value) { return set("timelineEntries", value); }
        public Builder setTimelineStartEpochSecond(long value) { return set("timelineStartEpochSecond", value); }
    }
}
