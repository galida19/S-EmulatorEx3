package logic.debug;


import logic.execution.ComplexResultRunExecute;
import logic.execution.ExecutorImpl;
import logic.instruction.ComplexInstruction;
import logic.instruction.Instruction;
import logic.instruction.SimpleInstruction;
import logic.label.FixedLabel;
import logic.label.Label;
import logic.program.Program;
import logic.variable.Variable;
import logic.variable.VariableImpl;
import logic.variable.VariableType;

import java.util.*;

public class DebugSession {

    private final Program rootProgram;
    private final Program currentProgram;
     private final List<Instruction> instructions;
    private  final long[] originalInputs;
    private List<List<String>> allChanged = new ArrayList<>();

    private final ExecutorImpl context = new ExecutorImpl();
    private int ip = 0;                // instruction pointer (index)
    private int cycles = 0;
    private boolean finished = false;
    Map<String, Long> recentChanges = new HashMap<>();
    LinkedHashMap<String, Long> recenuCurrVars =  new LinkedHashMap<>();
    long recentNextIns;
    int recentPrevCyc;
    long recentPrevIns;

    private final Deque<Snapshot> history = new ArrayDeque<>();

    static public class Snapshot {
        final int ip;
        final int cycles;
        final LinkedHashMap<String, Long> vars;
        final long[] originalInputs;

        public Snapshot(int ip, int cycles, LinkedHashMap<String, Long> vars, long[] inputs) {
            this.ip = ip;
            this.cycles = cycles;
            this.vars = new LinkedHashMap<>(vars);
            this.originalInputs= new long[inputs.length];
            for (int i = 0; i < inputs.length; i++) {
                this.originalInputs[i] = inputs[i];
            }

        }
    }

    public DebugSession(Program rootProgram, Program currentProgram,long[] inputs, Map<String, Long> originalInputs) {


        this.rootProgram = rootProgram;
        this.currentProgram = currentProgram;
        this.instructions = currentProgram.getInstructions();

        this.originalInputs= new long[inputs.length];
        for (int i = 0; i < inputs.length; i++) {
            this.originalInputs[i] = inputs[i];
        }


        if(originalInputs==null) {
            originalInputs = java.util.Collections.emptyMap();
        }

        int i = 0;
        for (Map.Entry<String, Long> e : originalInputs.entrySet()) {
            long val = inputs[i];
            String key = e.getKey();
            int n = Integer.parseInt(key.substring(1));
            Variable target = new VariableImpl(VariableType.INPUT, n);
            context.updateVariable(target, val);
            i++;
        }

        currentProgram.getAllVariables().forEach(v -> {
            if (v != null) {
                if (v.getVariableType() != VariableType.INPUT) {
                    context.updateVariable(v, 0L);
                }
            }
        });
    }


