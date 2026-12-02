import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Comparator;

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
            Object[] arguments = argumentsFor(method.getParameterTypes());
            for (int i = 0; i < repeat.value(); i++) {
                method.invoke(library, arguments);
                calls++;
            }
        }
        System.out.printf("Всего вызовов по аннотации: %d%n", calls);
    }

    private static Object[] argumentsFor(Class<?>[] types) {
        Object[] arguments = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            arguments[i] = valueFor(types[i]);
        }
        return arguments;
    }

    private static Object valueFor(Class<?> type) {
        if (type == String.class) {
            return "Хоббит";
        }
        if (type == int.class || type == Integer.class) {
            return 4;
        }
        if (type == boolean.class || type == Boolean.class) {
            return true;
        }
        if (type == char.class || type == Character.class) {
            return 'Б';
        }
        throw new IllegalArgumentException("Неизвестный тип аргумента: " + type.getName());
    }
}
