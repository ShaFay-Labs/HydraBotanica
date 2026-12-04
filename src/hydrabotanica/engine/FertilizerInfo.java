package hydrabotanica.engine;

public class FertilizerInfo {
    private String fertilizerType;
    private int levelPercent;
    private int daysSinceFertilized;
    private int intervalDays;

    public FertilizerInfo(String fertilizerType, int levelPercent, int daysSinceFertilized, int intervalDays) {
        if (levelPercent < 0 || levelPercent > 100 || daysSinceFertilized < 0 || intervalDays <= 0) {
            throw new InvalidCareInputException("Invalid fertilizer values provided.");
        }
        this.fertilizerType = fertilizerType;
        this.levelPercent = levelPercent;
        this.daysSinceFertilized = daysSinceFertilized;
        this.intervalDays = intervalDays;
    }

    public String getFertilizerType() {
        return fertilizerType;
    }

    public int getLevelPercent() {
        return levelPercent;
    }

    public int getDaysSinceFertilized() {
        return daysSinceFertilized;
    }

    public int getIntervalDays() {
        return intervalDays;
    }

    public boolean isDue() {
        return daysSinceFertilized >= intervalDays || levelPercent < 25;
    }

    public void applyFertilizer(String type, int grams) {
        if (grams <= 0) {
            throw new InvalidCareInputException("Fertilizer amount must be greater than 0.");
        }
        this.fertilizerType = type;
        this.levelPercent = Math.min(100, levelPercent + (grams / 2));
        this.daysSinceFertilized = 0;
    }

    public void advanceDay() {
        daysSinceFertilized++;
        levelPercent = Math.max(0, levelPercent - 2);
    }
}