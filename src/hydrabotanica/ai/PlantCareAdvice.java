package hydrabotanica.ai;

public class PlantCareAdvice {
    private final String plantName;
    private final String species;
    private final int suggestedDeathDays;
    private final String soilRecommendation;
    private final String fertilizerRecommendation;
    private final String wateringAndWeatherAdvice;
    private final String fullResponse;
    private final boolean fromOnlineApi;

    public PlantCareAdvice(
            String plantName,
            String species,
            int suggestedDeathDays,
            String soilRecommendation,
            String fertilizerRecommendation,
            String wateringAndWeatherAdvice,
            String fullResponse,
            boolean fromOnlineApi
    ) {
        this.plantName = plantName;
        this.species = species;
        this.suggestedDeathDays = Math.max(3, Math.min(180, suggestedDeathDays));
        this.soilRecommendation = soilRecommendation;
        this.fertilizerRecommendation = fertilizerRecommendation;
        this.wateringAndWeatherAdvice = wateringAndWeatherAdvice;
        this.fullResponse = fullResponse;
        this.fromOnlineApi = fromOnlineApi;
    }

    public String getPlantName() {
        return plantName;
    }

    public String getSpecies() {
        return species;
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

    public String getWateringAndWeatherAdvice() {
        return wateringAndWeatherAdvice;
    }

    public String getFullResponse() {
        return fullResponse;
    }

    public boolean isFromOnlineApi() {
        return fromOnlineApi;
    }
}