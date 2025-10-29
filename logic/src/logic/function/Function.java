package logic.function;
import logic.instruction.*;
import logic.label.FixedLabel;
import logic.label.Label;
import logic.program.Program;
import logic.program.ProgramImpl;
import logic.variable.Variable;

import java.util.*;

import static logic.expansionContext.ExpansionContext.*;

public class Function implements Program {
    private final String name;
    private final List<Instruction> instructions;
    private final List<Variable> variables;
    private final List<Label> labels;
    private final int degree;
    private final String userString;
    private final String parent;
    private final String userName;

    public Function(String name, String userString, int degree, String parent, String userName) {
        this.name = name;
        instructions = new ArrayList<>();
        labels = new ArrayList<>();
        variables = new ArrayList<>();
        this.degree = degree;
        this.userString = userString;
        this.parent = parent;
        this.userName = userName;
    }


    public String getProgramParent() {
        return parent;
    }

    @Override
    public String getUserName() {
        return userName;
    }

//
//    public Program expandProgram(int degreeOfExpand, Program parentProgram) {
//        Program expandedProgram = this;
//        if (degreeOfExpand == 0)
//            return expandedProgram;
//
//        long instructionNumber;
//        Program nextExpandedProgram;
//        Program programToExpand = expandedProgram;
//        int programDegree = degreeOfExpand;
//
//        while (degreeOfExpand > 0) {
//            nextExpandedProgram = new ProgramImpl(programToExpand.getName(), programDegree, this.userName); //new program
//            Set<Integer> zUsedNumbers, usedLabelsNumbers;
//
//            zUsedNumbers = getUsedNumbersZ(programToExpand.getAllVariables());
//            usedLabelsNumbers = getUsedNumbersLabels(programToExpand.getAllLabels());
//
//            instructionNumber = 1;
//
//            for (Instruction instruction : programToExpand.getInstructions()) {
//                if (instruction instanceof BasicInstruction unexpandableInstruction) {
//                    Instruction newInstruction = unexpandableInstruction.copyWithNumber(instructionNumber);
//                    nextExpandedProgram.addInstruction(newInstruction);
//                    instructionNumber++;
//                } else if (instruction instanceof SyntheticInstruction expandableInstruction) {
//                    List<Instruction> nextInstructions = expandableInstruction.expand(zUsedNumbers, usedLabelsNumbers, instructionNumber);
//
//                    for (Instruction nextInstruction : nextInstructions) {
//                        nextExpandedProgram.addInstruction(nextInstruction);
//                    }
//                    instructionNumber = instructionNumber + nextInstructions.size();
//                } else {
//                    if (instruction instanceof ComplexInstruction complexInstruction) {
//                        Map<String, String> oldAndNew = new HashMap<>();
//                        List<Instruction> nextInstructions = complexInstruction.expand(zUsedNumbers, usedLabelsNumbers, instructionNumber, parentProgram);
//
//                        for (Instruction nextInstruction : nextInstructions) {
//                            nextExpandedProgram.addInstruction(nextInstruction);
//                        }
//                        instructionNumber = instructionNumber + nextInstructions.size();
//                    }
//                }
//            }
//            programToExpand = nextExpandedProgram;
//            degreeOfExpand--;
//        }
//
//        expandedProgram = programToExpand;
//
//        ProgramImpl parentProgramImpl = (ProgramImpl) parentProgram;
//        List<Program> functions = parentProgramImpl.getFunctions();
//        for (Program function : functions) {
//            if (expandedProgram instanceof ProgramImpl expandedProgramImpl)
//                expandedProgramImpl.addFunction(function);
//        }
//        return expandedProgram;
//    }

//    public Program expandProgram(int degreeOfExpand, Program parentProgram) {
//        Program expandedProgram = this;
//        if (degreeOfExpand == 0)
//            return expandedProgram;
//
//        long instructionNumber;
//        Program nextExpandedProgram;
//        Program programToExpand = expandedProgram;
//        int programDegree =  degreeOfExpand;
//
//        while(degreeOfExpand>0){
//            nextExpandedProgram = new ProgramImpl(programToExpand.getName(), programDegree,userName); //new program
//            Set<Integer> zUsedNumbers, usedLabelsNumbers;
//
//            zUsedNumbers = getUsedNumbersZ(programToExpand.getAllVariables());
//            usedLabelsNumbers = getUsedNumbersLabels(programToExpand.getAllLabels());
//
//            instructionNumber = 1;
//
//            for(Instruction instruction : programToExpand.getInstructions()) {
//                if (instruction instanceof BasicInstruction unexpandableInstruction) {
//                    Instruction newInstruction = unexpandableInstruction.copyWithNumber(instructionNumber);
//                    nextExpandedProgram.addInstruction(newInstruction);
//                    instructionNumber++;
//                } else if (instruction instanceof SyntheticInstruction expandableInstruction) {
//                    List<Instruction> nextInstructions = expandableInstruction.expand(zUsedNumbers, usedLabelsNumbers, instructionNumber);
//
//                    for (Instruction nextInstruction : nextInstructions) {
//                        nextExpandedProgram.addInstruction(nextInstruction);
//                    }
//                    instructionNumber = instructionNumber + nextInstructions.size();
//                }
//                else{
//                    if(instruction instanceof ComplexInstruction complexInstruction) {
//                        Map<String,String> oldAndNew = new HashMap<>();
//                        List<Instruction> nextInstructions = complexInstruction.expand(zUsedNumbers, usedLabelsNumbers, instructionNumber, parentProgram);
//
//                        for (Instruction nextInstruction : nextInstructions) {
//                            nextExpandedProgram.addInstruction(nextInstruction);
//                        }
//                        instructionNumber = instructionNumber + nextInstructions.size();
//                    }
//                }
//            }
//            programToExpand = nextExpandedProgram;
//            degreeOfExpand--;
//        }
//
//        expandedProgram = programToExpand;
//
//        ProgramImpl parentProgramImpl = (ProgramImpl) parentProgram;
//        List<Program> functions = parentProgramImpl.getFunctions();
//        for (Program function : functions) {
//            if(expandedProgram instanceof ProgramImpl expandedProgramImpl)
//                expandedProgramImpl.addFunction(function);
//        }
//        return expandedProgram;
//    }

