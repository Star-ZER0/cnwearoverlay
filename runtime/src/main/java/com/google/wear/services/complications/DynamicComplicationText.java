package com.google.wear.services.complications;

import android.os.Parcel;
import android.os.Parcelable;
import com.google.wear.expression.ProtoLayoutDynamicString;
import java.util.Objects;

/** 保存动态表达式但不求值。 */
public class DynamicComplicationText implements ComplicationText, Parcelable {
    public static final Parcelable.Creator<DynamicComplicationText> CREATOR = new Parcelable.Creator<>() {
        public DynamicComplicationText createFromParcel(Parcel source) {
            return new DynamicComplicationText(ProtoLayoutDynamicString.CREATOR.createFromParcel(source));
        }
        public DynamicComplicationText[] newArray(int size) { return new DynamicComplicationText[size]; }
    };
    private final ProtoLayoutDynamicString dynamicString;

    public DynamicComplicationText(ProtoLayoutDynamicString dynamicString) {
        this.dynamicString = Objects.requireNonNull(dynamicString);
    }

    public ProtoLayoutDynamicString getDynamicString() { return dynamicString; }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel dest, int flags) { dynamicString.writeToParcel(dest, flags); }

    @Override
    public boolean equals(Object other) {
        return other instanceof DynamicComplicationText && dynamicString.equals(((DynamicComplicationText) other).dynamicString);
    }

    @Override
    public int hashCode() { return dynamicString.hashCode(); }

    @Override
    public String toString() { return "DynamicComplicationText"; }
}
