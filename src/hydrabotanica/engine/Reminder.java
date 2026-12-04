package hydrabotanica.engine;

public class Reminder {
    private String date;
    private String time;
    private boolean waterCutOff;

    public Reminder(String date, String time) {
        this.date = date;
        this.time = time;
        this.waterCutOff = false;
    }

    public String getDate() {
        return date;
    }

    public String getTime() {
        return time;
    }

    public boolean isWaterCutOff() {
        return waterCutOff;
    }

    public void setWaterCutOff(boolean waterCutOff) {
        this.waterCutOff = waterCutOff;
    }

    public void reschedule(String newDate, String newTime) {
        this.date = newDate;
        this.time = newTime;
    }

    public void showReminder() {
        if (waterCutOff) {
            System.out.println("Reminder PAUSED (Water cut off) - originally " + date + " at " + time);
        } else {
            System.out.println("Reminder set for " + date + " at " + time);
        }
    }
}