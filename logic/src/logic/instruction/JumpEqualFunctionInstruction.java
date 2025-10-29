package logic.instruction;

import logic.execution.*;
import logic.function.Function;
import logic.function.FunctionUtils;
import logic.label.FixedLabel;
import logic.label.Label;
import logic.program.Program;
import logic.program.ProgramImpl;
import logic.variable.Variable;
import logic.variable.VariableImpl;
import logic.variable.VariableType;

import java.util.*;

import static logic.expansionContext.ExpansionContext.*;
import static logic.function.FunctionUtils.splitFunctionArguments;
import static logic.mapping.ProgramMapper.toVariable;

public class JumpEqualFunctionInstruction extends AbstractInstruction implements ComplexInstruction{
    private final Label JEFunctionLabel;
    private final String functionName;
    private final String functionArguments;

    public JumpEqualFunctionInstruction(Variable variable, String functionName, String functionArguments, Label JEFunctionLabel, long instructionNumber, Instruction parent) {
        super(InstructionData.JUMP_EQUAL_FUNCTION,variable, instructionNumber,0,InstructionType.SYNTHETIC, parent);
        this.JEFunctionLabel = JEFunctionLabel;
        this.functionName = functionName;
        this.functionArguments = functionArguments;

    }

    public JumpEqualFunctionInstruction(Variable variable, String functionName, String functionArguments, Label label, Label JEFunctionLabel, long instructionNumber, Instruction parent) {
        super(InstructionData.JUMP_EQUAL_FUNCTION, variable, label,instructionNumber,0, InstructionType.SYNTHETIC, parent);
        this.functionName = functionName;
        this.functionArguments = functionArguments;
        this.JEFunctionLabel = JEFunctionLabel;
    }


    @Override
    public String getInstructionDescription(Map<String, Program> functions) {
        String functionUserName = "";

        Function f = (Function) functions.get(functionName);
        if(f!=null)
            functionUserName = f.getUserString();

        if (functionArguments.equals("") || functionArguments == null)
            return ("IF " + getVariable().getRepresentation() + " = " + "(" + functionUserName + ") GOTO " + JEFunctionLabel.getLabelName());
        else {
            String useStringFunctionArguments = FunctionUtils.generateUserStringFunctionArguments(this.functionArguments, functions);
            return ("IF " + getVariable().getRepresentation() + " = " + "(" + functionUserName + "," + useStringFunctionArguments + ") GOTO " + JEFunctionLabel.getLabelName());
        }
    }
    public String getFunctionName() {
        return functionName;
    }

    public String getFunctionArguments() {
        return functionArguments;
    }

//    @Override
//    public List<Instruction> expand(Set<Integer> zUsedNumbers, Set<Integer> usedLabelsNumbers, long instructionNumber, Program program) {
//        List<Instruction> nextInstructions = new ArrayList<>();
//        Instruction newInstruction;
//        int availableZnumber;
//        Variable availableZvariable;
//
//        availableZnumber = findFreeZNumber(zUsedNumbers);
//        zUsedNumbers.add(availableZnumber);
//        //String zVariableName = "z" + availableZnumber;
//        availableZvariable = new VariableImpl(VariableType.WORK, availableZnumber); //z1
//
//        newInstruction = new QuoteInstruction(availableZvariable, this.functionName, this.functionArguments, this.getLabel(),instructionNumber, this); //z1<-Q(x1..)
//        nextInstructions.add(newInstruction);
//        instructionNumber++;
//
//        newInstruction = new JumpEqualVariableInstruction(this.getVariable(), instructionNumber,this.JEFunctionLabel,availableZvariable,this); // IF V = Q(X1..) GOTO L
//        nextInstructions.add(newInstruction);
//
//        return nextInstructions;
//    }

    @Override
    public List<Instruction> expand(Set<Integer> zUsedNumbers, Set<Integer> usedLabelsNumbers, long instructionNumber, Map<String, Program> functions) {
        List<Instruction> nextInstructions = new ArrayList<>();
        Instruction newInstruction;
        int availableZnumber;
        Variable availableZvariable;

        availableZnumber = findFreeZNumber(zUsedNumbers);
        zUsedNumbers.add(availableZnumber);
        availableZvariable = new VariableImpl(VariableType.WORK, availableZnumber); //z1

        newInstruction = new QuoteInstruction(availableZvariable, this.functionName, this.functionArguments, this.getLabel(),instructionNumber, this);
        nextInstructions.add(newInstruction);
        instructionNumber++;

        newInstruction = new JumpEqualVariableInstruction(this.getVariable(),instructionNumber, this.JEFunctionLabel, availableZvariable,  this);
        nextInstructions.add(newInstruction);

        return nextInstructions;
    }

