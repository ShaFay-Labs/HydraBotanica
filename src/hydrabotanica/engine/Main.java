package hydrabotanica.engine;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        StorageManager storage = new StorageManager();
        CareController controller = new CareController();
        User user = new User("Grower");
        List<String> loadedNotes = new ArrayList<>();

        boolean loaded = storage.loadData(user, loadedNotes);
        if (!loaded) {
            seedAllSpeciesSampleGarden(user);
            loadedNotes.add("Initial multi-species garden seeded across all 9 plant categories.");
        }

        for (String noteText : loadedNotes) {
            user.getNoteHistory().add(noteText);
        }

        controller.refreshAll(user, false);
        controller.saveProgress(user);

        SwingUtilities.invokeLater(() -> {
            PlantCareGUI gui = new PlantCareGUI(user, controller);
            gui.setVisible(true);
        });
    }

    private static void seedAllSpeciesSampleGarden(User user) {
        addSample(user, new Flower("Marigold Bloom", 3, 2,
                        new SoilInfo("Loamy Garden Mix", 76, 48),
                        new FertilizerInfo("Balanced NPK", 72, 12, 21)),
                "12-Dec-2026", "08:30 AM", 14,
                "Flower profile initialized with 14-day drought survival limit.");

        addSample(user, new Succulent("Aloe Vera", 7, 2,
                        new SoilInfo("Cactus Grit & Perlite", 80, 30),
                        new FertilizerInfo("Succulent Feed", 78, 18, 30)),
                "15-Dec-2026", "09:00 AM", 28,
                "Succulent profile initialized with 28-day drought survival limit.");

        addSample(user, new HerbPlant("Sweet Basil", 2, 1,
                        new SoilInfo("Airy Compost Loam", 74, 52),
                        new FertilizerInfo("Organic Herb Feed", 70, 10, 21)),
                "12-Dec-2026", "07:30 AM", 10,
                "Herb profile initialized with 10-day drought survival limit.");

        addSample(user, new FoliagePlant("Monstera Deliciosa", 4, 2,
                        new SoilInfo("Peat & Perlite Mix", 78, 50),
                        new FertilizerInfo("Foliage NPK", 75, 14, 28)),
                "13-Dec-2026", "09:30 AM", 15,
                "Foliage profile initialized with 15-day drought survival limit.");

        addSample(user, new VegetablePlant("Cherry Tomato", 2, 1,
                        new SoilInfo("Rich Vegetable Loam", 72, 54),
                        new FertilizerInfo("Vegetable NPK", 68, 9, 18)),
                "12-Dec-2026", "08:00 AM", 9,
                "Vegetable profile initialized with 9-day drought survival limit.");

        addSample(user, new FernPlant("Boston Fern", 2, 2,
                        new SoilInfo("Humus Moisture Mix", 76, 56),
                        new FertilizerInfo("Gentle Organic Feed", 74, 15, 30)),
                "12-Dec-2026", "08:45 AM", 8,
                "Fern profile initialized with 8-day drought survival limit.");

        addSample(user, new ShrubPlant("Boxwood Shrub", 5, 2,
                        new SoilInfo("Garden Loam", 75, 45),
                        new FertilizerInfo("Slow-Release Shrub Feed", 76, 16, 42)),
                "14-Dec-2026", "10:00 AM", 20,
                "Shrub profile initialized with 20-day drought survival limit.");

        addSample(user, new VinePlant("English Ivy", 3, 1,
                        new SoilInfo("Well-Draining Loam", 74, 49),
                        new FertilizerInfo("Balanced NPK", 73, 11, 21)),
                "13-Dec-2026", "09:15 AM", 14,
                "Vine profile initialized with 14-day drought survival limit.");

        addSample(user, new OrchidPlant("Phalaenopsis Orchid", 5, 2,
                        new SoilInfo("Pine Bark & Moss", 77, 52),
                        new FertilizerInfo("Diluted Orchid Feed", 80, 14, 21)),
                "14-Dec-2026", "10:30 AM", 16,
                "Orchid profile initialized with 16-day drought survival limit.");
    }

    private static void addSample(User user, Plant plant, String date, String time,
                                  int suggestedDeathDays, String advice) {
        plant.setSuggestedDeathDays(suggestedDeathDays);
        plant.setAiAdvice(advice);
        user.addPlan(new Plan(plant, new Reminder(date, time)));
    }
}