package logic.execution;

import logic.variable.Variable;
import java.util.Map;

public interface ProgramExecutor {

    ExecutionRunDto run(long credits,int degreeOfExpansion, long runNumber,Map<String, Long> originalInputs,long... input);
    Map<Variable, Long> variableState();
}