package logic.instruction;

import logic.execution.ComplexResultRunExecute;
import logic.execution.ExecutionContext;
import logic.program.Program;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ComplexInstruction {
    //List<Instruction> expand(Set<Integer> zUsedNumbers, Set<Integer> usedLabelsNumbers, long instructionNumber, Program program);
    String getInstructionDescription(Map<String, Program> functions);
    void updateDegreeOfExpansion(Program program, Map<String,Program> allFunctions);
    int findDepthOfFunction();
    ComplexResultRunExecute execute(ExecutionContext context, Map<String, Program> functions);
    List<Instruction> expand(Set<Integer> zUsedNumbers, Set<Integer> usedLabelsNumbers, long instructionNumber,  Map<String, Program> functions);
}
