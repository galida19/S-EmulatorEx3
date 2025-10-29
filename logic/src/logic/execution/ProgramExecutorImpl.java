package logic.execution;

import logic.instruction.ComplexInstruction;
import logic.instruction.Instruction;
import logic.instruction.SimpleInstruction;
import logic.label.FixedLabel;
import logic.program.Program;
import logic.variable.Variable;
import logic.label.Label;
import logic.variable.VariableImpl;
import logic.variable.VariableType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProgramExecutorImpl implements ProgramExecutor{

    private final Program currentProgram;
    private Map<String, Program> functions;

    private static final boolean DEBUG = true;
    private static void dbg(String msg){ if(DEBUG) System.out.println(msg); }



    public ProgramExecutorImpl(Program programToRun, Map<String, Program> functions) {
        this.currentProgram = programToRun;
        this.functions = functions;
    }


    @Override
    public ExecutionRunDto run(long credits,int degreeOfExpansion, long runNumber,Map<String, Long> originalInputs,long... input) {

         int cycles = 0;

        ExecutorImpl context = new ExecutorImpl();

          if (originalInputs == null) originalInputs = java.util.Collections.emptyMap();
        if (input == null) input = new long[0];


        int i = 0;
//        for (Map.Entry<String, Long> e : originalInputs.entrySet()) {
//            long val = input[i];
//            String key = e.getKey();
//            int n = Integer.parseInt(key.substring(1));
//            Variable target = new VariableImpl(VariableType.INPUT, n);
//            dbg("[RUN] set "+target.getRepresentation()+" = "+val+"  (from originalInputs/index "+i+")");
//            context.updateVariable(target, val);
//            i++;
//        }

        if (!originalInputs.isEmpty()) {
            for (Map.Entry<String, Long> e : originalInputs.entrySet()) {
                long val = (i < input.length ? input[i] : e.getValue());
                String key = e.getKey(); // "x1"
                int n = Integer.parseInt(key.substring(1));
                Variable target = new VariableImpl(VariableType.INPUT, n);
                dbg("[RUN] set "+target.getRepresentation()+" = "+val+"  (from originalInputs/index "+i+")");
                context.updateVariable(target, val);
                i++;
            }
        } else {
            // זה הנתיב הקריטי לקריאות מתוך פונקציות קומפלקס
            for (int k = 0; k < input.length; k++) {
                Variable target = new VariableImpl(VariableType.INPUT, k + 1);
                dbg("[RUN] set "+target.getRepresentation()+" = "+input[k]+"  (from input["+k+"])");
                context.updateVariable(target, input[k]);
            }
        }


        for (Variable v : currentProgram.getAllVariables()) {
            if (v == null) continue;
            if (v.getVariableType() != VariableType.INPUT) {
                context.updateVariable(v, 0L);
            }
        }

        int inputIdx = 0;
        List<Instruction> instructions = currentProgram.getInstructions();
        Label nextLabel;
        ComplexResultRunExecute complexLabel;
        int CreditsCost = 0;

        while (inputIdx >= 0 && inputIdx < instructions.size()) {
            long y = context.getVariableValue(Variable.RESULT);
            int lastCycles = cycles;
            Map<String, Long> variablesValues = context.getAllVariables();

            Instruction instruction = instructions.get(inputIdx);

            if(instruction instanceof SimpleInstruction simple)
            {
                nextLabel = simple.execute(context);
            }
            else {//complex
                ComplexInstruction complex =  (ComplexInstruction) instruction;
                complexLabel = complex.execute(context,functions);
                nextLabel = complexLabel.getNextLabel();
                cycles = cycles + complexLabel.getCycles();
            }

            cycles = cycles + instruction.cycles();

            if(credits<cycles && credits!=-1){
                //NOT ENOUGH CREDITS
                return new ExecutionRunDto(false, runNumber, degreeOfExpansion, y, input, lastCycles, variablesValues);
            }

            if (nextLabel == FixedLabel.EMPTY) {
                inputIdx++;
            }
            else if (nextLabel != FixedLabel.EXIT) {
                inputIdx = 0;
                for (Instruction instruction2 : instructions) {
                    if (instruction2.getLabel().getLabelName().equals(nextLabel.getLabelName())) {
                        break;
                    } else
                        inputIdx++;
                }
            } else if (nextLabel == FixedLabel.EXIT) {
                break;
            }

        }
        //System.out.println("cycles: " + cycles);
        long y = context.getVariableValue(Variable.RESULT);
        LinkedHashMap<String, Long> variablesValues = context.getAllVariables();
        dbg("[RUN] END: y="+y+" cycles="+cycles+" vars="+variablesValues);
        ExecutionRunDto result = new ExecutionRunDto(true,runNumber, degreeOfExpansion, y, input, cycles,variablesValues);
        return result;

    }

    private static int getNextLabelIndex(List<Instruction> instructions,String labelName) {
        int i=0;
        for ( i = 0; i < instructions.size(); i++) {
            Instruction instruction = instructions.get(i);
                    String name = instruction.getLabel().getLabelName();
                    if(labelName.equals(name)) {
                        return i;
                    }

        }
        return i;
    }


    @Override
    public Map<Variable, Long> variableState() {
        return Map.of();
    }
}
