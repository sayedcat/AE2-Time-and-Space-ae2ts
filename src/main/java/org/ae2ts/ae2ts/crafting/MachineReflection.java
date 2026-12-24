package org.ae2ts.ae2ts.crafting;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Optional addon adapters never load addon classes unless the corresponding machine is present. */
public final class MachineReflection {
    private MachineReflection() {}

    public static Object call(Object target, String name, Object... args) {
        try {
            for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
                for (Method method : type.getDeclaredMethods()) {
                    if (method.getName().equals(name) && accepts(method.getParameterTypes(), args)) {
                        method.setAccessible(true);
                        return method.invoke(target, args);
                    }
                }
            }
            // Public default methods can be declared only on an implemented interface.
            for (Method method : target.getClass().getMethods()) {
                if (method.getName().equals(name) && accepts(method.getParameterTypes(), args)) {
                    method.setAccessible(true);
                    return method.invoke(target, args);
                }
            }
            throw new NoSuchMethodException(name);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unsupported machine method " + target.getClass().getName() + "." + name, e);
        }
    }

    private static boolean accepts(Class<?>[] parameters, Object[] args) {
        if (parameters.length != args.length) return false;
        for (int i = 0; i < args.length; i++) {
            Class<?> type = parameters[i];
            if (args[i] == null) { if (type.isPrimitive()) return false; else continue; }
            if (type.isPrimitive()) type = switch (type.getName()) {
                case "boolean" -> Boolean.class;
                case "byte" -> Byte.class;
                case "short" -> Short.class;
                case "int" -> Integer.class;
                case "long" -> Long.class;
                case "float" -> Float.class;
                case "double" -> Double.class;
                case "char" -> Character.class;
                default -> type;
            };
            if (!type.isInstance(args[i])) return false;
        }
        return true;
    }

    public static Object get(Object target, String name) {
        try {
            var field = field(target.getClass(), name);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unsupported machine field " + name, e);
        }
    }

    public static void set(Object target, String name, Object value) {
        try {
            field(target.getClass(), name).set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unsupported machine field " + name, e);
        }
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        for (var current = type; current != null; current = current.getSuperclass()) {
            try {
                var field = current.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(name);
    }
}
