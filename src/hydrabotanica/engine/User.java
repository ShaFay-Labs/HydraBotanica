package hydrabotanica.engine;

import java.util.ArrayList;
import java.util.List;

public class User {
    private String username;
    private List<Plan> plans;
    private List<String> noteHistory;

    public User(String username) {
        this.username = username;
        this.plans = new ArrayList<>();
        this.noteHistory = new ArrayList<>();
    }

    public String getUsername() {
        return username;
    }

    public List<Plan> getPlans() {
        return plans;
    }

    public List<String> getNoteHistory() {
        return noteHistory;
    }

    public void addPlan(Plan plan) {
        plans.add(plan);
        System.out.println(username + " has added a new plan:");
        plan.showPlan();
    }

    public class Note {
        private String msg;

        public Note(String msg) {
            this.msg = msg;
            if (!noteHistory.contains(msg)) {
                noteHistory.add(msg);
            }
        }

        public void showNote() {
            System.out.println("Note for " + username + ": " + msg);
        }
    }
}