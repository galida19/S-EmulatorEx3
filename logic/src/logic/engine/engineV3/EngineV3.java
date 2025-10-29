package logic.engine.engineV3;

import dto.FunctionRow;
import dto.HistoryRow;
import dto.ProgramRow;
import logic.debug.DebugContextDto;
import logic.execution.ExecutionRunDto;
import logic.function.ProgramFunctionDto;
import logic.loading.LoadResult;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public interface EngineV3 {
    LoadResult loadProgramDetails(Path path,String userName);
    List<ProgramRow> getAllPrograms();
    List<FunctionRow> getAllFunctions();
    List<HistoryRow> getUserRunHistory(String user);
    void addProgramRunToHistory(DebugContextDto ctx,
                           int degree,
                           String programName,
                           boolean isProgram,
                           String architecture);
    ProgramFunctionDto displayProgram(String name, boolean isProgram);
    ProgramFunctionDto expand(String programName, boolean isProgramBool, int desiredDegreeOfExpand);
    ExecutionRunDto runProgram(long credits,int desiredDegreeOfExpand, Map<String, Long> originalInputs, String username, String architecture, String programName, boolean isProgramBool, long... input);
    DebugContextDto startDebug(String username,
                               String programName,
                               boolean isProgram,
                               int degreeOfRun,
                               Map<String, Long> originalInputs,

                               long... inputs);
    DebugContextDto stepOver(String programName,boolean isProgram,long credit);
    DebugContextDto resumeUntilEndOrBreakpoint(String programName,boolean isProgram,long credit,long[] originalVars);
    void stopDebug();
}
