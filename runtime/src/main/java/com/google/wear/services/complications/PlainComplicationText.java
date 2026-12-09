package com.google.wear.services.complications;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.Objects;

/** 保留文本值；额外的 Parcelable 实现仅供本地回退数据往返。 */
public class PlainComplicationText implements ComplicationText, Parcelable {
    public static final Parcelable.Creator<PlainComplicationText> CREATOR = new Parcelable.Creator<>() {
        public PlainComplicationText createFromParcel(Parcel source) {
            return new PlainComplicationText(source.readString(), source.readInt() != 0);
        }
        public PlainComplicationText[] newArray(int size) { return new PlainComplicationText[size]; }
    };
    private final String text;
    private final boolean placeholder;

    public PlainComplicationText(CharSequence text) { this(text, false); }

    private PlainComplicationText(CharSequence text, boolean placeholder) {
        this.text = Objects.requireNonNull(text).toString();
        this.placeholder = placeholder;
    }

    public static PlainComplicationText createPlaceholder() { return new PlainComplicationText("", true); }

    public CharSequence getText() { return text; }

    public boolean isAlwaysEmpty() { return text.isEmpty() && !placeholder; }

    @Override
    public boolean isPlaceholder() { return placeholder; }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel dest, int flags) { dest.writeString(text); dest.writeInt(placeholder ? 1 : 0); }

    @Override
    public boolean equals(Object other) {
        return other instanceof PlainComplicationText && placeholder == ((PlainComplicationText) other).placeholder
                && text.equals(((PlainComplicationText) other).text);
    }

    @Override
    public int hashCode() { return Objects.hash(text, placeholder); }

    @Override
    public String toString() { return text; }
}
