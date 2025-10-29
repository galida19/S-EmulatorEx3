//package logic.engine;
//
//import logic.debug.DebugContextDto;
//import logic.execution.ExecutionRunDto;
//import logic.function.ProgramFunctionDto;
//import logic.loading.LoadResult;
//import logic.program.Program;
//
//import java.nio.file.Path;
//import java.util.List;
//import java.util.Map;
//
//public interface Engine {
//    //LoadResult loadProgramDetails(Path path);
//    //ProgramFunctionDto displayProgram();
//    //ProgramFunctionDto expand(int desiredDegreeOfExpand);
//    ExecutionRunDto runProgram(int desiredDegreeOfExpand, Map<String, Long> originalInputs, long ... input);
//    List<ExecutionRunDto> historyDisplay();
//    Program getProgram();
//    void setProgramInContext(String programInContextName);
//    List<String> getProgramOrFunctionNames();
//    DebugContextDto startDebug(int degreeOfRun, long[] inputs,Map<String, Long> originalInputs);
//    DebugContextDto stepOver();
//    void stopDebug();
//    DebugContextDto resumeUntilEndOrBreakpoint(long[] originalVars);
//    List<ExecutionRunDto> getProgramFunctionRunHistory();
//    void addProgramRunToHistory(DebugContextDto ctx, int degreeOfRun);
//    DebugContextDto stepBack();
//}
