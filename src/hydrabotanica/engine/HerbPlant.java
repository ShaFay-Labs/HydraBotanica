package hydrabotanica.engine;

public class HerbPlant extends Plant {
    public HerbPlant(String name, int days) {
        super(name, "Herb", days, days,
                new SoilInfo("Loamy", 78, 45),
                new FertilizerInfo("Organic Compost", 65, 12, 25));
    }

    public HerbPlant(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Herb", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 200;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getFertilizerInfo().getLevelPercent() < 30) {
            amount += 25;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Herb: " + getName() + " | Water every " + getDays() + " days.");
    }
}