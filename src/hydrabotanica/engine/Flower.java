package hydrabotanica.engine;

public class Flower extends Plant {
    public Flower(String name, int days) {
        super(name, "Flower", days, days,
                new SoilInfo("Loamy", 75, 40),
                new FertilizerInfo("Bloom NPK", 60, 10, 21));
    }

    public Flower(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Flower", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 250;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getSoilInfo().getQualityScore() < 50) {
            amount += 40;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Flower: " + getName() + " | Water every " + getDays() + " days.");
    }
}