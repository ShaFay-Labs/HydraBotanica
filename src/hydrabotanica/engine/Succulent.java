package hydrabotanica.engine;

public class Succulent extends Plant {
    public Succulent(String name, int days) {
        super(name, "Succulent", days, 2,
                new SoilInfo("Sandy", 80, 30),
                new FertilizerInfo("Cactus Feed", 70, 15, DEFAULT_FERTILIZER_DAYS));
    }

    public Succulent(String name, int days, int daysSinceWatered, SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        super(name, "Succulent", days, daysSinceWatered, soilInfo, fertilizerInfo);
    }

    @Override
    public int getBaseWaterMl() {
        return 120;
    }

    @Override
    public int calculateWaterAmountMl() {
        int amount = getBaseWaterMl();
        if (getSoilInfo().getMoistureLevel() > 60) {
            amount -= 40;
        }
        return Math.min(MAX_WATER_ML, Math.max(MIN_WATER_ML, amount));
    }

    @Override
    public void showInfo() {
        System.out.println("Succulent: " + getName() + " | Water every " + getDays() + " days.");
    }
}