    @Override
    public ComplexResultRunExecute execute(ExecutionContext context, Map<String, Program> functions) {
        int runCycles = 0;

        Function functionToRun = null;
        long functionResult;

        for (Program function : functions.values()) {
            if(function instanceof Function f) {
                if(functionName.equals(f.getName())) {
                    functionToRun = f;
                    break;
                }
            }
        }

        if(functionToRun != null) {
            ProgramExecutor programExecutor = new ProgramExecutorImpl(functionToRun, functions);

            List<String> arguments = FunctionUtils.splitFunctionArguments(functionArguments);
            long [] inputs = new long[arguments.size()];


            InstructionResInfo currArgument;
            for(int i = 0; i < arguments.size(); i++) {
                currArgument = findInputValue(functions,arguments.get(i), context);
                inputs[i] = currArgument.getInput();
                runCycles = runCycles + currArgument.getCycles();
            }

            ExecutionRunDto runDetails = programExecutor.run(-1, 0, 0, null, inputs);

            if(runDetails!=null) {
                functionResult = runDetails.getResult();
                long variableValue = context.getVariableValue(this.getVariable());
                runCycles = runCycles + runDetails.getCycles();
                if(variableValue==functionResult) {
                    return new ComplexResultRunExecute(JEFunctionLabel, runCycles);
                }
            }
        }
        return new ComplexResultRunExecute(FixedLabel.EMPTY, runCycles);
    }



//    @Override
//    public ComplexResultRunExecute execute(ExecutionContext context, Program program)
//    {
//        int runCycles = 0;
//        ProgramImpl programImpl = (ProgramImpl) program;
//        List<Program> functions = programImpl.getFunctions();
//        Function functionToRun = null;
//        long functionResult;
//
//        for (Program function : functions) {
//            if(function instanceof Function f) {
//                if(functionName.equals(f.getName())) {
//                    functionToRun = f;
//                    break;
//                }
//            }
//        }
//
//        if(functionToRun != null) {
//            ProgramExecutor programExecutor = new ProgramExecutorImpl(program,functionToRun);
//
//            List<String> arguments = splitFunctionArguments(functionArguments);
//            long [] inputs = new long[arguments.size()];
//
//
//            InstructionResInfo res;
//            for(int i = 0; i < arguments.size(); i++) {
//                res =  findInputValue(program,arguments.get(i), context);
//                inputs[i] = res.getInput();
//                runCycles += res.getCycles();
//            }
//
//            ExecutionRunDto runDetails = programExecutor.run(0, 0, null,inputs);
//
//            if(runDetails!=null) {
//                functionResult = runDetails.getResult();
//                long variableValue = context.getVariableValue(this.getVariable());
//                runCycles = runDetails.getCycles();
//                if(variableValue==functionResult) {
//                    return new ComplexResultRunExecute(JEFunctionLabel, runCycles);
//                }
//            }
//        }
//
//        return new ComplexResultRunExecute(FixedLabel.EMPTY,runCycles);
//    }

    public static  InstructionResInfo  findInputValue(Map<String, Program> functions, String argument, ExecutionContext context) {
        long result = 0L;
        int cycles = 0;

        // Case 1: simple variable
        if(!FunctionUtils.isVariableIsAFunction(argument)) {
            result = context.getVariableValue(toVariable(argument));
        }
        // Case 2: argument is a function call
        else {
            String funcName = FunctionUtils.getFunctionName(argument);
            String funcArgs = FunctionUtils.getFunctionarguments(argument);

            // Find the function in the program
            Program targetFunction = functions.get(funcName);

            if(targetFunction != null) {
                // Split and evaluate each argument
                List<String> innerArgs = FunctionUtils.splitFunctionArguments(funcArgs);
                long[] inputs = new long[innerArgs.size()];
                for(int i = 0; i < innerArgs.size(); i++) {
                    InstructionResInfo currArgumentResult = findInputValue(functions, innerArgs.get(i), context);
                    inputs[i] = currArgumentResult.getInput();
                    cycles += currArgumentResult.getCycles();
                }

                // Run the function
                ProgramExecutor executor = new ProgramExecutorImpl(targetFunction, functions);

                ExecutionRunDto runDetails = executor.run(-1,0, 0, null,  inputs);
                if(runDetails != null) {
                    result = runDetails.getResult();
                    cycles = cycles + runDetails.getCycles();
                }
            }
        }

        return new  InstructionResInfo(result, cycles);
    }


    public Label getTargetLabel() {
        return JEFunctionLabel;
    }


    @Override
    public Instruction QuoteFunctionExpandHelper(Set<Integer> zUsedNumbers, Set<Integer> usedLabelsNumbers, long instructionNumber, Map<String, String> oldAndNew, Instruction parent) {
        Instruction newInstruction;
        Label label, newLabelImpl, JEFlabel, newJEFlabelImpl;
        Variable variable, newVariableImpl;

        //check label
        label = this.getLabel();
        newLabelImpl = validateOrCreateLabel(label, usedLabelsNumbers, oldAndNew);

        //check variable
        variable = this.getVariable();
        newVariableImpl = validateOrCreateVariable(variable, zUsedNumbers, oldAndNew);

        //check JEF label
        JEFlabel = this.JEFunctionLabel;
        newJEFlabelImpl = validateOrCreateLabel(JEFlabel, usedLabelsNumbers, oldAndNew);

        String newFunctionArguments = FunctionUtils.generateNewFunctionArguments(this.functionArguments, zUsedNumbers, usedLabelsNumbers, oldAndNew);

        newInstruction = new JumpEqualFunctionInstruction(newVariableImpl, this.functionName, newFunctionArguments, newLabelImpl, newJEFlabelImpl, instructionNumber, parent);

        return newInstruction;
    }

