package logic.instruction;

import logic.label.Label;
import logic.program.Program;
import logic.variable.Variable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class InstructionLineDto {

    private final long lineNumber;
    private final char type;
    private final String label;
    private final int cycles;
    private final String instructionDescription;
    private final List<ParentInstructionDto> parentInstruction;
    private final List<String> allVariables;
    private final List<String> allLabels;
    private final String architecture;

//    public InstructionLineDto(Instruction ins, Program program) {
//        lineNumber = ins.getInstructionNumber();
//        type = ins.getInstructionType().getType();
//        cycles = ins.cycles();
//        label = ins.getLabel().getLabelName();
//        parentInstruction = buildLineage(ins, program);
//
//        if(ins instanceof SimpleInstruction simpleInstruction)
//            this.instructionDescription = simpleInstruction.getInstructionDescription();
//        else {
//            if(ins instanceof ComplexInstruction complexInstruction){
//                this.instructionDescription = complexInstruction.getInstructionDescription(program);
//            }
//            else
//                this.instructionDescription = "";
//        }
//
//        allVariables = new ArrayList<>();
//        List<Variable> variables = ins.getVariables();
//
//        for (Variable variable : variables) {
//            if(variable!=null)
//            {
//                allVariables.add(variable.getRepresentation());
//            }
//        }
//
//        allLabels = new ArrayList<>();
//        List<Label> labels = ins.getLabels();
//
//        for (Label label : labels) {
//            if(label!=null)
//            allLabels.add(label.getLabelName());
//        }
//
//        this.architecture = ins.getArchitecture();
//    }

    public InstructionLineDto(Instruction instruction, Map<String, Program> functions) {
        this.label = instruction.getLabel().getLabelName();
        if(instruction instanceof SimpleInstruction simpleInstruction)
            this.instructionDescription = simpleInstruction.getInstructionDescription();
        else {
            if(instruction instanceof ComplexInstruction complexInstruction){
                this.instructionDescription = complexInstruction.getInstructionDescription(functions);
            }
            else
                this.instructionDescription = "";
        }
        this.type = instruction.getInstructionType().getType();
        this.lineNumber = instruction.getInstructionNumber();

        this.cycles = instruction.cycles();
        this.parentInstruction = new ArrayList<>();
        Instruction parent;
        parent = instruction.getParent();
        while(parent != null){
            this.parentInstruction.add(new ParentInstructionDto(parent, functions));
            parent = parent.getParent();
        }

        List<Label> Labels = instruction.getLabels();
        this.allLabels = new ArrayList<>();

        for(Label label : Labels){
            if(label!=null)
                this.allLabels.add(label.getLabelName());
        }

        List<Variable> Variables = instruction.getVariables();
        this.allVariables = new ArrayList<>();

        for(Variable variable : Variables){
            if(variable!=null)
                this.allVariables.add(variable.getRepresentation());
        }

        this.architecture = instruction.getArchitecture();
    }

//    private static List<ParentInstructionDto> buildLineage(Instruction ins,Program program) {
//        List<ParentInstructionDto> list = new ArrayList<>();
//        Instruction p = ins.getParent();
//        while (p != null) {
//            list.add(new ParentInstructionDto(p, functions));
//            p = p.getParent();
//        }
//        return list;
//    }

    public  List<String> getAllVariables() {
        return allVariables;
    }

    public List<String> getAllLabels() {
        return allLabels;
    }

    public String getInstructionDescription() { return instructionDescription; }
    public long getLineNumber() { return lineNumber; }
    public char getType() { return type; }
    public int getCycles() { return cycles; }
    public String getLabel() { return label; }
    public List<ParentInstructionDto> getParentListInstruction() { return parentInstruction; }
    public  String getArchitecture() { return architecture; }
}

