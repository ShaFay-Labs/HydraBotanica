package hydrabotanica.engine;

public interface FertilizeAction {
    boolean needsFertilizer();
    void fertilizePlant(String fertilizerType, int amountGrams) throws DeadPlantException;
}