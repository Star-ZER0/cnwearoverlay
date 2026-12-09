package com.google.wear.expression;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.Arrays;
import java.util.Objects;

/** 仅保存表达式字节，不在缺失服务的设备上求值。Parcel 格式仅用于本回退实现。 */
public final class ProtoLayoutDynamicString implements Parcelable {
    public static final Parcelable.Creator<ProtoLayoutDynamicString> CREATOR = new Parcelable.Creator<>() {
        public ProtoLayoutDynamicString createFromParcel(Parcel source) {
            return fromBytes(source.createByteArray());
        }
        public ProtoLayoutDynamicString[] newArray(int size) { return new ProtoLayoutDynamicString[size]; }
    };
    private final byte[] bytes;

    private ProtoLayoutDynamicString(byte[] bytes) { this.bytes = Objects.requireNonNull(bytes).clone(); }

    public static ProtoLayoutDynamicString fromBytes(byte[] bytes) { return new ProtoLayoutDynamicString(bytes); }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel dest, int flags) { dest.writeByteArray(bytes); }

    @Override
    public boolean equals(Object other) {
        return other instanceof ProtoLayoutDynamicString && Arrays.equals(bytes, ((ProtoLayoutDynamicString) other).bytes);
    }

    @Override
    public int hashCode() { return Arrays.hashCode(bytes); }
}
