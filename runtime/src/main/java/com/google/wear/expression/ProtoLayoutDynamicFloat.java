package com.google.wear.expression;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.Arrays;
import java.util.Objects;

/** 仅保存表达式字节，不在缺失服务的设备上求值。Parcel 格式仅用于本回退实现。 */
public final class ProtoLayoutDynamicFloat implements Parcelable {
    public static final Parcelable.Creator<ProtoLayoutDynamicFloat> CREATOR = new Parcelable.Creator<>() {
        public ProtoLayoutDynamicFloat createFromParcel(Parcel source) {
            return fromBytes(source.createByteArray());
        }
        public ProtoLayoutDynamicFloat[] newArray(int size) { return new ProtoLayoutDynamicFloat[size]; }
    };
    private final byte[] bytes;

    private ProtoLayoutDynamicFloat(byte[] bytes) { this.bytes = Objects.requireNonNull(bytes).clone(); }

    public static ProtoLayoutDynamicFloat fromBytes(byte[] bytes) { return new ProtoLayoutDynamicFloat(bytes); }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel dest, int flags) { dest.writeByteArray(bytes); }

    @Override
    public boolean equals(Object other) {
        return other instanceof ProtoLayoutDynamicFloat && Arrays.equals(bytes, ((ProtoLayoutDynamicFloat) other).bytes);
    }

    @Override
    public int hashCode() { return Arrays.hashCode(bytes); }
}