    public DebugContextDto step(long credits,Map<String,Program> functions) {
        if (finished || ip < 0 || ip >= instructions.size()) {
            finished = true;
            return buildDto(0,true,Map.of(), context.getAllVariables(), 0, 0, ip+1, originalInputs);
        }

        LinkedHashMap<String, Long> before = new LinkedHashMap<>(context.getAllVariables());
        history.push(new Snapshot(ip, cycles, before, originalInputs));

        long prevLine = ip + 1;
        Instruction ins = instructions.get(ip);

        Map<String,Long> previousVariablesValues = this.context.getAllVariables();
        int prevCycels;
        Label nextLabel;
        int extraCyclesFromComplex = 0;
        int currentInstructionsCycles;

        if (ins instanceof SimpleInstruction simple) {
            nextLabel = simple.execute(context);
        } else {
            ComplexInstruction complex = (ComplexInstruction) ins;
            ComplexResultRunExecute r = complex.execute(context, functions);
            nextLabel = r.getNextLabel();
            extraCyclesFromComplex += r.getCycles();
        }
        currentInstructionsCycles = ins.cycles() +extraCyclesFromComplex;

        if(extraCyclesFromComplex+ins.cycles()>credits) {
            return buildDto(currentInstructionsCycles,false,recentChanges,recenuCurrVars,recentNextIns,recentPrevCyc,recentPrevIns,originalInputs);
        }
        prevCycels = cycles;
        cycles += ins.cycles() + extraCyclesFromComplex;

        // --- (1) קידום מצביע + סימון סיום כאשר ip עובר את סוף הרשימה ---
        if (nextLabel == FixedLabel.EMPTY) {
            ip++;
            if (ip >= instructions.size()) {   // ← הוסף תנאי זה
                finished = true;
            }
        }
        // --- (2) זיהוי EXIT גם לפי שם (לא רק לפי השוואת ==) ---
        else if (nextLabel == FixedLabel.EXIT ||
                FixedLabel.EXIT.getLabelName().equals(nextLabel.getLabelName())) {
            finished = true;
        } else {
            ip = indexOfLabel(nextLabel.getLabelName());
            if (ip >= instructions.size()) finished = true;
            // אופציונלי: אם התוית עצמה היא EXIT, נסמן סיום:
            if (FixedLabel.EXIT.getLabelName().equals(nextLabel.getLabelName())) {
                finished = true;
            }
        }

        LinkedHashMap<String, Long> after = new LinkedHashMap<>(context.getAllVariables());
        Map<String, Long> changed = diff(before, after);
        List<String> varChanged = new ArrayList<>(changed.keySet());
        allChanged.add(varChanged);

        // --- (3) חישוב nextNumber אחרי שקבענו finished ---
        long nextNumber = finished ? 0 : (ip + 1);


        return buildDto(currentInstructionsCycles,true,changed, after, nextNumber, prevCycels, prevLine, originalInputs);
    }



    public DebugContextDto snapshotOnly(long[] originalVars) {
        for(String v : context.getAllVariables().keySet()) {
            System.out.println(v + "=" + context.getAllVariables().get(v));
        }
        return buildDto(0,true,Map.of(), context.getAllVariables(), currentNextNumber(),0,0L,originalVars);
    }

    public boolean isFinished() { return finished; }

    private int indexOfLabel(String labelName) {
        for (int i = 0; i < instructions.size(); i++) {
            if (instructions.get(i).getLabel().getLabelName().equals(labelName)) return i;
        }
        return instructions.size(); // not found
    }

    private static Map<String, Long> diff(Map<String, Long> before, Map<String, Long> after) {
        Map<String, Long> out = new LinkedHashMap<>();
        System.out.println(before);
        System.out.println(after);
        for (Map.Entry<String, Long> e : after.entrySet()) {
            String k = e.getKey();
            Long a = e.getValue();
            Long b = before.get(k);
            if (!Objects.equals(a, b)) {
                out.put(k, a); // הערך הנוכחי
            }
        }
        return out;
    }


    private long currentNextNumber() {
        if (finished || ip < 0 || ip >= instructions.size()) return 0;
        return ip + 1;
    }

    private DebugContextDto buildDto(int currCyc,boolean isSuccess,Map<String, Long> changedNow,
                                                       LinkedHashMap<String, Long> currentVars,
                                     long nextInstructionNumber,int prevCycels,long prevLine,long[] originalVars) {
        System.out.println("[line] line=" + nextInstructionNumber);
        DebugContextDto dto = new DebugContextDto();
        dto.setPreviousVariablesValues(history.isEmpty() ? Map.of() : history.peek().vars);
        dto.setCurrentVariablesValues(currentVars);
        dto.setChangedVariableNames(new ArrayList<>(changedNow.keySet()));
        dto.setCycles(cycles);
        dto.setNextInstructionNumber(nextInstructionNumber);
        dto.setFinished(finished);
        dto.setPrevCycels(prevCycels);
        dto.setPreviousInstructionNumber(prevLine);
        dto.setOriginalVars(originalVars);
        dto.setSuccess(isSuccess);
        recentChanges = changedNow;
        recenuCurrVars = currentVars;
        recentNextIns = nextInstructionNumber;
        recentPrevIns = prevLine;
        recentPrevCyc = prevCycels;
        dto.setCurrentInstructionsCycles(currCyc);
        return dto;
    }
}
