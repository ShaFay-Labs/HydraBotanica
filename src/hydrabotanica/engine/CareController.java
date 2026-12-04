package hydrabotanica.engine;

import java.util.ArrayList;
import java.util.List;

public class CareController {
    private DeadPlantDetector detector;
    private SmartAiAdvisor aiAdvisor;
    private StorageManager storageManager;

    public CareController() {
        this.detector = new DeadPlantDetector();
        this.aiAdvisor = new SmartAiAdvisor();
        this.storageManager = new StorageManager();
    }

    public StorageManager getStorageManager() {
        return storageManager;
    }

    public void saveProgress(User user) {
        storageManager.saveData(user, user.getNoteHistory());
    }

    public void removePlan(User user, Plan plan) {
        if (plan != null) {
            user.getPlans().remove(plan);
            saveProgress(user);
        }
    }

    public void refreshAll(User user, boolean warmWeather) {
        for (Plan plan : user.getPlans()) {
            detector.evaluatePlantHealth(plan.getPlant(), plan.getReminder());
            aiAdvisor.optimizePlantCare(plan.getPlant(), plan.getReminder(), warmWeather, 0);
        }
        saveProgress(user);
    }

    public String waterSelectedPlan(Plan plan) throws DeadPlantException {
        if (plan == null) {
            throw new InvalidCareInputException("No plant plan selected.");
        }

        try {
            plan.getPlant().waterPlant();
            return "Watered " + plan.getPlant().getName() + " successfully!";
        } catch (DeadPlantException e) {
            plan.getReminder().setWaterCutOff(true);
            throw e;
        } finally {
            System.out.println("[Audit] Water attempt checked for: " + plan.getPlant().getName());
        }
    }

    // Automates watering for all alive, non-cut-off plants that need water
    public List<String> automateDueWatering(User user, boolean warmWeather) {
        List<String> wateredNames = new ArrayList<>();
        for (Plan plan : user.getPlans()) {
            Plant p = plan.getPlant();
            if (!p.isDead() && !p.isWaterCutOff() && p.needsWater()) {
                try {
                    p.waterPlant();
                    wateredNames.add(p.getName() + " (" + p.calculateWaterAmountMl() + " mL)");
                } catch (DeadPlantException e) {
                    plan.getReminder().setWaterCutOff(true);
                }
            }
        }
        refreshAll(user, warmWeather);
        return wateredNames;
    }

    public String fertilizeSelectedPlan(Plan plan, String type, int grams) {
        try {
            plan.getPlant().fertilizePlant(type, grams);
            return "Fertilized " + plan.getPlant().getName() + " with " + type + ".";
        } catch (DeadPlantException e) {
            return "Skipped fertilization: " + e.getMessage();
        } finally {
            System.out.println("[Audit] Fertilizer check completed.");
        }
    }

    public void simulateNextDay(User user, boolean warmWeather, boolean autoWaterEnabled) {
        for (Plan plan : user.getPlans()) {
            Plant p = plan.getPlant();
            if (!p.isDead()) {
                p.setDaysSinceWatered(p.getDaysSinceWatered() + 1);
                p.getSoilInfo().setMoistureLevel(Math.max(0, p.getSoilInfo().getMoistureLevel() - 10));
                p.getFertilizerInfo().advanceDay();
            }
        }

        for (Plan plan : user.getPlans()) {
            detector.evaluatePlantHealth(plan.getPlant(), plan.getReminder());
        }

        if (autoWaterEnabled) {
            automateDueWatering(user, warmWeather);
        } else {
            refreshAll(user, warmWeather);
        }
    }
}