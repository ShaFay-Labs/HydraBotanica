package hydrabotanica.engine;

public class SmartAiAdvisor {
    public void optimizePlantCare(Plant plant, Reminder reminder, boolean warmWeather, int skippedCount) {
        if (plant.isDead() || plant.isWaterCutOff()) {
            reminder.setWaterCutOff(true);
            plant.setAiAdvice("Automation Rule: Dead plant detected. Water supply cut off automatically.");
            return;
        }

        int recommendedDays = plant.getDays();
        if (warmWeather && recommendedDays > 1) {
            recommendedDays -= 1;
        }
        if (skippedCount >= 2) {
            recommendedDays += 1;
            reminder.reschedule("Tomorrow", "08:30 AM");
        }

        int ml = plant.calculateWaterAmountMl();
        if (warmWeather) {
            ml += 35;
        }

        StringBuilder advice = new StringBuilder();
        advice.append("Care Rule: ").append(ml).append(" mL every ").append(recommendedDays).append("d. ");

        if (plant.needsWater()) {
            advice.append("Needs water soon (moisture ").append(plant.getSoilInfo().getMoistureLevel()).append("%). ");
        } else {
            advice.append("Moisture balanced. ");
        }

        if (plant.needsFertilizer()) {
            advice.append("Feed with ").append(plant.getFertilizerInfo().getFertilizerType()).append(".");
        } else {
            advice.append("Nutrients steady.");
        }

        plant.setAiAdvice(advice.toString().trim());
    }

    public int getUrgencyScore(Plant plant) {
        if (plant.isDead() || plant.isWaterCutOff()) return 100;
        int score = 0;
        if (plant.needsWater()) score += 50;
        if (plant.getDaysSinceWatered() > plant.getDays()) score += 20;
        if (plant.needsFertilizer()) score += 20;
        if (plant.getSoilInfo().getQualityScore() < 45) score += 10;
        return Math.min(99, score);
    }

    public boolean needsImmediateAttention(Plant plant) {
        if (plant.isDead() || plant.isWaterCutOff()) return false;
        return plant.needsWater()
                || plant.needsFertilizer()
                || plant.getSoilInfo().getQualityScore() < 45
                || plant.getHealthScore() < 60;
    }
}