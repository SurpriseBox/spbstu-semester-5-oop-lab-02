public class Book {
    final String title;
    final int year;
    int copies;
    int onShelf;
    int shelf = 1;
    boolean isRare;
    char condition = 'Н';

    public Book(String title, int year, boolean rare) {
        this.title = title;
        this.year = year;
        this.isRare = rare;
    }

    @Override
    public String toString() {
        return title + ", " + year + " г.";
    }
}
