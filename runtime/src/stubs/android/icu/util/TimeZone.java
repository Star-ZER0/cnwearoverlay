package android.icu.util;

/** 仅供编译 runtime，不随 JAR 分发。 */
public abstract class TimeZone implements Cloneable {
    public static TimeZone getDefault() { return null; }
    public static TimeZone getTimeZone(String id) { return null; }
    public abstract String getID();
    public Object clone() { return null; }
}
