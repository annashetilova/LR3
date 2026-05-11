public class BabyRecord implements Comparable<BabyRecord> {
    private String name;
    private String gender;
    private int count;
    private int rating;

    public BabyRecord(String name, String gender, int count, int rating) {
        this.name = name;
        this.gender = gender;
        this.count = count;
        this.rating = rating;
    }

    // Гетери
    public String getName() { return name; }
    public String getGender() { return gender; }
    public int getCount() { return count; }
    public int getRating() { return rating; }

    // Метод для сортування за зростанням рейтингу
    @Override
    public int compareTo(BabyRecord other) {
        return Integer.compare(this.rating, other.rating);
    }

    @Override
    public String toString() {
        return String.format("Ім'я: %-10s | Стать: %-6s | Кількість: %-5d | Рейтинг: %d",
                name, gender, count, rating);
    }
}