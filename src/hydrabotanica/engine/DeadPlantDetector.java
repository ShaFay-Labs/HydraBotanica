package hydrabotanica.engine;

public class DeadPlantDetector implements CareConstants {
    public void evaluatePlantHealth(Plant plant, Reminder reminder) {
        if (plant.isDead()) {
            reminder.setWaterCutOff(true);
            return;
        }
        int deathLimitDays = plant.getSuggestedDeathDays();
        int penalty = 0;
        if (plant.getDaysSinceWatered() >= deathLimitDays) {
            penalty += 70;
        } else if (plant.getDaysSinceWatered() > plant.getDays() * 2) {
            penalty += 30;
        }
        if (plant.getSoilInfo().getQualityScore() < 20) {
            penalty += 25;
        }
        int newHealth = 100 - penalty;
        plant.setHealthScore(newHealth);
        if (plant.getDaysSinceWatered() >= deathLimitDays || plant.getHealthScore() <= MIN_HEALTH_ALIVE) {
            plant.markDeadAndCutWater("Prolonged neglect (" + deathLimitDays + "d limit) or critical health drop");
            reminder.setWaterCutOff(true);
        } else {
            reminder.setWaterCutOff(false);
        }
    }
}