package hydrabotanica.engine;

public abstract class Plant implements WaterAction, FertilizeAction, Reportable, CareConstants {
    private String name;
    private String species;
    private int days;
    private int daysSinceWatered;
    private int suggestedDeathDays;
    private int healthScore;
    private boolean dead;
    private boolean waterCutOff;
    private SoilInfo soilInfo;
    private FertilizerInfo fertilizerInfo;
    private String aiAdvice;

    protected Plant(String name, String species, int days, int daysSinceWatered,
                    SoilInfo soilInfo, FertilizerInfo fertilizerInfo) {
        if (name == null || name.trim().isEmpty() || days <= 0 || daysSinceWatered < 0) {
            throw new InvalidCareInputException("Invalid plant name or day values.");
        }
        this.name = name;
        this.species = species;
        this.days = days;
        this.daysSinceWatered = daysSinceWatered;
        this.suggestedDeathDays = MAX_NEGLECT_DAYS_DEAD;
        this.healthScore = 85;
        this.dead = false;
        this.waterCutOff = false;
        this.soilInfo = soilInfo;
        this.fertilizerInfo = fertilizerInfo;
        this.aiAdvice = "Normal care schedule active.";
    }

    public String getName() {
        return name;
    }

    public String getSpecies() {
        return species;
    }

    public int getDays() {
        return days;
    }

    public void setDays(int days) {
        if (days <= 0) {
            throw new InvalidCareInputException("Watering frequency must be at least 1 day.");
        }
        this.days = days;
    }

    public int getDaysSinceWatered() {
        return daysSinceWatered;
    }

    public void setDaysSinceWatered(int daysSinceWatered) {
        this.daysSinceWatered = daysSinceWatered;
    }

    public int getSuggestedDeathDays() {
        return suggestedDeathDays > 0 ? suggestedDeathDays : MAX_NEGLECT_DAYS_DEAD;
    }

    public void setSuggestedDeathDays(int suggestedDeathDays) {
        this.suggestedDeathDays = Math.max(3, Math.min(180, suggestedDeathDays));
    }

    public int getHealthScore() {
        return healthScore;
    }

    public void setHealthScore(int healthScore) {
        this.healthScore = Math.max(0, Math.min(100, healthScore));
    }

    public boolean isDead() {
        return dead;
    }

    public boolean isWaterCutOff() {
        return waterCutOff;
    }

    public void markDeadAndCutWater(String reason) {
        this.dead = true;
        this.waterCutOff = true;
        this.healthScore = 0;
        this.aiAdvice = "DEAD (" + reason + ") -> Water supply CUT OFF.";
    }

    public SoilInfo getSoilInfo() {
        return soilInfo;
    }

    public FertilizerInfo getFertilizerInfo() {
        return fertilizerInfo;
    }

    public String getAiAdvice() {
        return aiAdvice;
    }

    public void setAiAdvice(String aiAdvice) {
        this.aiAdvice = aiAdvice;
    }

    public abstract void showInfo();

    public abstract int getBaseWaterMl();

    @Override
    public boolean needsWater() {
        return !dead && !waterCutOff && (daysSinceWatered >= days || soilInfo.getMoistureLevel() < 35);
    }

    @Override
    public void waterPlant() throws DeadPlantException {
        if (dead || waterCutOff) {
            throw new DeadPlantException("Cannot water " + name + ": Plant is dead or water is cut off.");
        }
        int amount = calculateWaterAmountMl();
        daysSinceWatered = 0;
        soilInfo.setMoistureLevel(Math.min(100, soilInfo.getMoistureLevel() + 40));
        setHealthScore(healthScore + 5);
        System.out.println("Watered " + name + " (" + amount + " mL).");
    }

    @Override
    public boolean needsFertilizer() {
        return !dead && fertilizerInfo.isDue();
    }

    @Override
    public void fertilizePlant(String fertilizerType, int amountGrams) throws DeadPlantException {
        if (dead) {
            throw new DeadPlantException("Cannot fertilize " + name + ": Plant is dead.");
        }
        fertilizerInfo.applyFertilizer(fertilizerType, amountGrams);
        setHealthScore(healthScore + 4);
    }

    @Override
    public String getStatusSummary() {
        String state = dead ? "DEAD (Water Cut Off)" : (needsWater() ? "Needs Water" : "Healthy");
        return name + " [" + species + "] | " + state + " | Health: " + healthScore + "%";
    }



	
	
}