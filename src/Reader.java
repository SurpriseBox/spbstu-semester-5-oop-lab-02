public class Reader {
    private final String name;
    private final int cardNumber;
    private final Book favorite;

    public Reader(String name, int cardNumber, Book favorite) {
        this.name = name;
        this.cardNumber = cardNumber;
        this.favorite = favorite;
    }

    @Override
    public String toString() {
        return name + ", билет №" + cardNumber + ", любимая книга «" + favorite + "»";
    }
}
