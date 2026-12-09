package com.google.wear.services.complications;

import android.icu.text.SimpleDateFormat;
import android.icu.util.TimeZone;
import android.os.Parcel;
import android.os.Parcelable;
import java.util.Objects;

/** 保存格式参数；只提供本地文本计算，不连接表盘服务。 */
public final class TimeFormatComplicationText implements TimeDependentText, Parcelable {
    public static final int STYLE_DEFAULT = 1;
    public static final int STYLE_UPPER_CASE = 2;
    public static final int STYLE_LOWER_CASE = 3;
    public static final Parcelable.Creator<TimeFormatComplicationText> CREATOR = new Parcelable.Creator<>() {
        public TimeFormatComplicationText createFromParcel(Parcel source) {
            return new TimeFormatComplicationText(source.readString(), source.readString(),
                    source.readInt(), TimeZone.getTimeZone(source.readString()));
        }
        public TimeFormatComplicationText[] newArray(int size) { return new TimeFormatComplicationText[size]; }
    };
    private final String surroundingText;
    private final String format;
    private final int style;
    private final TimeZone timeZone;

    public TimeFormatComplicationText(CharSequence surroundingText, String format, int style, TimeZone timeZone) {
        this.surroundingText = surroundingText == null ? "" : surroundingText.toString();
        this.format = Objects.requireNonNull(format);
        this.style = style;
        this.timeZone = (TimeZone) (timeZone == null ? TimeZone.getDefault() : timeZone).clone();
    }

    public SimpleDateFormat getFormat() {
        SimpleDateFormat result = new SimpleDateFormat(format);
        result.setTimeZone(timeZone);
        return result;
    }

    public String getFormatString() { return format; }
    public int getStyle() { return style; }
    public CharSequence getSurroundingText() { return surroundingText; }
    public TimeZone getTimeZone() { return (TimeZone) timeZone.clone(); }

    // 保守地每秒失效，避免把引号内的日期模式误当成时间字段而漏刷新。
    public long getPrecisionMillis() { return 1000L; }

    @Override
    public long getNextChangeTimeMillis(long afterTimeMillis) {
        long delta = 1000L - Math.floorMod(afterTimeMillis, 1000L);
        return afterTimeMillis > Long.MAX_VALUE - delta ? Long.MAX_VALUE : afterTimeMillis + delta;
    }

    @Override
    public boolean returnsSameTextAt(long firstTimeMillis, long secondTimeMillis) {
        SimpleDateFormat formatter = getFormat();
        return formatter.format(new java.util.Date(firstTimeMillis))
                .equals(formatter.format(new java.util.Date(secondTimeMillis)));
    }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(surroundingText);
        dest.writeString(format);
        dest.writeInt(style);
        dest.writeString(timeZone.getID());
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof TimeFormatComplicationText)) return false;
        TimeFormatComplicationText text = (TimeFormatComplicationText) other;
        return style == text.style && format.equals(text.format) && surroundingText.equals(text.surroundingText)
                && timeZone.equals(text.timeZone);
    }

    @Override
    public int hashCode() { return Objects.hash(surroundingText, format, style, timeZone); }

    @Override
    public String toString() { return "TimeFormatComplicationText{" + format + "}"; }

    public static final class Builder {
        private CharSequence surroundingText = "";
        private String format = "HH:mm";
        private int style = STYLE_DEFAULT;
        private TimeZone timeZone;

        public Builder() {}
        public Builder setFormat(String format) { this.format = Objects.requireNonNull(format); return this; }
        public Builder setStyle(int style) { this.style = style; return this; }
        public Builder setSurroundingText(CharSequence text) { surroundingText = text; return this; }
        public Builder setTimeZone(TimeZone timeZone) { this.timeZone = timeZone; return this; }
        public TimeFormatComplicationText build() {
            return new TimeFormatComplicationText(surroundingText, format, style, timeZone);
        }
    }
}
