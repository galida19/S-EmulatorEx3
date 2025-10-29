package dto;


import java.util.Map;

public class HistoryRow {
    private final int runNumber;
    private final String programOrFunction; // "Program" או "Function"
    private final String name;              // שם התוכנית/פונקציה
    private final String architectureType;
    private final int degree;
    private final double resultY;
    private final int cycles;
    private long[] inputs;
    private final Map<String,Long> allVariables;
    private final String originalName;

    public HistoryRow(int runNumber, String programOrFunction, String name, String architectureType, int degree, double resultY, int cycles, long[] inputs, Map<String,Long> allVariables, String originalName) {
        this.runNumber = runNumber; this.programOrFunction = programOrFunction; this.name = name;
        this.architectureType = architectureType; this.degree = degree; this.resultY = resultY; this.cycles = cycles;
        this.inputs = inputs; this.allVariables = allVariables; this.originalName = originalName;
    }
    public int getRunNumber() { return runNumber; }
    public String getProgramOrFunction() { return programOrFunction; }
    public String getName() { return name; }
    public String getArchitectureType() { return architectureType; }
    public int getDegree() { return degree; }
    public double getResultY() { return resultY; }
    public int getCycles() { return cycles; }
    public long[] getInputs() { return inputs; }
    public Map<String,Long> getAllVariables() { return allVariables; }
    public String getOriginalName() { return originalName; }
}