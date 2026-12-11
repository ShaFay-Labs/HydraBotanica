package hydrabotanica.ai;

public class PlantCareAdvice {
    private final int suggestedDeathDays;
    private final String soilRecommendation;
    private final String fertilizerRecommendation;
    private final String wateringRecommendation;
    private final String summary;

    public PlantCareAdvice(
            int suggestedDeathDays,
            String soilRecommendation,
            String fertilizerRecommendation,
            String wateringRecommendation,
            String summary
    ) {
        this.suggestedDeathDays = suggestedDeathDays;
        this.soilRecommendation = soilRecommendation;
        this.fertilizerRecommendation = fertilizerRecommendation;
        this.wateringRecommendation = wateringRecommendation;
        this.summary = summary;
    }

    public int getSuggestedDeathDays() {
        return suggestedDeathDays;
    }

    public String getSoilRecommendation() {
        return soilRecommendation;
    }

    public String getFertilizerRecommendation() {
        return fertilizerRecommendation;
    }

    public String getWateringRecommendation() {
        return wateringRecommendation;
    }

    public String getSummary() {
        return summary;
    }
}