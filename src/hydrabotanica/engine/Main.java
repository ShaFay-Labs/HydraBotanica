package hydrabotanica.engine;

import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        User u1 = new User("ShaFay & SaiF");
        CareController controller = new CareController();

        boolean loaded = controller.getStorageManager().loadData(u1, u1.getNoteHistory());

        if (!loaded) {
            Flower rose = new Flower("Rose", 3);
            Succulent aloe = new Succulent("Aloe Vera", 7);
            HerbPlant mint = new HerbPlant("Mint", 2);

            Plan plan1 = new Plan(rose, new Reminder("25-Oct-2026", "09:00 AM"));
            Plan plan2 = new Plan(aloe, new Reminder("26-Oct-2026", "06:00 PM"));
            Plan plan3 = new Plan(mint, new Reminder("27-Oct-2026", "07:30 AM"));

            u1.addPlan(plan1);
            u1.addPlan(plan2);
            u1.addPlan(plan3);

            User.Note note = u1.new Note("Watering reminder system initialized!");
            note.showNote();
        } else {
            System.out.println("Loaded " + u1.getPlans().size() + " saved plant(s) from hydrabotanica_data.txt");
        }

        controller.refreshAll(u1, false);
        // ...

        SwingUtilities.invokeLater(() -> {
            PlantCareGUI gui = new PlantCareGUI(u1, controller);
            gui.setVisible(true);
        });
    }
}