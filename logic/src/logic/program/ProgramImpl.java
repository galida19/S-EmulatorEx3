package logic.program;

import logic.expansionContext.ExpansionContext;
import logic.function.FunctionUtils;
import logic.instruction.*;

import java.util.*;

import logic.label.FixedLabel;
import logic.variable.Variable;
import logic.label.Label;

import static logic.expansionContext.ExpansionContext.copyFunctions;
import static logic.expansionContext.ExpansionContext.getUsedNumbersZ;


public class ProgramImpl implements Program {

    private final String name;
    private final List<Instruction> instructions;
    private final List<Label> labels;
    private final List<Variable> variables;
    private final int degree;
    private final List<Program> functions;
    private final String ownerName;

    public ProgramImpl(String name, int degree,String ownerName) {
        this.name = name;
        instructions = new ArrayList<>();
        labels = new ArrayList<>();
        variables = new ArrayList<>();
        this.degree = degree;
        functions = new ArrayList<>();
        this.ownerName = ownerName;
    }

    @Override
    public int getDegree() {
        return degree;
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
                if (!seen.contains(target)&& targetLbl != FixedLabel.EXIT) {
                    return false;
                }
            }
        }
        return true;
    }


//    public Program expandProgram(Program programToExpand, int degreeToExpand) {
//
//        if (degreeToExpand <= 0) {
//            return programToExpand;
//        }
//
//        int nextDegree = programToExpand.getDegree() + 1;
//        Program next = expandOnce(programToExpand, nextDegree);
//
//        copyFunctions(programToExpand, next);
//
//        return expandProgram(next, degreeToExpand - 1);
//    }
//
//    public Program expandOnce(Program programToExpand, int nextDegree) {
//        ProgramImpl nextExpandedProgram = new ProgramImpl(programToExpand.getName(), nextDegree,ownerName);
//
//        Set<Integer> zUsedNumbers     = getUsedNumbersZ(programToExpand.getAllVariables());
//        Set<Integer> usedLabelsNumbers = ExpansionContext.getUsedNumbersLabels(programToExpand.getAllLabels());
//
//        long instructionNumber = 1;
//
//        for (Instruction instruction : programToExpand.getInstructions()) {
//
//            if (instruction instanceof BasicInstruction basicInstruction) {
//                Instruction copyIns = basicInstruction.copyWithNumber(instructionNumber);
//                nextExpandedProgram.addInstruction(copyIns);
//                instructionNumber++;
//
//            } else if (instruction instanceof SyntheticInstruction synthInstruction) {
//
//                List<Instruction> expanded =
//                        synthInstruction.expand(zUsedNumbers, usedLabelsNumbers, instructionNumber);
//                for (Instruction inst : expanded) {
//                    nextExpandedProgram.addInstruction(inst);
//                }
//                instructionNumber += expanded.size();
//
//            } else if (instruction instanceof ComplexInstruction complexInstruction) {
//                List<Instruction> expanded =
//                        complexInstruction.expand(zUsedNumbers, usedLabelsNumbers, instructionNumber, programToExpand);
//
//                for (Instruction inst : expanded) {
//                    nextExpandedProgram.addInstruction(inst);
//                }
//                instructionNumber += expanded.size();
//            }
//        }
//
//        return nextExpandedProgram;
//    }


    @Override
    public String getName() { return name; }

    @Override
    public List<Variable> getAllVariables() { return variables; }

    @Override
    public List<Label> getAllLabels() { return labels; }

    @Override
    public List<Instruction> getInstructions() { return instructions; }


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

    public List<Program> getFunctions(){
        return functions;
    }

    public void addFunction(Program function){
        this.functions.add(function);
    }

    @Override
    public int findMaxDepth(){
        List<Instruction> instructions = this.getInstructions();
        List<Program> functions = this.getFunctions();
        int maxDepth = 0, currentDepth;
        for (Instruction instruction : instructions) {
            if(instruction instanceof ComplexInstruction complexInstruction) {
                currentDepth = complexInstruction.findDepthOfFunction();
                if(currentDepth > maxDepth) {
                    maxDepth = currentDepth;
                }
            }
        }

        for(Program function : functions){
            currentDepth = function.findMaxDepth();
            if(currentDepth > maxDepth) {
                maxDepth = currentDepth;
            }
        }
        return maxDepth;
    }

    public boolean hasInvalidFunctionReferences(Map<String, ? extends Program> functions) {
        boolean isFunctionFound;
        boolean hasInvalidFunctionReferences = false;
        List<Instruction> instructions = this.getInstructions();
        List<Program> currProgramFunctions = this.getFunctions();

        for (Instruction instr : instructions) {
            if(instr instanceof QuoteInstruction quoteInstruction){
                String functionName = quoteInstruction.getFunctionName();
                isFunctionFound = FunctionUtils.isFunctionExist(functionName, currProgramFunctions);
                if(!isFunctionFound){
                    if(!functions.containsKey(functionName)){
                        hasInvalidFunctionReferences = true;
                        break;
                    }
                }
            }
        }
        return hasInvalidFunctionReferences;
    }

    @Override
    public String getUserName(){
        return ownerName;
    }

    @Override
    public Program expand(int desiredDegreeOfExpand, Map<String, Program> functions){
        Program expandedProgram = this;
        if (desiredDegreeOfExpand == 0)
            return expandedProgram;

        long instructionNumber;
        Program nextExpandedProgram;
        Program programToExpand = expandedProgram;
        int programDegree =  desiredDegreeOfExpand;

        while(desiredDegreeOfExpand>0){
            nextExpandedProgram = new ProgramImpl(programToExpand.getName(), programDegree, this.ownerName); //new program
            Set<Integer> zUsedNumbers, usedLabelsNumbers;

            zUsedNumbers = getUsedNumbersZ(programToExpand.getAllVariables());
            usedLabelsNumbers = ExpansionContext.getUsedNumbersLabels(programToExpand.getAllLabels());

            instructionNumber = 1;

            for(Instruction instruction : programToExpand.getInstructions()) {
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
                }
                else{
                    if(instruction instanceof ComplexInstruction complexInstruction) {
                        Map<String,String>  oldAndNew = new HashMap<>();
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

        if(expandedProgram instanceof ProgramImpl expandedProgramImpl){
            List<Program> parentFunctions = this.getFunctions();
            for (Program function : parentFunctions) {
                expandedProgramImpl.addFunction(function);
            }
        }

        return expandedProgram;
    }
}
