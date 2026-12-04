package hydrabotanica.engine;

public class Plan implements Showable {
    private Plant plant;
    private Reminder reminder;

    public Plan(Plant plant, Reminder reminder) {
        this.plant = plant;
        this.reminder = reminder;
    }

    public Plant getPlant() {
        return plant;
    }

    public Reminder getReminder() {
        return reminder;
    }

    @Override
    public void showPlan() {
        System.out.println("Plan for " + plant.getName() + ":");
        plant.showInfo();
        reminder.showReminder();
    }
}