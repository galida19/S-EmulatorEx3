// DebugProgramRequest.java
package dto;

import logic.debug.DebugContextDto;
import java.util.Map;

public class DebugProgramRequest {
    private final String programName;
    private final boolean isProgram;
    private final int degreeOfRun;
    private final DebugContextDto debugContext;
    private final Map<String, Long> inputsMap;
    private final long[] inputs;
    private final String architecture;
    private final long credits;

    public DebugProgramRequest(long credits,String programName, boolean isProgram, int degreeOfRun,
                               DebugContextDto debugContext, Map<String, Long> inputsMap, long[] inputs,String architecture) {
        this.programName = programName;
        this.isProgram = isProgram;
        this.degreeOfRun = degreeOfRun;
        this.debugContext = debugContext;
        this.inputsMap = inputsMap;
        this.inputs = inputs;
        this.architecture = architecture;
        this.credits = credits;
    }

    public  String getProgramName() {
        return programName;
    }


    public boolean isProgram() {
        return isProgram;
    }
    public int getDegreeOfRun() {
        return degreeOfRun;
    }

    public DebugContextDto getDebugContext() {
        return debugContext;
    }

    public Map<String, Long> getInputsMap() {
        return inputsMap;
    }
    public long[] getInputs() {
        return inputs;
    }
    public  String getArchitecture() {
        return architecture;
    }
    public long getCredits() {
        return credits;
    }

}