    @Override
    public String getName() {
        return name;
    }


    @Override
    public List<Variable> getAllVariables() {
        return variables;
    }

    @Override
    public List<Label> getAllLabels() {
        return labels;
    }

    @Override
    public List<Instruction> getInstructions() {
        return instructions;
    }


    @Override
    public int calculateMaxDegree() {
        if (instructions == null || instructions.isEmpty()) return 0;
        int max = Integer.MIN_VALUE;
        for (Instruction ins : instructions) {
            int d = ins.getDegreeOfExpansion();
            if (d > max) max = d;
        }
        return max;
    }

    @Override
    public int findMaxDepth() {
        List<Instruction> instructions = this.getInstructions();

        int maxDepth = 0, currentDepth;
        for (Instruction instruction : instructions) {
            if (instruction instanceof ComplexInstruction complexInstruction) {
                currentDepth = complexInstruction.findDepthOfFunction();
                if (currentDepth > maxDepth) {
                    maxDepth = currentDepth;
                }
            }
        }
        return maxDepth;
    }

    public void addInstruction(Instruction instruction) {

        instructions.add(instruction);

        List<Label> allLabels;
        allLabels = instruction.getLabels();
        for (Label label : allLabels) {
            labels.add(label);
        }

        List<Variable> allInputs;
        allInputs = instruction.getVariables();
        for (Variable variable : allInputs) {
            variables.add(variable);
        }
    }

    @Override
    public boolean validate() {
        List<Instruction> instructions = getInstructions();
        if (instructions == null) return false;

        Set<String> seen = new HashSet<>();
        for (int i = 0; i < instructions.size(); i++) {
            Label lbl = instructions.get(i).getLabel();
            String name;
            name = lbl.getLabelName();
            if (!name.isEmpty()) {
                seen.add(name);
            }
        }

        for (Instruction instr : instructions) {
            if (instr instanceof JumpInstruction ji) {
                Label targetLbl = ji.getTargetLabel();
                String target = (targetLbl == null) ? "" : targetLbl.getLabelName();
                if (target.isEmpty()) return false;
                if (!seen.contains(target) && targetLbl != FixedLabel.EXIT) {
                    return false;
                }
            }
        }
        return true;
    }

    public int getDegree() {
        return degree;
    }

    public boolean hasInvalidFunctionReferences(List<Program> functions, Map<String, ? extends Program> allFunctions) {
        boolean isFunctionFound;
        boolean hasInvalidFunctionReferences = false;
        List<Instruction> instructions = this.getInstructions();

        for (Instruction instr : instructions) {
            if (instr instanceof QuoteInstruction quoteInstruction) {
                String functionName = quoteInstruction.getFunctionName();
                isFunctionFound = FunctionUtils.isFunctionExist(functionName, functions);
                if (!isFunctionFound) {
                    if (!allFunctions.containsKey(functionName)) {
                        hasInvalidFunctionReferences = true;
                        break;
                    }
                }
            }
        }
        return hasInvalidFunctionReferences;
    }

    public String getUserString() {
        return userString;
    }


    @Override
    public Program expand(int desiredDegreeOfExpand, Map<String, Program> functions) {
        Program expandedProgram = this;
        if (desiredDegreeOfExpand == 0)
            return expandedProgram;

        long instructionNumber;
        Program nextExpandedProgram;
        Program programToExpand = expandedProgram;
        int programDegree = desiredDegreeOfExpand;

        while (desiredDegreeOfExpand > 0) {
            nextExpandedProgram = new ProgramImpl(programToExpand.getName(), programDegree, this.userName); //new program
            Set<Integer> zUsedNumbers, usedLabelsNumbers;

            zUsedNumbers = getUsedNumbersZ(programToExpand.getAllVariables());
            usedLabelsNumbers = getUsedNumbersLabels(programToExpand.getAllLabels());

            instructionNumber = 1;

            for (Instruction instruction : programToExpand.getInstructions()) {
                if (instruction instanceof BasicInstruction unexpandableInstruction) {
                    Instruction newInstruction = unexpandableInstruction.copyWithNumber(instructionNumber);
                    nextExpandedProgram.addInstruction(newInstruction);
                    instructionNumber++;
                } else if (instruction instanceof SyntheticInstruction expandableInstruction) {
                    List<Instruction> nextInstructions = expandableInstruction.expand(zUsedNumbers, usedLabelsNumbers, instructionNumber);

                    for (Instruction nextInstruction : nextInstructions) {
                        nextExpandedProgram.addInstruction(nextInstruction);
                    }
                    instructionNumber = instructionNumber + nextInstructions.size();
                } else {
                    if (instruction instanceof ComplexInstruction complexInstruction) {
                        List<Instruction> nextInstructions = complexInstruction.expand(zUsedNumbers, usedLabelsNumbers, instructionNumber, functions);

                        for (Instruction nextInstruction : nextInstructions) {
                            nextExpandedProgram.addInstruction(nextInstruction);
                        }
                        instructionNumber = instructionNumber + nextInstructions.size();
                    }
                }
            }
            programToExpand = nextExpandedProgram;
            desiredDegreeOfExpand--;
        }
        expandedProgram = programToExpand;
        return expandedProgram;
    }
}
