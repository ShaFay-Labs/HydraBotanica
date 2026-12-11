package hydrabotanica.engine;

public class VegetablePlant extends Plant {
    public VegetablePlant(String name, int days) {
        super(name, "Vegetable", days, days,
                new SoilInfo("Rich Loam", 82, 55),
                new FertilizerInfo("Vegetable NPK", 70, 8, 18));
    }

    public VegetablePlant(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Vegetable", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 320;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getFertilizerInfo().getLevelPercent() < 40) {
            amount += 45;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Vegetable: " + getName() + " | Water every " + getDays() + " days.");
    }
}