package android.icu.text;

import android.icu.util.TimeZone;
import java.util.Date;

/** 仅供编译 runtime，不随 JAR 分发。 */
public abstract class DateFormat {
    public void setTimeZone(TimeZone zone) {}
    public final String format(Date date) { return null; }
}
