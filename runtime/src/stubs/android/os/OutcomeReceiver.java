package android.os;

/** 仅供编译 runtime，不随 JAR 分发。 */
public interface OutcomeReceiver<R, E extends Throwable> {
    void onResult(R result);

    default void onError(E error) {}
}
