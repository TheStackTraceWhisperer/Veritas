package grrrrreat.dsl;

import groovy.lang.Closure;
import org.codehaus.groovy.runtime.typehandling.DefaultTypeTransformation;

/**
 * Internal helpers for invoking Groovy {@link Closure} delegates and normalizing dynamic DSL arguments from Java.
 */
public final class DslSupport {

    private DslSupport() {
    }

    public static void runDelegate(Closure<?> body, Object delegate) {
        if (body == null) {
            return;
        }
        Closure<?> clone = (Closure<?>) body.clone();
        clone.setDelegate(delegate);
        clone.setResolveStrategy(Closure.DELEGATE_FIRST);
        clone.call();
    }

    public static boolean toBoolean(Object value) {
        return DefaultTypeTransformation.castToBoolean(value);
    }

    public static int toInt(Object value, int defaultValue) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value != null) {
            return Integer.parseInt(value.toString());
        }
        return defaultValue;
    }

    public static double toDouble(Object value) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        return Double.parseDouble(String.valueOf(value));
    }

    public static Object[] toArgArray(Object args) {
        if (args == null) {
            return new Object[0];
        }
        if (args instanceof Object[] arr) {
            return arr;
        }
        return new Object[]{args};
    }
}