    @Override
    public Instruction cloneWithDifferentNumber(long instructionNumber){
        Instruction newInstruction;
        newInstruction = new JumpEqualFunctionInstruction(this.getVariable(), this.functionName, this.functionArguments, this.getLabel(), this.JEFunctionLabel, instructionNumber, this.getParent());
        return newInstruction;
    }


    @Override
    public void updateDegreeOfExpansion(Program program, Map<String,Program> allFunctions) {
        ProgramImpl programImpl = (ProgramImpl) program;
        List<String> functionArguments = FunctionUtils.splitFunctionArguments(this.functionArguments);
        List<Program> functions = programImpl.getFunctions();
        Program currentFunction = findFunctionV3(this.functionName, functions, allFunctions);

        int depth = 1;
        int maxDegreeOfExpansion = Math.max(currentFunction.calculateMaxDegree() + depth, 4);
        int currentMaxDegree;
        boolean isFunctionName = false;

        String currentFunctionName = "";

        if(functionArguments.size()!=0) {
            for(int i=0; i<this.functionArguments.length(); i++){
                char c = this.functionArguments.charAt(i);
                if(c=='('){
                    depth++;
                    isFunctionName = true;
                }
                else if(c==')'){
                    if(isFunctionName){
                        isFunctionName = false;
                        Program currFunction = findFunctionV3(currentFunctionName, functions, allFunctions);
                        currentMaxDegree = currFunction.calculateMaxDegree() + depth;
                        maxDegreeOfExpansion = Math.max(currentMaxDegree, maxDegreeOfExpansion);
                        maxDegreeOfExpansion = Math.max(2 + depth, maxDegreeOfExpansion);
                        currentFunctionName = "";
                    }
                    depth--;
                }
                else if(c==','){
                    if(isFunctionName){
                        isFunctionName = false;
                        Program currFunction = findFunctionV3(currentFunctionName, functions, allFunctions);
                        currentMaxDegree = currFunction.calculateMaxDegree() + depth;
                        maxDegreeOfExpansion = Math.max(currentMaxDegree, maxDegreeOfExpansion);
                        maxDegreeOfExpansion = Math.max(2 + depth, maxDegreeOfExpansion);
                        currentFunctionName = "";
                    }
                }
                else{
                    if(isFunctionName)
                        currentFunctionName = currentFunctionName+c;
                }
            }
        }
        super.setMaxDegreeOfExpansion(maxDegreeOfExpansion);
    }


    public static Program findFunctionV3(String functionName, List<Program> functions, Map<String,Program> allFunctions){
        for (Program function : functions) {
            if(function.getName().equals(functionName)){
                return function;
            }
        }
        return allFunctions.get(functionName);
    }

    @Override
    public int findDepthOfFunction(){
        return FunctionUtils.findDepthOfFunction(this.functionArguments);
    }

    @Override
    public List<Variable> getVariables(){
        Set <String> allVariables = new HashSet<>();
        allVariables.add(this.getVariable().getRepresentation());
        boolean isFunction = false, isFunctionName = false, isArg = true;
        String currFunctionArgument="";
        List<Variable> variablesResult = new ArrayList<>();

        if(this.functionArguments.isEmpty()||this.functionArguments.equals("")){
            variablesResult.add(this.getVariable());
            return variablesResult;
        }

        for (int i = 0; i < this.functionArguments.length(); i++) {
            char c = this.functionArguments.charAt(i);
            if(c=='('){
                isFunction = true;
                isFunctionName = true;
                isArg = false;
            }
            else if(c==','){
                if(isFunction){
                    if(isFunctionName){
                        isFunctionName = false;
                        isArg = true;
                    }
                    else {
                        allVariables.add(currFunctionArgument);
                        currFunctionArgument ="";
                    }
                }
                else {
                    allVariables.add(currFunctionArgument);
                    currFunctionArgument = "";
                }
            }
            else if(c==')'){
                isFunction = false;
                isFunctionName = false;
                isArg = true;
            }
            else if(isArg)
                currFunctionArgument = currFunctionArgument + c;
        }

        if(!currFunctionArgument.equals(""))
            allVariables.add(currFunctionArgument);

        for(String variable : allVariables){
            if(!variable.equals(""))
                variablesResult.add(toVariable(variable));
        }

        return variablesResult;
    }

    @Override
    public List<Label> getLabels(){
        List<Label> allLabels = new ArrayList<>();
        allLabels.add(this.getLabel());
        allLabels.add(JEFunctionLabel);
        return allLabels;
    }
}
