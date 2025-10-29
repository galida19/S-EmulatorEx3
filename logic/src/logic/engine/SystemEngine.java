//package logic.engine;
//
//import jakarta.xml.bind.JAXBContext;
//import jakarta.xml.bind.JAXBElement;
//import jakarta.xml.bind.JAXBException;
//import jakarta.xml.bind.Unmarshaller;
//import logic.debug.DebugContextDto;
//import logic.debug.DebugSession;
//import logic.function.Function;
//import logic.function.ProgramFunctionDto;
//import logic.program.ProgramDescription;
//import logic.execution.ExecutionRunDto;
//import logic.execution.ProgramExecutor;
//import logic.execution.ProgramExecutorImpl;
//import logic.function.FunctionDto;
//import logic.loading.LoadResult;
//import logic.mapping.ProgramMapperVersion2;
//import logic.program.Program;
//import logic.program.ProgramImpl;
//import logic.xmlFileVersion2.SProgram;
//
//import java.nio.file.Files;
//import java.nio.file.Path;
//import java.util.*;
//
//import static logic.function.FunctionUtils.findFunctionWithUserString;
//
//public class SystemEngine implements Engine {
//    private Program program = null;
//    private boolean isLoaded = false;
//    private final List<ExecutionRunDto> allRuns = new ArrayList<>();
//    private Program programFunction = null;
//    private DebugSession debug = null;
//    private  Map<String, List<ExecutionRunDto>> runsHistory = new HashMap<>();
//
////    @Override
////    public ProgramFunctionDto displayProgram(){
////        if(programFunction == null){
////            return null;
////        }
////
////        if(programFunction instanceof Function)
////            return new FunctionDto(programFunction, program);
////        else
////            return new ProgramDescription(programFunction);
////    }
//
////    @Override
////    public ProgramFunctionDto expand(int desiredDegreeOfExpand) {
////        ProgramFunctionDto programFunctionDto;
////        Program expandedProgram;
////
////        if(programFunction == null){
////            return  null;
////        }
////
////        if(programFunction instanceof ProgramImpl programImpl){
////            expandedProgram = programImpl.expandProgram(programImpl,desiredDegreeOfExpand);
////        }
////        else{
////            Function function =  (Function) programFunction;
////            expandedProgram = function.expandProgram(desiredDegreeOfExpand, this.program);
////        }
////
////        if(expandedProgram instanceof ProgramImpl)
////            programFunctionDto = new ProgramDescription(expandedProgram);
////        else
////            programFunctionDto = new FunctionDto(expandedProgram, program);
////
////        return programFunctionDto;
////    }
//
//    /*@Override
//    public LoadResult loadProgramDetails(Path path) {
//        // בדיקות קובץ
//        if (path == null) {
//            return new LoadResult(false, "Error: No path was provided.");
//        }
//        if (!isXml(path)) {
//            return new LoadResult(false, "Error: File must have .xml extension.");
//        }
//        if (!Files.exists(path)) {
//            return new LoadResult(false, "Error: File " + path.getFileName() + " does not exist.");
//        }
//        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
//            return new LoadResult(false, "Error: File is not a readable regular file.");
//        }
//
//        // Unmarshal לגרסה 2 (SProgram של logic.xmlFileVersion2)
//        final SProgram sProgram;
//        try {
//            JAXBContext ctx = JAXBContext.newInstance(SProgram.class.getPackageName());
//            Unmarshaller um = ctx.createUnmarshaller();
//
//            Object root = um.unmarshal(path.toFile());
//            sProgram = (root instanceof JAXBElement)
//                    ? (SProgram) ((JAXBElement<?>) root).getValue()
//                    : (SProgram) root;
//        } catch (JAXBException e) {
//            return new LoadResult(false, "Error while parsing XML (v2): " + e.getMessage());
//        } catch (ClassCastException e) {
//            return new LoadResult(false, "Error: XML root is not S-Program (v2).");
//        }
//
//        // מיפוי ל־ProgramImpl בעזרת ProgramMapperVersion2
//        final ProgramImpl mapped;
//        try {
//            mapped = ProgramMapperVersion2.toProgramImpl(sProgram,);
//        } catch (RuntimeException ex) {
//            // פה תקבלי הודעות כמו "INCREASE at #7 requires a variable" וכו'
//            return new LoadResult(false, "Error while mapping XML to model: " + ex.getMessage());
//        }
//
//        // ולידציה לוגית של התוכנית (תוויות כפולות/שבורות וכו')
//        try {
//            if (!mapped.validate()) {
//                return new LoadResult(false, "Error: Program is not valid (broken/duplicate label, etc.)");
//            }
//        } catch (RuntimeException ex) {
//            return new LoadResult(false, "Error while validating program: " + ex.getMessage());
//        }
//
//        this.programFunction = mapped;
//        this.program = mapped;
//        this.isLoaded = true;
//        return new LoadResult(true, "Program loaded successfully");
//    }*/
//
//    private static boolean isXml(Path path) {
//        String name = path.getFileName().toString();
//        int dot = name.lastIndexOf('.');
//        if (dot < 0) return false;
//        String ext = name.substring(dot + 1).toLowerCase();
//        return ext.equals("xml");
//    }
//
//    @Override
//    /*public ExecutionRunDto runProgram(int desiredDegreeOfExpand, Map<String, Long> originalInputs, long ... input) {//
//        if (program == null) return null;
//        Program toRun;
//        if(programFunction instanceof ProgramImpl programImpl){
//            toRun = programImpl.expandProgram(programImpl,desiredDegreeOfExpand);
//        }
//        else{
//            Function function =  (Function) programFunction;
//            toRun = function.expandProgram(desiredDegreeOfExpand, this.program);
//        }
//
//        ProgramExecutor executor = new ProgramExecutorImpl(program,toRun);
//        long runNumber = this.allRuns.size() + 1;
//
//        ExecutionRunDto result = executor.run(desiredDegreeOfExpand, runNumber,originalInputs, input);
//        List<ExecutionRunDto> resultsRun = getProgramFunctionRunHistory();
//        int size;
//        size = resultsRun.size() + 1;
//        ExecutionRunDto currentRunResult = new ExecutionRunDto(size, desiredDegreeOfExpand, result.getResult(), input,result.getCycles(),result.getVariables());
//        resultsRun.add(currentRunResult);
//        this.allRuns.add(result);
//        return result;
//    }*/
//
//    @Override
//    public List<ExecutionRunDto> historyDisplay() {
//        return allRuns;
//    }
//
//    @Override
//    public Program getProgram() {
//        return program;
//    }
//
//
//    @Override
//    public void setProgramInContext(String programInContextName){
//        if(programInContextName == null)
//            return;
//        if(programInContextName.equals(program.getName()))
//            this.programFunction = this.program;
//        else{
//            ProgramImpl programImpl = (ProgramImpl) program;
//            List<Program> functions = programImpl.getFunctions();
//
//            Program programInContext = findFunctionWithUserString(functions, programInContextName);
//            this.programFunction = programInContext;
//        }
//    }
//
//    @Override
//    public List<String> getProgramOrFunctionNames(){
//        List<String> programOrFunctionNames = new ArrayList<>();
//        programOrFunctionNames.add(program.getName());
//        ProgramImpl programImpl = (ProgramImpl) program;
//        List<Program> functions = programImpl.getFunctions();
//
//        for (Program function : functions) {
//            Function asFunction = (Function) function;
//            programOrFunctionNames.add(asFunction.getUserString());
//        }
//
//        return programOrFunctionNames;
//    }
//
//    public DebugContextDto startDebug(int desiredDegreeOfExpand,long[] inputs, Map<String, Long> originalInputs) {
//        if (program == null) return null;
//        Program toRun;
//        if(programFunction instanceof ProgramImpl programImpl){
//            toRun = programImpl.expandProgram(programImpl,desiredDegreeOfExpand);
//        }
//        else{
//            Function function =  (Function) programFunction;
//            toRun = function.expandProgram(desiredDegreeOfExpand, this.program);
//        }
//        this.debug = new DebugSession(program, toRun, inputs,originalInputs);
//        return debug.snapshotOnly(inputs);
//    }
//
//    public DebugContextDto stepOver() {
//        if (debug == null) return null;
//        return debug.step();
//    }
//    public DebugContextDto stepBack() {
//        if (debug == null) return null;
//        return debug.stepBack();
//    }
//
//    @Override
//    public DebugContextDto resumeUntilEndOrBreakpoint(long[] originalVars) {
//        if (debug == null) return null;
//        DebugContextDto last = debug.snapshotOnly(originalVars);
//        while (!debug.isFinished()) {
//            last = debug.step();
//            //if (breakpoints != null && breakpoints.contains(last.getNextInstructionNumber())) break;
//        }
//        return last;
//    }
//
//    @Override
//    public void stopDebug() {
//        this.debug = null;
//    }
//
//    @Override
//    public List<ExecutionRunDto> getProgramFunctionRunHistory() {
//        if (programFunction == null) {
//            return Collections.emptyList(); // או לזרוק IllegalStateException, לבחירתך
//        }
//        String key = programFunction.getName();
//        // יוצר רשימה חדשה אם לא קיימת – ובכך לעולם לא מחזיר null
//        return runsHistory.computeIfAbsent(key, k -> new ArrayList<>());
//    }
//
//
//    @Override
//    public void addProgramRunToHistory(DebugContextDto ctx, int degree)
//    {
//        String key = this.programFunction.getName();
//
//        List<ExecutionRunDto> results =
//                runsHistory.computeIfAbsent(key, k -> new LinkedList<>());
//
//        Map<String, Long> variablesValues= ctx.getCurrentVariablesValues();
//        long y = variablesValues.get("y");
//        int runNumber = results.size() + 1;
//        ExecutionRunDto lastRun = new ExecutionRunDto(runNumber, degree, y,ctx.getOriginalInput(), ctx.getCycles(),ctx.getCurrentVariablesValues());
//
//        results.add(lastRun);
//    }
//
//
//}
