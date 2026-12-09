package com.google.wear.services.complications;

public interface TimeDependentText extends ComplicationText {
    long getNextChangeTimeMillis(long afterTimeMillis);

    boolean returnsSameTextAt(long firstTimeMillis, long secondTimeMillis);
}
