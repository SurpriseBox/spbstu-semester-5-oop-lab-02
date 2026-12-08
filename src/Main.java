import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Main {

    public static void main(String[] args) throws ReflectiveOperationException {
        Library library = new Library();

        library.addBook("Хоббит");
        library.addBook("Хоббит");
        library.addBook("Человек в высоком замке");

        library.takeBook("Хоббит");
        library.takeBook("Хоббит");

        library.returnBook("Хоббит");

        library.takeBook("Человек в высоком замке");

        Method[] methods = Library.class.getDeclaredMethods();
        Arrays.sort(methods, Comparator.comparing(Method::getName));

        int calls = 0;
        for (Method method : methods) {
            Repeat repeat = method.getAnnotation(Repeat.class);
            if (repeat == null) {
                continue;
            }
            int modifiers = method.getModifiers();
            if (!Modifier.isProtected(modifiers) && !Modifier.isPrivate(modifiers)) {
                continue;
            }

            method.setAccessible(true);
            Object[] arguments = argumentsFor(method.getGenericParameterTypes());
            for (int i = 0; i < repeat.value(); i++) {
                method.invoke(library, arguments);
                calls++;
            }
        }
        System.out.printf("Всего вызовов по аннотации: %d%n", calls);
    }

    private static Object[] argumentsFor(Type[] types) {
        Object[] arguments = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            arguments[i] = createValue(types[i], new HashSet<>());
        }
        return arguments;
    }

    private static Object createValue(Type type, Set<Class<?>> stack) {
        if (type instanceof GenericArrayType arrayType) {
            return createArray(
                    rawClass(arrayType.getGenericComponentType()),
                    arrayType.getGenericComponentType(),
                    stack
            );
        }
        if (type instanceof ParameterizedType parameterized) {
            return createParameterized(parameterized, stack);
        }
        if (type instanceof WildcardType wildcard) {
            return createValue(wildcard.getUpperBounds()[0], stack);
        }
        if (type instanceof TypeVariable<?> variable) {
            return createValue(variable.getBounds()[0], stack);
        }
        if (type instanceof Class<?> klass) {
            return createClass(klass, stack);
        }
        throw new IllegalArgumentException("Неизвестный тип аргумента: " + type);
    }

    private static Object createParameterized(ParameterizedType type, Set<Class<?>> stack) {
        Class<?> raw = (Class<?>) type.getRawType();
        Type[] arguments = type.getActualTypeArguments();
        if (raw == Map.class) {
            Map<Object, Object> map = new HashMap<>();
            map.put(createValue(arguments[0], stack), createValue(arguments[1], stack));
            return map;
        }
        if (Collection.class.isAssignableFrom(raw)) {
            Collection<Object> collection = Set.class.isAssignableFrom(raw) ? new HashSet<>() : new ArrayList<>();
            if (arguments.length > 0) {
                collection.add(createValue(arguments[0], stack));
            }
            return collection;
        }
        return createClass(raw, stack);
    }

    private static Object createClass(Class<?> type, Set<Class<?>> stack) {
        if (isSimple(type)) {
            return simpleValue(type);
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            if (constants.length == 0) {
                throw new IllegalArgumentException("В перечислении " + type.getName() + " нет констант");
            }
            return constants[0];
        }
        if (type.isArray()) {
            return createArray(type.getComponentType(), type.getComponentType(), stack);
        }
        if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
            throw new IllegalArgumentException("Нельзя создать экземпляр типа " + type.getName());
        }
        if (!stack.add(type)) {
            throw new IllegalArgumentException("Циклическая зависимость типа " + type.getName());
        }
        try {
            Constructor<?> constructor = chooseConstructor(type, stack);
            constructor.setAccessible(true);
            Type[] parameterTypes = constructor.getGenericParameterTypes();
            Object[] arguments = new Object[parameterTypes.length];
            for (int i = 0; i < parameterTypes.length; i++) {
                arguments[i] = createValue(parameterTypes[i], stack);
            }
            try {
                return constructor.newInstance(arguments);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalArgumentException("Не удалось создать " + type.getName(), exception);
            }
        } finally {
            stack.remove(type);
        }
    }

    private static Object createArray(Class<?> component, Type elementType, Set<Class<?>> stack) {
        Object array = Array.newInstance(component, 1);
        Array.set(array, 0, createValue(elementType, stack));
        return array;
    }

    private static Constructor<?> chooseConstructor(Class<?> type, Set<Class<?>> stack) {
        Constructor<?>[] constructors = type.getDeclaredConstructors();
        Arrays.sort(constructors, Comparator.comparingInt(Constructor<?>::getParameterCount).reversed());
        for (Constructor<?> constructor : constructors) {
            if (constructor.isSynthetic() || dependsOnStack(constructor, stack)) {
                continue;
            }
            return constructor;
        }
        throw new IllegalArgumentException("Нет подходящего конструктора у " + type.getName());
    }

    private static boolean dependsOnStack(Constructor<?> constructor, Set<Class<?>> stack) {
        for (Class<?> parameter : constructor.getParameterTypes()) {
            Class<?> current = parameter;
            while (current.isArray()) {
                current = current.getComponentType();
            }
            if (stack.contains(current)) {
                return true;
            }
        }
        return false;
    }

    private static Class<?> rawClass(Type type) {
        if (type instanceof Class<?> klass) {
            return klass;
        }
        if (type instanceof ParameterizedType parameterized) {
            return (Class<?>) parameterized.getRawType();
        }
        if (type instanceof GenericArrayType arrayType) {
            return Array.newInstance(rawClass(arrayType.getGenericComponentType()), 0).getClass();
        }
        if (type instanceof WildcardType wildcard) {
            return rawClass(wildcard.getUpperBounds()[0]);
        }
        if (type instanceof TypeVariable<?> variable) {
            return rawClass(variable.getBounds()[0]);
        }
        throw new IllegalArgumentException("Неизвестный тип аргумента: " + type);
    }

    private static boolean isSimple(Class<?> type) {
        return type.isPrimitive() || type == String.class || isWrapper(type);
    }

    private static boolean isWrapper(Class<?> type) {
        return type == Boolean.class
                || type == Byte.class
                || type == Short.class
                || type == Integer.class
                || type == Long.class
                || type == Float.class
                || type == Double.class
                || type == Character.class;
    }

    private static Class<?> wrapperPrimitive(Class<?> type) {
        if (type == Boolean.class) {
            return boolean.class;
        }
        if (type == Byte.class) {
            return byte.class;
        }
        if (type == Short.class) {
            return short.class;
        }
        if (type == Integer.class) {
            return int.class;
        }
        if (type == Long.class) {
            return long.class;
        }
        if (type == Float.class) {
            return float.class;
        }
        if (type == Double.class) {
            return double.class;
        }
        return char.class;
    }

    private static Object simpleValue(Class<?> type) {
        if (type == String.class) {
            return "Хоббит";
        }
        if (isWrapper(type)) {
            type = wrapperPrimitive(type);
        }
        if (type == boolean.class) {
            return true;
        }
        if (type == byte.class) {
            return (byte) 1;
        }
        if (type == short.class) {
            return (short) 1;
        }
        if (type == int.class) {
            return 4;
        }
        if (type == long.class) {
            return 4L;
        }
        if (type == float.class) {
            return 1.5f;
        }
        if (type == double.class) {
            return 1.5d;
        }
        if (type == char.class) {
            return 'Б';
        }
        throw new IllegalArgumentException("Неизвестный простой тип: " + type.getName());
    }
}
