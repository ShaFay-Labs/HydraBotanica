package hydrabotanica.engine;

public class FernPlant extends Plant {
    public FernPlant(String name, int days) {
        super(name, "Fern", days, days,
                new SoilInfo("Humus-Rich", 80, 60),
                new FertilizerInfo("Gentle Organic", 60, 10, 25));
    }

    public FernPlant(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Fern", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 240;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getSoilInfo().getMoistureLevel() < 45) {
            amount += 40;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Fern: " + getName() + " | Water every " + getDays() + " days.");
    }
}