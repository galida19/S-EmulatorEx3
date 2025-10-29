package logic.function;

import logic.instruction.Instruction;
import logic.instruction.InstructionLineDto;
import logic.label.FixedLabel;
import logic.label.Label;
import logic.label.LabelImpl;
import logic.program.Program;
import logic.variable.Variable;
import logic.variable.VariableType;

import java.util.*;

public class FunctionDto implements ProgramFunctionDto{
    private final String programName;
    private final List<InstructionLineDto> instructions;
    private final List<String> inputNames;
    private final List<String> allTypeVariablesInOrder;
    private final List<String> labelNames;
    private final int degree;
    private final int maxDegree;
    private final String userString;


//    public FunctionDto(Program function, Program program) {
//        Function functionToDto = (Function) function;
//
//        this.functionName = function.getName();
//
//        this.inputVariablesInOrder = new ArrayList<>();
//        this.labelsInOrder = new ArrayList<>();
//        this.allVariablesInOrder = new ArrayList<>();
//
//        List<Integer> labelsNumbers = new ArrayList<>();
//        List<Integer> inputVariablesNumbers = new ArrayList<>();
//        List<Integer> workVariablesNumbers = new ArrayList<>();
//
//        List<Variable> allVars = function.getAllVariables();
//        List<Label> labels = function.getAllLabels();
//
//        boolean sawExit = false;
//        boolean sawY = false;
//        int num;
//        for (Label label : labels) {
//            if (label instanceof LabelImpl labelImpl) {
//                num = (labelImpl.getNumber());
//                if (labelsNumbers.contains(num) == false) {
//                    labelsNumbers.add(num);
//                }
//            }
//
//            if (label == FixedLabel.EXIT)
//                sawExit = true;
//        }
//
//        Collections.sort(labelsNumbers);
//        for (Integer number : labelsNumbers) {
//            labelsInOrder.add(("L" + number));
//        }
//
//        if (sawExit)
//            labelsInOrder.add(FixedLabel.EXIT.getLabelName());
//
//
//       // System.out.println(allVars);
//        for (Variable variable : allVars) {
//            if (variable != null) {
//                if (variable.getVariableType() == VariableType.INPUT) {
//                    num = (variable.getNumber());
//                    if (inputVariablesNumbers.contains(num) == false) {
//                        inputVariablesNumbers.add(num);
//                    }
//                }
//                if (variable.getVariableType() == VariableType.WORK) {
//                    num = (variable.getNumber());
//                    if (inputVariablesNumbers.contains(num) == false) {
//                        workVariablesNumbers.add(num);
//                    }
//                }
//                if (variable == Variable.RESULT) {
//                        sawY = true;
//                }
//            }
//        }
//
//            Collections.sort(inputVariablesNumbers);
//            Collections.sort(workVariablesNumbers);
//
//            if (sawY) {
//                allVariablesInOrder.add("y");
//            }
//
//            for (Integer number : inputVariablesNumbers) {
//                inputVariablesInOrder.add(("x" + number));
//                allVariablesInOrder.add(("x" + number));
//            }
//
//            for (Integer number : workVariablesNumbers) {
//                allVariablesInOrder.add(("z" + number));
//            }
//
//            List<Instruction> functionInstruction = function.getInstructions();
//            this.instructions = new ArrayList<>();
//
//            for (Instruction instruction : functionInstruction) {
//                this.instructions.add(new InstructionLineDto(instruction, program));
//            }
//        this.functionDegree = function.getDegree();
//        this.userString = functionToDto.getUserString();
//
//        this.maxDegree = function.calculateMaxDegree();
//        System.out.println(allVariablesInOrder);
//        }

    public FunctionDto(Program function, Map<String,Program> functions) {
        Function functionToDto = (Function) function;

        this.programName = function.getName();

        this.inputNames =  new ArrayList<>();
        this.labelNames = new ArrayList<>();
        this.allTypeVariablesInOrder = new ArrayList<>();

        List<Integer> labelsNumbers = new ArrayList<>();
        List<Integer> inputVariablesNumbers = new ArrayList<>();
        List<Integer> workVariablesNumbers = new ArrayList<>();

        List<Variable> allVars = function.getAllVariables();
        List<Label> labels = function.getAllLabels();

        boolean sawExit = false;
        boolean sawY = false;

        for(Label label : labels) {
            if (label instanceof LabelImpl labelImpl)
                labelsNumbers.add(labelImpl.getNumber());
            if (label == FixedLabel.EXIT)
                sawExit = true;
        }

        Collections.sort(labelsNumbers);
        for(Integer number : labelsNumbers) {
            labelNames.add(("L" + number));
        }

        if (sawExit)
            labelNames.add(FixedLabel.EXIT.getLabelName());


        for(Variable variable : allVars) {
            if(variable!=null){
                if (variable.getVariableType() == VariableType.INPUT) {
                    inputVariablesNumbers.add(variable.getNumber());
                }
                if (variable.getVariableType() == VariableType.WORK) {
                    workVariablesNumbers.add(variable.getNumber());
                }
                if (variable==Variable.RESULT) {
                    sawY = true;
                }
            }
        }

        Collections.sort(inputVariablesNumbers);
        Collections.sort(workVariablesNumbers);

        if(sawY){
            allTypeVariablesInOrder.add("y");
        }

        for(Integer number : inputVariablesNumbers) {
            inputNames.add(("x" + number));
            allTypeVariablesInOrder.add(("x" + number));
        }

        for(Integer number : workVariablesNumbers) {
            allTypeVariablesInOrder.add(("z" + number));
        }

        List<Instruction> functionInstruction = function.getInstructions();
        this.instructions = new ArrayList<>();

        for (Instruction instruction : functionInstruction) {
            this.instructions.add(new InstructionLineDto(instruction, functions));
        }

        this.degree = function.getDegree();
        this.userString = functionToDto.getUserString();

        this.maxDegree = function.calculateMaxDegree();
    }

//    public FunctionDto() {
//        this.instructions = new ArrayList<>();
//        this.inputNames = new ArrayList<>();
//        this.allTypeVariablesInOrder = new ArrayList<>();
//        this.labelNames = new ArrayList<>();
//    }

    @Override
    public List<String>  getAllTypeVariablesInOrder()
    {
        return allTypeVariablesInOrder;
    }

    @Override
    public  String getProgramName() {
        return programName;
    }

    @Override
    public List<String> getInputNames() {
        return inputNames;
    }

    @Override
    public List<String> getLabelNames() {
        return labelNames;
    }

    @Override
    public List<InstructionLineDto> getInstructions() {
        return instructions;
    }

    @Override
    public int getDegree() {
        return degree;
    }

    @Override
    public int getMaxDegree() {
        return maxDegree;
    }

    public String getUserString() {
        return userString;
    }

}
