package dto;

public class UserRow {
    private String name;
    private int programsNumber;
    private int functionsNumber;
    private long credits;
    private long usedCredits;
    private int runsNumber;

    public UserRow(String name, int programsNumber, int functionsNumber, long credits, long usedCredits, int runsNumber) {
        this.name = name; this.programsNumber = programsNumber; this.functionsNumber = functionsNumber;
        this.credits = credits; this.usedCredits = usedCredits; this.runsNumber = runsNumber;
    }

    public UserRow(String name){
        this.name = name;
        this.programsNumber = 0;
        this.functionsNumber = 0;
        this.credits = 0;
        this.usedCredits = 0;
        this.runsNumber = 0;
    }

    public String getName() { return name; }
    public int getProgramsNumber() { return programsNumber; }
    public int getFunctionsNumber() { return functionsNumber; }
    public long getCredits() { return credits; }
    public long getUsedCredits() { return usedCredits; }
    public int getRunsNumber() { return runsNumber; }

    public void setCredits(long credits) {
        this.credits=credits;
    }

    public void setUsedCredits(long usedCredits) {
        this.usedCredits=usedCredits;
    }

    public void setRunsNumber(int runsNumber) {
        this.runsNumber=runsNumber;
    }


    public void setProgramsNumber(int programsNumber) {
        this.programsNumber=programsNumber;
    }

    public void setName(String name) {
        this.name=name;
    }

    public void setFunctionsNumber(int functionsNumber) {
        this.functionsNumber=functionsNumber;
    }

    public void updateRunsNumber() {
        this.runsNumber++;
    }

    public void addPrograms(int delta) { this.programsNumber += delta; }
    public void addFunctions(int delta) { this.functionsNumber += delta; }
    public synchronized void updateUsedCredits(long delta) {
        this.usedCredits += delta;
    }
}
