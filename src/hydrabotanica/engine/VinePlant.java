package hydrabotanica.engine;

public class VinePlant extends Plant {
    public VinePlant(String name, int days) {
        super(name, "Vine", days, days,
                new SoilInfo("Well-Draining Loam", 75, 45),
                new FertilizerInfo("Balanced Grow NPK", 64, 10, 24));
    }

    public VinePlant(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Vine", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 230;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getSoilInfo().getMoistureLevel() < 35) {
            amount += 30;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Vine: " + getName() + " | Water every " + getDays() + " days.");
    }
}