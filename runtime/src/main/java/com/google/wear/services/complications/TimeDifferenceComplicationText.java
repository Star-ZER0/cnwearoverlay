package com.google.wear.services.complications;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/** 保存时间差参数；不调度系统刷新。 */
public final class TimeDifferenceComplicationText implements TimeDependentText, Parcelable {
    public static final int STYLE_STOPWATCH = 1;
    public static final int STYLE_SHORT_SINGLE_UNIT = 2;
    public static final int STYLE_SHORT_DUAL_UNIT = 3;
    public static final int STYLE_WORDS_SINGLE_UNIT = 4;
    public static final int STYLE_SHORT_WORDS_SINGLE_UNIT = 5;
    public static final Parcelable.Creator<TimeDifferenceComplicationText> CREATOR = new Parcelable.Creator<>() {
        public TimeDifferenceComplicationText createFromParcel(Parcel source) {
            return new Builder(source.readLong(), source.readLong()).setStyle(source.readInt())
                    .setShowNowText(source.readInt() != 0).setSurroundingText(source.readString())
                    .setMinimumUnit(TimeUnit.valueOf(source.readString())).build();
        }
        public TimeDifferenceComplicationText[] newArray(int size) { return new TimeDifferenceComplicationText[size]; }
    };
    private final long start;
    private final long end;
    private final int style;
    private final boolean showNow;
    private final String surroundingText;
    private final TimeUnit minimumUnit;

    private TimeDifferenceComplicationText(Builder builder) {
        start = builder.start;
        end = builder.end;
        style = builder.style;
        showNow = builder.showNow;
        surroundingText = builder.surroundingText == null ? "" : builder.surroundingText.toString();
        minimumUnit = builder.minimumUnit;
    }

    public long getReferencePeriodStartMillis() { return start; }
    public long getReferencePeriodEndMillis() { return end; }
    public int getStyle() { return style; }
    public boolean isShowNowText() { return showNow; }
    public CharSequence getSurroundingText() { return surroundingText; }
    public TimeUnit getMinimumUnit() { return minimumUnit; }
    public long getPrecisionMillis() { return Math.max(1000L, minimumUnit.toMillis(1)); }

    @Override
    public long getNextChangeTimeMillis(long afterTimeMillis) {
        // 保守地按最小单位刷新，同时不能跨过参考区间边界。
        long precision = getPrecisionMillis();
        long next = afterTimeMillis > Long.MAX_VALUE - precision ? Long.MAX_VALUE : afterTimeMillis + precision;
        if (start > afterTimeMillis) next = Math.min(next, start);
        if (end > afterTimeMillis) next = Math.min(next, end);
        return next;
    }

    @Override
    public boolean returnsSameTextAt(long firstTimeMillis, long secondTimeMillis) {
        // 不依赖设备语言的格式化细节，只承诺完全相同的时刻及参考区间内的等价。
        return firstTimeMillis == secondTimeMillis
                || (firstTimeMillis >= start && firstTimeMillis <= end
                && secondTimeMillis >= start && secondTimeMillis <= end);
    }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeLong(start);
        dest.writeLong(end);
        dest.writeInt(style);
        dest.writeInt(showNow ? 1 : 0);
        dest.writeString(surroundingText);
        dest.writeString(minimumUnit.name());
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof TimeDifferenceComplicationText)) return false;
        TimeDifferenceComplicationText text = (TimeDifferenceComplicationText) other;
        return start == text.start && end == text.end && style == text.style && showNow == text.showNow
                && surroundingText.equals(text.surroundingText) && minimumUnit == text.minimumUnit;
    }

    @Override
    public int hashCode() { return Objects.hash(start, end, style, showNow, surroundingText, minimumUnit); }

    @Override
    public String toString() { return "TimeDifferenceComplicationText{" + start + ", " + end + "}"; }

    public static final class Builder {
        private long start;
        private long end = Long.MAX_VALUE;
        private int style = STYLE_SHORT_SINGLE_UNIT;
        private boolean showNow = true;
        private CharSequence surroundingText = "";
        private TimeUnit minimumUnit = TimeUnit.SECONDS;

        public Builder() {}
        public Builder(long start, long end) { this.start = start; this.end = end; }
        public Builder setReferencePeriodStartMillis(long start) { this.start = start; return this; }
        public Builder setReferencePeriodEndMillis(long end) { this.end = end; return this; }
        public Builder setStyle(int style) { this.style = style; return this; }
        public Builder setShowNowText(boolean showNow) { this.showNow = showNow; return this; }
        public Builder setSurroundingText(CharSequence text) { surroundingText = text; return this; }
        public Builder setMinimumUnit(TimeUnit unit) { minimumUnit = Objects.requireNonNull(unit); return this; }
        public TimeDifferenceComplicationText build() { return new TimeDifferenceComplicationText(this); }
    }
}
