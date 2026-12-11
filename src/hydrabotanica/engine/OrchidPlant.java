package hydrabotanica.engine;

public class OrchidPlant extends Plant {
    public OrchidPlant(String name, int days) {
        super(name, "Orchid", days, days,
                new SoilInfo("Pine Bark Mix", 72, 35),
                new FertilizerInfo("Diluted Orchid Feed", 58, 12, 21));
    }

    public OrchidPlant(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Orchid", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 140;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getSoilInfo().getMoistureLevel() < 25) {
            amount += 20;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Orchid: " + getName() + " | Water every " + getDays() + " days.");
    }
}