package dto;

import java.util.Objects;

public class FunctionRow {
    private final String name;
    private final String programName;
    private final String userName;
    private final int instructionsNumber;
    private final int maxDegree;

    public FunctionRow(String name, String programName, String userName, int instructionsNumber, int maxDegree) {
        this.name = name;
        this.programName = programName;
        this.userName = userName;
        this.instructionsNumber = instructionsNumber;
        this.maxDegree = maxDegree;
    }
    public String getName() { return name; }
    public String getProgramName() { return programName; }
    public String getUserName() { return userName; }
    public int getInstructionsNumber() { return instructionsNumber; }
    public int getMaxDegree() { return maxDegree; }
    public String getOwnerUserName() {return userName;}

    public String identityKey() {
        return name; // המפתח הלוגי שלך הוא שם הפונקציה
    }

    public boolean equalsContent(FunctionRow other) {
        if (other == null) return false;
        return Objects.equals(name, other.name)
                && Objects.equals(programName, other.programName)
                && Objects.equals(userName, other.userName)
                && instructionsNumber == other.instructionsNumber
                && maxDegree == other.maxDegree;
    }
}
