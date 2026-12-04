package hydrabotanica.engine;

public interface WaterAction {
    int calculateWaterAmountMl();
    boolean needsWater();
    void waterPlant() throws DeadPlantException;
}