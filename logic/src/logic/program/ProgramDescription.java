package logic.program;

import java.util.*;

import logic.function.FunctionDto;
import logic.function.ProgramFunctionDto;
import logic.instruction.Instruction;
import logic.instruction.InstructionLineDto;
import logic.label.LabelImpl;
import logic.variable.Variable;
import logic.variable.VariableType;
import logic.label.Label;
import logic.label.FixedLabel;


public class ProgramDescription implements ProgramFunctionDto {
    private final String programName;
    private final List<String> inputNames = new ArrayList<>();
    private final List<String> labelNames = new ArrayList<>();
    private final List<InstructionLineDto> instructions = new ArrayList<>();
    private final int degree;
    private final int maxDegree;
    private final List<String> allTypeVariablesInOrder;
    private final List<FunctionDto> functions;

    public ProgramDescription(Program program, Map<String, Program> functions) {
        this.programName = program.getName();
        this.degree = program.getDegree();
        this.maxDegree = program.calculateMaxDegree();
        allTypeVariablesInOrder = new ArrayList<>();
        this.functions = new ArrayList<>();

        List<Integer> labelsNumbers = new ArrayList<>();
        List<Integer> inputVariablesNumbers = new ArrayList<>();
        List<Integer> workVariablesNumbers = new ArrayList<>();

        boolean sawExit = false;
        int num ;

        LinkedHashSet<String> labelsSet = new LinkedHashSet<>();
        for (Label l : program.getAllLabels()) {
            if (l == null) continue;
            String name = l.getLabelName();
            if (name == null || name.isBlank()) continue;
            if ("EXIT".equalsIgnoreCase(name)) {
                sawExit = true;
            } else if (l instanceof LabelImpl labelImpl) {
                num = labelImpl.getNumber();
                if (labelsNumbers.contains(num) == false) labelsNumbers.add(num);
                labelsSet.add(name);
            }
        }

        Collections.sort(labelsNumbers);


        for(Integer number : labelsNumbers) {
            labelNames.add(("L" + number));
        }

            if (sawExit) {
                this.labelNames.add(FixedLabel.EXIT.getLabelName());
            }

            boolean isY= false;
            LinkedHashSet<String> inputsSet = new LinkedHashSet<>();
            for (Variable v : program.getAllVariables()) {
                if (v != null && v.getVariableType() == VariableType.INPUT) {
                    inputsSet.add(v.getRepresentation().toLowerCase());
                    num = v.getNumber();
                    if (inputVariablesNumbers.contains(num) == false) inputVariablesNumbers.add(num);
                }
                if(v != null && v.getVariableType() == VariableType.WORK){
                    num = v.getNumber();
                    if (workVariablesNumbers.contains(num) == false) workVariablesNumbers.add(num);
                }
                if(v != null && v.getVariableType() == VariableType.RESULT){
                    isY=true;
                }
            }
            this.inputNames.addAll(inputsSet);

        Collections.sort(inputVariablesNumbers);
        Collections.sort(workVariablesNumbers);

        if(isY){
            allTypeVariablesInOrder.add("y");
        }

        for(Integer number : inputVariablesNumbers) {
            allTypeVariablesInOrder.add(("x" + number));
        }

        for(Integer number : workVariablesNumbers) {
            allTypeVariablesInOrder.add(("z" + number));
        }
            List<Instruction> instructions = program.getInstructions();
            for (Instruction instruction : instructions) {
                this.instructions.add(new InstructionLineDto(instruction,functions));//Functions
            }

        ProgramImpl  programImpl = (ProgramImpl) program;
        List<Program> programFunctions = programImpl.getFunctions();

        for (Program function : programFunctions) {
            FunctionDto newFunctionDto = new FunctionDto(function, functions);
            this.functions.add(newFunctionDto);
        }

        }

    public  String getProgramName() {
        return programName;
    }
    public List<String> getInputNames() {
        return inputNames;
    }

    public List<String> getLabelNames() {
        return labelNames;
    }

    public List<InstructionLineDto> getInstructions() {
        return instructions;
    }

    public int getDegree() {
        return degree;
    }

    public int getMaxDegree() {
            return maxDegree;
    }

    public List<String> getAllTypeVariablesInOrder() {
        return allTypeVariablesInOrder;
    }

}
