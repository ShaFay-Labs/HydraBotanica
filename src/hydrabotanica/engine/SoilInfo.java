package hydrabotanica.engine;

public class SoilInfo {
    private String soilType;
    private int qualityScore;
    private int moistureLevel;

    public SoilInfo(String soilType, int qualityScore, int moistureLevel) {
        if (qualityScore < 1 || qualityScore > 100 || moistureLevel < 0 || moistureLevel > 100) {
            throw new InvalidCareInputException("Soil quality (1-100) or moisture (0-100) is out of range.");
        }
        this.soilType = soilType;
        this.qualityScore = qualityScore;
        this.moistureLevel = moistureLevel;
    }

    public String getSoilType() {
        return soilType;
    }

    public int getQualityScore() {
        return qualityScore;
    }

    public int getMoistureLevel() {
        return moistureLevel;
    }

    public void setMoistureLevel(int moistureLevel) {
        if (moistureLevel < 0 || moistureLevel > 100) {
            throw new InvalidCareInputException("Moisture level must be between 0 and 100.");
        }
        this.moistureLevel = moistureLevel;
    }

    public void setQualityScore(int qualityScore) {
        if (qualityScore < 1 || qualityScore > 100) {
            throw new InvalidCareInputException("Soil quality must be between 1 and 100.");
        }
        this.qualityScore = qualityScore;
    }
}