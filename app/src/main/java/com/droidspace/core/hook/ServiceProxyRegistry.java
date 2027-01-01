package com.droidspace.core.hook;

import android.util.Log;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/**
 * Android 17-safe dynamic Proxy registry.
 * Avoids mutating static final fields (throws/crashes on API 37) and avoids
 * reflecting on private android.os.MessageQueue fields.
 */
public final class ServiceProxyRegistry {
    private static final String TAG = "ServiceProxyRegistry";
    private static final Map<String, Object> PROXIES = new HashMap<>();

    public interface Interceptor {
        Object onInvoke(Method method, Object[] args, Proceed proceed) throws Throwable;
    }

    public interface Proceed {
        Object call() throws Throwable;
    }

    private ServiceProxyRegistry() {}

    @SuppressWarnings("unchecked")
    public static <T> T wrapInterface(
            String serviceName,
            T target,
            Class<T> interfaceClass,
            Interceptor interceptor) {
        T proxy = (T) Proxy.newProxyInstance(
                interfaceClass.getClassLoader(),
                new Class<?>[]{interfaceClass},
                (p, method, args) -> interceptor.onInvoke(method, args, () ->
                        args == null ? method.invoke(target) : method.invoke(target, args)));
        PROXIES.put(serviceName, proxy);
        Log.i(TAG, "Registered dynamic proxy for " + serviceName);
        return proxy;
    }

    public static Object get(String serviceName) {
        return PROXIES.get(serviceName);
    }
}
