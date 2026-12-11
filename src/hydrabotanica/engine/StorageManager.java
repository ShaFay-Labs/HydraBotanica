package hydrabotanica.engine;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

public class StorageManager {
    private static final String FILE_NAME = "hydrabotanica_data.txt";

    public void saveData(User user, List<String> noteTexts) {
        PrintWriter writer = null;
        try {
            writer = new PrintWriter(new FileWriter(FILE_NAME));
            for (Plan plan : user.getPlans()) {
                Plant p = plan.getPlant();
                SoilInfo s = p.getSoilInfo();
                FertilizerInfo f = p.getFertilizerInfo();
                Reminder r = plan.getReminder();
                writer.println("PLANT|"
                        + p.getSpecies() + "|"
                        + clean(p.getName()) + "|"
                        + p.getDays() + "|"
                        + p.getDaysSinceWatered() + "|"
                        + p.getHealthScore() + "|"
                        + p.isDead() + "|"
                        + p.isWaterCutOff() + "|"
                        + clean(s.getSoilType()) + "|"
                        + s.getQualityScore() + "|"
                        + s.getMoistureLevel() + "|"
                        + clean(f.getFertilizerType()) + "|"
                        + f.getLevelPercent() + "|"
                        + f.getDaysSinceFertilized() + "|"
                        + f.getIntervalDays() + "|"
                        + clean(r.getDate()) + "|"
                        + clean(r.getTime()) + "|"
                        + r.isWaterCutOff() + "|"
                        + p.getSuggestedDeathDays() + "|"
                        + clean(p.getAiAdvice()));
            }
            if (noteTexts != null) {
                for (String note : noteTexts) {
                    writer.println("NOTE|" + clean(note));
                }
            }
        } catch (IOException e) {
            System.out.println("[Storage Error] Could not save data: " + e.getMessage());
        } finally {
            if (writer != null) {
                writer.close();
            }
        }
    }

    public boolean loadData(User user, List<String> loadedNotes) {
        File file = new File(FILE_NAME);
        if (!file.exists()) {
            return false;
        }
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("\\|", -1);
                if (parts.length == 0) continue;
                if ("PLANT".equals(parts[0]) && parts.length >= 18) {
                    String species = parts[1];
                    String name = parts[2];
                    int days = Integer.parseInt(parts[3]);
                    int daysSinceWatered = Integer.parseInt(parts[4]);
                    int healthScore = Integer.parseInt(parts[5]);
                    boolean dead = Boolean.parseBoolean(parts[6]);
                    boolean waterCutOff = Boolean.parseBoolean(parts[7]);
                    SoilInfo soil = new SoilInfo(
                            parts[8],
                            Integer.parseInt(parts[9]),
                            Integer.parseInt(parts[10])
                    );
                    FertilizerInfo fert = new FertilizerInfo(
                            parts[11],
                            Integer.parseInt(parts[12]),
                            Integer.parseInt(parts[13]),
                            Integer.parseInt(parts[14])
                    );
                    Plant plant;
                    if ("Succulent".equalsIgnoreCase(species)) {
                        plant = new Succulent(name, days, daysSinceWatered, soil, fert);
                    } else if ("Herb".equalsIgnoreCase(species)) {
                        plant = new HerbPlant(name, days, daysSinceWatered, soil, fert);
                    } else if ("Foliage".equalsIgnoreCase(species)) {
                        plant = new FoliagePlant(name, days, daysSinceWatered, soil, fert);
                    } else if ("Vegetable".equalsIgnoreCase(species)) {
                        plant = new VegetablePlant(name, days, daysSinceWatered, soil, fert);
                    } else if ("Fern".equalsIgnoreCase(species)) {
                        plant = new FernPlant(name, days, daysSinceWatered, soil, fert);
                    } else if ("Shrub".equalsIgnoreCase(species)) {
                        plant = new ShrubPlant(name, days, daysSinceWatered, soil, fert);
                    } else if ("Vine".equalsIgnoreCase(species)) {
                        plant = new VinePlant(name, days, daysSinceWatered, soil, fert);
                    } else if ("Orchid".equalsIgnoreCase(species)) {
                        plant = new OrchidPlant(name, days, daysSinceWatered, soil, fert);
                    } else {
                        plant = new Flower(name, days, daysSinceWatered, soil, fert);
                    }
                    if (parts.length >= 19 && !parts[18].isBlank()) {
                        plant.setSuggestedDeathDays(Integer.parseInt(parts[18]));
                    }
                    plant.setHealthScore(healthScore);
                    if (dead || waterCutOff) {
                        plant.markDeadAndCutWater("Restored from saved record");
                    }
                    if (parts.length >= 20 && !parts[19].isBlank()) {
                        plant.setAiAdvice(parts[19]);
                    }
                    Reminder reminder = new Reminder(parts[15], parts[16]);
                    reminder.setWaterCutOff(Boolean.parseBoolean(parts[17]));
                    user.getPlans().add(new Plan(plant, reminder));
                } else if ("NOTE".equals(parts[0]) && parts.length >= 2 && loadedNotes != null) {
                    loadedNotes.add(parts[1]);
                }
            }
            return !user.getPlans().isEmpty();
        } catch (Exception e) {
            System.out.println("[Storage Error] Failed to load saved file: " + e.getMessage());
            return false;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                }
            }
        }
    }

    public void deleteSavedFile() {
        File file = new File(FILE_NAME);
        if (file.exists()) {
            file.delete();
        }
    }

    private String clean(String text) {
        return text == null ? "" : text.replace("|", "/").replace("\n", " ").trim();
    }
}