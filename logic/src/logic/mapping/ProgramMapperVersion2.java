package logic.mapping;

import logic.program.Program;
import logic.xmlFileVersion2.*;

import  logic.function.Function;
import logic.instruction.Instruction;
import logic.instruction.*;
import logic.label.FixedLabel;
import logic.label.Label;
import logic.label.LabelImpl;
import logic.program.ProgramImpl;
import logic.variable.Variable;
import logic.variable.VariableImpl;
import logic.variable.VariableType;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class ProgramMapperVersion2 {
    private static final Pattern LABEL_PATTERN = Pattern.compile("^[lL](\\d+)$");

    private static String t(String s) {
        return (s == null) ? "" : s.trim();
    }

    public static ProgramImpl toProgramImpl(SProgram sProgram,String username) {
        String name = t(sProgram.getName());
        ProgramImpl program = new ProgramImpl(name, 0,username);

        SInstructions sIns = sProgram.getSInstructions();
        List<SInstruction> list = (sIns == null || sIns.getSInstruction() == null)
                ? List.of()
                : sIns.getSInstruction();

        int line = 1;
        for (SInstruction si : list) {
            Instruction ins = mapV2Instruction(si, line);
            program.addInstruction(ins);
            line++;
        }


        SFunctions sFuncs = sProgram.getSFunctions();
        if (sFuncs != null && sFuncs.getSFunction() != null) {
            for (SFunction f : sFuncs.getSFunction()) {
                Program fn = fromSFunctionToProgram(f,name,username);
                if (program instanceof ProgramImpl pi) {
                    pi.addFunction(fn);
                }
            }
        }
        int maxDepth = program.findMaxDepth();

//        for(int i = 0; i < maxDepth; i++) {
//            setMaxDegreeOfExpansionForComplexInstruction(program);
//        }
        return program;
    }

    public static void updateMaxDegreeOfProgram(Program program, Map<String,Program> allFunctions) {
        ProgramImpl programImpl = (ProgramImpl) program;
        int maxDepth = programImpl.findMaxDepth();

        for(int i = 0; i < maxDepth; i++) {
            setMaxDegreeOfExpansionForComplexInstruction(program, allFunctions);
        }
    }

    private static Instruction mapV2Instruction(SInstruction si, int instructionNumber) {
        String cmd = t(si.getName()).toUpperCase();
        Label lineLabel = toLabel(t(si.getSLabel()));
        Variable mainVar = toVariable(t(si.getSVariable()));

        SInstructionArguments args = si.getSInstructionArguments();
        List<SInstructionArgument> argList =
                (args == null || args.getSInstructionArgument() == null)
                        ? List.of()
                        : args.getSInstructionArgument();

        switch (cmd) {
            case "INCREASE" -> {
                requireVar(cmd, mainVar, instructionNumber);
                return new IncreaseInstruction(mainVar, lineLabel, instructionNumber, null);
            }
            case "DECREASE" -> {
                requireVar(cmd, mainVar, instructionNumber);
                return new DecreaseInstruction(mainVar, lineLabel, instructionNumber, null);
            }
            case "NEUTRAL" -> {
                return new NeutralInstruction(mainVar, lineLabel, instructionNumber, null);
            }
            case "ZERO_VARIABLE" -> {
                requireVar(cmd, mainVar, instructionNumber);
                return new ZeroVariableInstruction(mainVar, lineLabel, instructionNumber, null);
            }
            case "GOTO_LABEL" -> {
                Label gotoLabel = toLabel(argValue(argList, "gotoLabel"));
                return new GotoLabelInstruction(mainVar, lineLabel, instructionNumber, gotoLabel, null);
            }
            case "JUMP_NOT_ZERO" -> {
                requireVar(cmd, mainVar, instructionNumber);
                Label jnz = toLabel(argValue(argList, "JNZLabel"));
                return new JumpNotZeroInstruction(mainVar, lineLabel, instructionNumber, jnz, null);
            }
            case "JUMP_ZERO" -> {
                requireVar(cmd, mainVar, instructionNumber);
                Label jz = toLabel(argValue(argList, "JZLabel"));
                return new JumpZeroInstruction(mainVar, lineLabel, instructionNumber, jz, null);
            }
            case "ASSIGNMENT" -> {
                requireVar(cmd, mainVar, instructionNumber);
                Variable target = toVariable(argValue(argList, "assignedVariable"));
                return new AssignmentInstruction(mainVar, lineLabel, instructionNumber, target, null);
            }
            case "CONSTANT_ASSIGNMENT" -> {
                requireVar(cmd, mainVar, instructionNumber);
                long c = parseLongRequired(argValue(argList, "constantValue"), "constantValue", instructionNumber);
                return new ConstantAssignmentInstruction(mainVar, lineLabel, instructionNumber, c, null);
            }
            case "JUMP_EQUAL_CONSTANT" -> {
                requireVar(cmd, mainVar, instructionNumber);
                long c = parseLongRequired(argValue(argList, "constantValue"), "constantValue", instructionNumber);
                Label lbl = toLabel(argValue(argList, "JEConstantLabel"));
                return new JumpEqualConstantInstruction(mainVar, lineLabel, instructionNumber, c, lbl, null);
            }
            case "JUMP_EQUAL_VARIABLE" -> {
                requireVar(cmd, mainVar, instructionNumber);
                Variable v2 = toVariable(argValue(argList, "variableName"));
                Label lbl = toLabel(argValue(argList, "JEVariableLabel"));
                return new JumpEqualVariableInstruction(mainVar, lineLabel, instructionNumber, lbl, v2, null);
            }

            case "QUOTE" -> {
                requireVar(cmd, mainVar, instructionNumber);
                String fnName = getArgRequired(argList, "functionName");
                String fnArgs = getFnArgsNoSpaces(argList);
                return new QuoteInstruction(mainVar, fnName, fnArgs, lineLabel, instructionNumber, null);
            }
            case "JUMP_EQUAL_FUNCTION" -> {
                requireVar(cmd, mainVar, instructionNumber);
                String fnName = getArgRequired(argList, "functionName");
                String fnArgs = getFnArgsNoSpaces(argList);
                Label target = getTargetLabelRequired(argList, "JEFunctionLabel");
                return new JumpEqualFunctionInstruction(mainVar, fnName, fnArgs, lineLabel, target, instructionNumber, null);
            }

            default -> throw new IllegalArgumentException("Unknown instruction '" + cmd + "' at #" + instructionNumber);
        }
    }

    // ----------------------- helpers (v2) -----------------------

    private static void requireVar(String cmd, Variable v, int line) {
        if (v == null) throw new IllegalArgumentException(cmd + " at #" + line + " requires a variable.");
    }

    private static String argValue(List<SInstructionArgument> args, String name) {
        for (SInstructionArgument a : args) {
            if (t(a.getName()).equalsIgnoreCase(name)) {
                return t(a.getValue());
            }
        }
        return "";
    }


    private static String getArgRequired(List<SInstructionArgument> args, String name) {
        String v = argValue(args, name);
        return v;
    }

    private static String getFnArgsNoSpaces(List<SInstructionArgument> args) {
        String s = getArgRequired(args, "functionArguments");
        if (s.indexOf(' ') >= 0)
            throw new IllegalArgumentException("functionArguments must not contain spaces: '" + s + "'");
        return s;
    }

    private static Label getTargetLabelRequired(List<SInstructionArgument> args, String name) {
        String raw = getArgRequired(args, name);
        return toLabel(raw);
    }

    private static long parseLongRequired(String s, String what, int line) {
        String v = t(s);
        if (v.isEmpty())
            throw new IllegalArgumentException("Missing " + what + " at instruction #" + line);
        try {
            return Long.parseLong(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Bad " + what + " '" + v + "' at instruction #" + line);
        }
    }

    private static Variable toVariable(String sVar) {
        String v = t(sVar);
        if (v.isEmpty()) return null;
        char kind = Character.toLowerCase(v.charAt(0));
        int number = (v.length() > 1) ? Integer.parseInt(v.substring(1)) : 0;
        return switch (kind) {
            case 'x' -> new VariableImpl(VariableType.INPUT, number);
            case 'y' -> Variable.RESULT;
            case 'z' -> new VariableImpl(VariableType.WORK, number);
            case '(' -> new VariableImpl(VariableType.FUNCTION, 0);
            default -> throw new IllegalArgumentException("Unknown variable '" + v + "'");
        };
    }

    private static Label toLabel(String sLabel) {
        String label = t(sLabel);
        if (label.isEmpty()) return FixedLabel.EMPTY;
        if ("EXIT".equalsIgnoreCase(label)) return FixedLabel.EXIT;
        int idx = parseLabelNumber(label);
        return new LabelImpl(idx);
    }

    private static int parseLabelNumber(String raw) {
        String s = t(raw);
        Matcher m = LABEL_PATTERN.matcher(s);
        if (!m.matches()) {
            throw new IllegalArgumentException("Bad label '" + raw + "'. Expected format L<digits> (e.g., L34).");
        }
        try {
            return Integer.parseInt(m.group(1));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Label number too large: " + m.group(1));
        }
    }

    private static Program fromSFunctionToProgram(SFunction sFunction, String programParent, String username) {
        String functionName = t(sFunction.getName());
        String userString = t(sFunction.getUserString());

        Program fn = new Function(functionName, userString,0,programParent,username);

        SInstructions ins = sFunction.getSInstructions();
        List<SInstruction> list =
                (ins == null || ins.getSInstruction() == null) ? List.of() : ins.getSInstruction();

        int line = 1;
        for (SInstruction si : list) {
            Instruction mapped = mapV2Instruction(si, line);
            fn.addInstruction(mapped);
            line++;
        }
        return fn;
    }


    private static void setMaxDegreeOfExpansionForComplexInstruction(Program program, Map<String,Program> allFunctions) {
        List<Instruction> instructions = program.getInstructions();
        ProgramImpl programImpl = (ProgramImpl) program;
        List<Program> newFunctions = programImpl.getFunctions();

        for (Program function : newFunctions) {
            List<Instruction> functionInstructions = function.getInstructions();
            for (Instruction instruction : functionInstructions) {
                if(instruction instanceof ComplexInstruction complexInstruction)
                    complexInstruction.updateDegreeOfExpansion(program, allFunctions);
            }
        }

        for (Instruction instruction : instructions) {
            if(instruction instanceof ComplexInstruction complexInstruction)
                complexInstruction.updateDegreeOfExpansion(program, allFunctions);
        }
    }

    public static Program findFunctionByName(List<Program> functions, String name) {
        if (name == null || name.isEmpty() || functions == null) return null;
        for (Program p : functions) {
            if (name.equalsIgnoreCase(t(p.getName()))) {
                return p;
            }
        }
        return null;
    }
}


