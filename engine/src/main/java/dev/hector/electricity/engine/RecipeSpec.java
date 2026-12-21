package dev.hector.electricity.engine;

import java.util.List;

public record RecipeSpec(
        String id,
        String resultId,
        int resultCount,
        String station,
        Tier tier,
        List<Ingredient> ingredients,
        boolean alternate,
        String note
) {
    public String materialsLine() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < ingredients.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(ingredients.get(i).describe());
        }
        return builder.toString();
    }
}
