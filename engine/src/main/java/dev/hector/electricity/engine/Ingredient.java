package dev.hector.electricity.engine;

public record Ingredient(String id, int count, boolean tag) {
    public static Ingredient item(String id, int count) {
        return new Ingredient(id, count, false);
    }

    public static Ingredient tag(String id, int count) {
        return new Ingredient(id, count, true);
    }

    public String describe() {
        return count + " " + (tag ? "#" : "") + id;
    }
}
