import java.util.HashMap;
import java.util.Map;

public class Library implements LibraryDesk {
    private final Map<String, Book> books = new HashMap<>();

    @Override
    public void addBook(String title) {
        Book book = books.get(title);
        if (book == null) {
            book = new Book(title);
            books.put(title, book);
        }
        book.copies++;
        book.onShelf++;
        System.out.printf("В каталог добавлена книга «%s». Всего экземпляров: %d, на полке: %d%n", title, book.copies, book.onShelf);
    }

    @Override
    public void takeBook(String title) {
        Book book = books.get(title);
        if (book == null) {
            System.out.printf("Нельзя взять книгу «%s»: её нет в каталоге%n", title);
            return;
        }
        if (book.onShelf == 0) {
            System.out.printf("Нельзя взять книгу «%s»: на полке нет свободных экземпляров%n", title);
            return;
        }
        book.onShelf--;
        System.out.printf("Читатель взял книгу «%s». На полке осталось: %d%n", title, book.onShelf);
    }

    @Override
    public void returnBook(String title) {
        Book book = books.get(title);
        if (book == null) {
            System.out.printf("Нельзя вернуть книгу «%s»: её нет в каталоге%n", title);
            return;
        }
        if (book.onShelf == book.copies) {
            System.out.printf("Книгу «%s» не нужно возвращать: все экземпляры уже в библиотеке%n", title);
            return;
        }
        book.onShelf++;
        System.out.printf("Читатель вернул книгу «%s». На полке сейчас: %d%n", title, book.onShelf);
    }

    @Repeat(4)
    protected void placeOnShelf(String title, int shelf) {
        Book book = books.get(title);
        if (book == null) {
            System.out.printf("Нельзя поставить книгу «%s» на полку: её нет в каталоге%n", title);
            return;
        }
        book.shelf = shelf;
        System.out.printf("Книга «%s» поставлена на полку %d%n", title, shelf);
    }

    @Repeat(2)
    protected void markRare(String title, boolean rare) {
        Book book = books.get(title);
        if (book == null) {
            System.out.printf("Нельзя отметить книгу «%s»: её нет в каталоге%n", title);
            return;
        }
        book.isRare = rare;
        System.out.printf("Книга «%s» %s редкой%n", title, rare ? "отмечена как" : "больше не считается");
    }

    @Repeat(1)
    private void rememberCard(int number) {
        System.out.printf("Оформлен читательский билет №%d%n", number);
    }

    @Repeat(2)
    private void noteCondition(String title, char mark) {
        Book book = books.get(title);
        if (book == null) {
            System.out.printf("Нельзя записать состояние книги «%s»: её нет в каталоге%n", title);
            return;
        }
        book.condition = mark;
        System.out.printf("Состояние книги «%s» отмечено как «%s»%n", title, mark);
    }

    private static final class Book {
        private final String title;
        private int copies;
        private int onShelf;
        private int shelf = 1;
        private boolean isRare;
        private char condition = 'Н';

        private Book(String title) {
            this.title = title;
        }
    }
}
