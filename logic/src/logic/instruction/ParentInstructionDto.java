package logic.instruction;

import logic.program.Program;

import java.util.Map;

public class ParentInstructionDto {
    private final String label;
    private final String description;
    private final char type;
    private final long instructionNumber;
    private final int cycles;
    private final String architecture;


    public ParentInstructionDto(Instruction instruction, Map<String, Program> functions) {
        this.label = instruction.getLabel().getLabelName();
        if(instruction instanceof SimpleInstruction simpleInstruction)
            this.description = simpleInstruction.getInstructionDescription();
        else {
            if(instruction instanceof ComplexInstruction complexInstruction)
                this.description = complexInstruction.getInstructionDescription(functions);
            else
                this.description = "";
        }
        this.type = instruction.getInstructionType().getType();
        this.instructionNumber = instruction.getInstructionNumber();
        this.cycles = instruction.cycles();
        this.architecture = instruction.getArchitecture();
    }

    public String getLabel() { return label; }
    public String getDescription() { return description; }
    public char getType() { return type; }
    public long getInstructionNumber() { return instructionNumber; }
    public int getCycles() { return cycles; }
    public String getArchitecture() { return architecture; }

}
