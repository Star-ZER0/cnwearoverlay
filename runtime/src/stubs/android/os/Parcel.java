package android.os;

import java.util.HashMap;
import java.util.Map;

/** 仅供编译 runtime，不随 JAR 分发。 */
public final class Parcel {
    public byte[] createByteArray() { return null; }
    public void writeByteArray(byte[] value) {}
    public String readString() { return null; }
    public void writeString(String value) {}
    public int readInt() { return 0; }
    public void writeInt(int value) {}
    public long readLong() { return 0; }
    public void writeLong(long value) {}
    public HashMap readHashMap(ClassLoader loader) { return null; }
    public void writeMap(Map value) {}
}
