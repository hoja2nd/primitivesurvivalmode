package dev.primitivesurvival.crafting;
public interface SelectedRecipe {
    String primitive$selected();
    void primitive$select(String recipe);
    int primitive$batch();
    void primitive$batch(int count);
    boolean primitive$bookChoice();
    void primitive$bookChoice(boolean value);
}
