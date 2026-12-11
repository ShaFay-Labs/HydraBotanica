package hydrabotanica.engine;

public class FoliagePlant extends Plant {
    public FoliagePlant(String name, int days) {
        super(name, "Foliage", days, days,
                new SoilInfo("Peat-Loam", 76, 48),
                new FertilizerInfo("Foliage NPK", 62, 10, 28));
    }

    public FoliagePlant(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Foliage", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 220;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getSoilInfo().getMoistureLevel() < 35) {
            amount += 35;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Foliage: " + getName() + " | Water every " + getDays() + " days.");
    }
}