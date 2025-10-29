package dto;


import java.util.Objects;

public class ProgramRow {
    private final String name;
    private final String userName;
    private final int instructionsNumber;
    private final int maxDegree;
    private final int runsNumber;
    private final double averageCredits;

    public ProgramRow(String name, String userName, int instructionsNumber, int maxDegree, int runsNumber, double averageCredits) {
        this.name = name;
        this.userName = userName;
        this.instructionsNumber = instructionsNumber;
        this.maxDegree = maxDegree;
        this.runsNumber = runsNumber;
        this.averageCredits = averageCredits;
    }
    public String getName() { return name; }
    public String getUserName() { return userName; }
    public int getInstructionsNumber() { return instructionsNumber; }
    public int getMaxDegree() { return maxDegree; }
    public int getRunsNumber() { return runsNumber; }
    public double getAverageCredits() { return averageCredits; }
    public String getOwnerUserName(){ return userName; }

    public String identityKey() {
        return name; // המפתח הלוגי שלך הוא שם התוכנית
    }

    public boolean equalsContent(ProgramRow other) {
        if (other == null) return false;
        return Objects.equals(name, other.name)
                && Objects.equals(userName, other.userName)
                && instructionsNumber == other.instructionsNumber
                && maxDegree == other.maxDegree
                && runsNumber == other.runsNumber
                && Double.compare(averageCredits, other.averageCredits) == 0;
    }
}
