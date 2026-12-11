package hydrabotanica.engine;

public class ShrubPlant extends Plant {
    public ShrubPlant(String name, int days) {
        super(name, "Shrub", days, days,
                new SoilInfo("Deep Loam", 74, 42),
                new FertilizerInfo("Slow-Release NPK", 68, 14, 35));
    }

    public ShrubPlant(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Shrub", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 360;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getSoilInfo().getQualityScore() < 50) {
            amount += 50;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Shrub: " + getName() + " | Water every " + getDays() + " days.");
    }
}