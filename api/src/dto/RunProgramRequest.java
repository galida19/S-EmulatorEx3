// RunProgramRequest.java
package dto;

import java.util.Map;

public class RunProgramRequest {
    private final String programName;
    private final boolean isProgram;
    private final int degreeOfRun;
    private final Map<String, Long> originalInputs;
    private final long[] inputs;
    private final String architecture;
    private final long credits;

    public RunProgramRequest(long credits,String programName, boolean isProgram, int degreeOfRun, Map<String, Long> inputsMap, long[] inputs, String architecture) {
        this.programName = programName;
        this.isProgram = isProgram;
        this.degreeOfRun = degreeOfRun;
        this.originalInputs = inputsMap;
        this.inputs = inputs;
        this.architecture = architecture;
        this.credits = credits;
    }

    public String getProgramName() {
        return programName;
    }

    public boolean isProgram() {
        return isProgram;
    }

    public int getDegreeOfRun() {
        return degreeOfRun;
    }

    public Map<String, Long> getOriginalInputs() {
        return originalInputs;
    }
    public long[] getInputs() {
        return inputs;
    }
    public String getArchitecture() {
        return  architecture;
    }

    public  long getCredits() {
        return credits;
    }

}
