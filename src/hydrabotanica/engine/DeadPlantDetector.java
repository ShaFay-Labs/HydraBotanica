package hydrabotanica.engine;

public class DeadPlantDetector implements CareConstants {
    public void evaluatePlantHealth(Plant plant, Reminder reminder) {
        if (plant.isDead()) {
            reminder.setWaterCutOff(true);
            return;
        }

        int penalty = 0;
        if (plant.getDaysSinceWatered() >= MAX_NEGLECT_DAYS_DEAD) {
            penalty += 70;
        } else if (plant.getDaysSinceWatered() > plant.getDays() * 2) {
            penalty += 30;
        }

        if (plant.getSoilInfo().getQualityScore() < 20) {
            penalty += 25;
        }

        int newHealth = 100 - penalty;
        plant.setHealthScore(newHealth);

        if (plant.getDaysSinceWatered() >= MAX_NEGLECT_DAYS_DEAD || plant.getHealthScore() <= MIN_HEALTH_ALIVE) {
            plant.markDeadAndCutWater("Prolonged neglect or critical health drop");
            reminder.setWaterCutOff(true);
        } else {
            reminder.setWaterCutOff(false);
        }
    }
}