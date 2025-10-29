package logic.engine.engineV3;

import dto.FunctionRow;
import dto.HistoryRow;
import dto.ProgramRow;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Unmarshaller;
import logic.debug.DebugContextDto;
import logic.debug.DebugSession;
import logic.execution.ExecutionRunDto;
import logic.execution.ProgramExecutor;
import logic.execution.ProgramExecutorImpl;
import logic.function.Function;
import logic.function.FunctionDto;
import logic.function.ProgramFunctionDto;
import logic.loading.LoadResult;
import logic.mapping.ProgramMapperVersion2;
import logic.program.Program;
import logic.program.ProgramDescription;
import logic.program.ProgramImpl;
import logic.program.ProgramStatistics;
import logic.xmlFileVersion2.SProgram;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static logic.mapping.ProgramMapperVersion2.updateMaxDegreeOfProgram;

public class SystemEngineV3 implements EngineV3 {


    private final Map<String, Program> programs = new HashMap<>();
    private final Map<String, Program> functions = new HashMap<>();
    private final Map<String, ProgramStatistics> programStatistics = new HashMap<>();
    private final ConcurrentHashMap<String, List<HistoryRow>> runsHistory = new ConcurrentHashMap<>();
    private ProgramImpl program;
    private ProgramImpl programFunction;
    private boolean isLoaded;
    private final ConcurrentHashMap<String, Object> userLocks = new ConcurrentHashMap<>();
    private DebugSession debug;

    @Override
    public DebugContextDto startDebug(String username,
                                      String programName,
                                      boolean isProgram,
                                      int degreeOfRun,
                                      Map<String, Long> originalInputs,
                                      long... inputs) {
        if (programName == null) return null;

        Program toRun;

        if (isProgram) {
            Program p = programs.get(programName);
            if (!(p instanceof ProgramImpl progImpl)) return null;
            toRun = progImpl.expand(degreeOfRun, functions);
        } else {
            Program f = functions.get(programName);
            if (!(f instanceof Function fn)) return null;

            Program parent = this.program;
            try {
                String parentName = fn.getProgramParent();
                if (parentName != null) {
                    Program p = programs.get(parentName);
                    if (p != null) parent = p;
                }
            } catch (Exception ignore) {
            }

            toRun = fn.expand(degreeOfRun, functions);
        }

        this.debug = new DebugSession(this.program, toRun, inputs, originalInputs);

        DebugContextDto result = debug.snapshotOnly(inputs);
        if (result != null) {
            result.setUserName(username); // מגדירים את המשתמש כבר בתחילת הדיבאג
        }
        return result;
    }

    @Override
    public DebugContextDto stepOver(String programName,boolean isProgram,long credit) {
        if (debug == null) return null;
        DebugContextDto res= debug.step(credit,functions);
        double averageCredits = 0;
        if(isProgram){
            ProgramStatistics programStatistic =  programStatistics.get(programName);
            averageCredits = programStatistic.calculateNewAverage(res.getCycles());
        }
        res.setAverageCredits(averageCredits);
        return res;
    }

    @Override
    public DebugContextDto resumeUntilEndOrBreakpoint(String programName,boolean isProgram,long credit,long[] originalVars) {
        if (debug == null) return null;

        double averageCredits = 0;

        DebugContextDto last = debug.snapshotOnly(originalVars);
        while (!debug.isFinished()) {
            last = debug.step(credit,functions);
            // breakpoints? כרגע אין
        }
        if(isProgram){
            ProgramStatistics programStatistic =  programStatistics.get(programName);
            averageCredits = programStatistic.calculateNewAverage(last.getCycles());
        }
        last.setAverageCredits(averageCredits);
        return last;
    }


    @Override
    public void stopDebug() {
        this.debug = null;
    }


    @Override
    public LoadResult loadProgramDetails(Path path, String username) {
        // בדיקות קובץ בסיסיות (כמו אצלך)
        if (path == null) {
            return new LoadResult(false, "Error: No path was provided.", 0, 0);
        }
        if (!isXml(path)) {
            return new LoadResult(false, "Error: File must have .xml extension.", 0, 0);
        }
        if (!Files.exists(path)) {
            return new LoadResult(false, "Error: File " + path.getFileName() + " does not exist.", 0, 0);
        }
        if (!Files.isRegularFile(path) || !Files.isReadable(path)) {
            return new LoadResult(false, "Error: File is not a readable regular file.", 0, 0);
        }

        // קורא את הקובץ כ־InputStream ומאציל למתודה למטה (זה יאפשר שימוש גם מה־Servlet)
        try (InputStream in = Files.newInputStream(path)) {
            return loadProgramDetails(in, username);
        } catch (IOException ioe) {
            return new LoadResult(false, "Error: failed reading file: " + ioe.getMessage(), 0, 0);
        }
    }


    public LoadResult loadProgramDetails(InputStream in, String username) throws IOException {
        if (in == null) {
            return new LoadResult(false, "Error: No input stream was provided.", 0, 0);
        }

        final SProgram sProgram;
        try {
            JAXBContext ctx = JAXBContext.newInstance(SProgram.class.getPackageName());
            Unmarshaller um = ctx.createUnmarshaller();

            Object root = um.unmarshal(in);
            sProgram = (root instanceof JAXBElement)
                    ? (SProgram) ((JAXBElement<?>) root).getValue()
                    : (SProgram) root;
        } catch (JAXBException e) {
            return new LoadResult(false, "Error while parsing XML (v2): " + e.getMessage(), 0, 0);
        } catch (ClassCastException e) {
            return new LoadResult(false, "Error: XML root is not S-Program (v2).", 0, 0);
        }

        // אם כבר נטענה בעבר תכנית עם אותו שם – לעצור
        if (programs.containsKey(sProgram.getName())) {
            return new LoadResult(false, "Error: Program with this name already exists.", 0, 0);
        }

        final ProgramImpl mapped;
        try {
            mapped = ProgramMapperVersion2.toProgramImpl(sProgram, username);
        } catch (RuntimeException ex) {
            return new LoadResult(false, "Error while mapping XML to model: " + ex.getMessage(), 0, 0);
        }

        // ולידציה לוגית
        try {
            if (!mapped.validate()) {
                return new LoadResult(false,
                        "Error: Program is not valid (broken/duplicate label, etc.).", 0, 0);
            }
        } catch (RuntimeException ex) {
            return new LoadResult(false, "Error while validating program: " + ex.getMessage(), 0, 0);
        }

        // רפרנסים לפונקציות חיצוניות שכבר קיימות במערכת
        if (mapped.hasInvalidFunctionReferences(functions)) {
            return new LoadResult(false,
                    "Error: Program is not valid, there is a reference to a missing function.", 0, 0);
        }

        // בדיקות פונקציות פנימיות של התוכנית לפני כל הוספה ל־maps הגלובליים
        List<Program> funcs = mapped.getFunctions();
        for (Program f : funcs) {
            if (!(f instanceof Function)) {
                return new LoadResult(false, "Error: Program contains a non-function entry in functions list.", 0, 0);
            }
            Function fn = (Function) f;

            // מניעת כפילות שם פונקציה גלובלית
            if (functions.containsKey(fn.getName())) {
                return new LoadResult(false,
                        "Error: Program invalid — refers to a function that already exists.", 0, 0);
            }

            // ולידציה של רפרנסים בין פונקציות
            if (fn.hasInvalidFunctionReferences(funcs, functions)) {
                return new LoadResult(false,
                        "Error: Program invalid — a function refers to a missing function.", 0, 0);
            }
        }

        // >>> מכאן מותר לשנות state גלובלי (הכול עבר בדיקות) <<<
        updateMaxDegreeOfProgram(mapped, this.functions);

        programs.put(mapped.getName(), mapped);                // הוספה פעם אחת בלבד
        for (Program f : funcs) {
            Function fn = (Function) f;
            functions.put(fn.getName(), fn);
        }

        programStatistics.put(mapped.getName(), new ProgramStatistics(0, 0));

        this.programFunction = mapped;
        this.program = mapped;
        this.isLoaded = true;

        return new LoadResult(true, "Program loaded successfully", 1, funcs.size());
    }


    // עזר קטן (נשאר כמו שהיה אצלך)
    private static boolean isXml(Path p) {
        String name = String.valueOf(p.getFileName()).toLowerCase(Locale.ROOT);
        return name.endsWith(".xml");
    }

    @Override
    public List<ProgramRow> getAllPrograms() {
        List<ProgramRow> result = new ArrayList<>();
        ProgramRow newProgram;
        ProgramStatistics programStatistic;
        for (Program program : programs.values()) {
            programStatistic = programStatistics.get(program.getName());
            //TODO לשנות אפסים
            newProgram = new ProgramRow(program.getName(), program.getUserName(), program.getInstructions().size(), program.calculateMaxDegree(), programStatistic.getRunsNumber(), programStatistic.getCreditsAverage());
            result.add(newProgram);
        }
        return result;
    }

    @Override
    public List<FunctionRow> getAllFunctions() {
        List<FunctionRow> result = new ArrayList<>();
        FunctionRow newFunction;
        for (Program function : functions.values()) {
            Function func = (Function) function;
            newFunction = new FunctionRow(func.getUserString(), func.getProgramParent(), func.getUserName(), func.getInstructions().size(), func.calculateMaxDegree());
            result.add(newFunction);
        }
        return result;
    }

    @Override
    public List<HistoryRow> getUserRunHistory(String user) {
        List<HistoryRow> list = runsHistory.get(user);
        return (list == null) ? new ArrayList<>() : new ArrayList<>(list);
    }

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

    @Override
    public void addProgramRunToHistory(DebugContextDto ctx,
                                       int degree,
                                       String programName,
                                       boolean isProgram,
                                       String architecture) {

        // שם משתמש לבטיחות
        String userName = (ctx.getUserName() != null && !ctx.getUserName().isBlank())
                ? ctx.getUserName()
                : "anonymous";

        synchronized (getUserLock(userName)) {
            List<HistoryRow> results =
                    runsHistory.computeIfAbsent(userName, u -> new ArrayList<>());

            Map<String, Long> vars = ctx.getCurrentVariablesValues();
            long resultY = (vars != null) ? vars.getOrDefault("y", 0L) : 0L;

            String programOrFunction = "Program";
            String displayName = programName;

            if (!isProgram) {
                programOrFunction = "Function";
                Program p = functions.get(programName);
                if (p instanceof Function f) {
                    displayName = f.getUserString();
                }
            }

            HistoryRow row = new HistoryRow(
                    results.size() + 1,           // runNumber
                    programOrFunction,            // "Program"/"Function"
                    programName,                  // technical name
                    architecture,                 // architecture
                    degree,                       // degreeOfRun
                    resultY,                      // Y
                    ctx.getCycles(),              // cycles
                    ctx.getOriginalInput(),       // dense inputs array
                    ctx.getCurrentVariablesValues(), // variables snapshot
                    displayName                   // display name for UI
            );

            results.add(row);

            if(isProgram){
                ProgramStatistics programStatistic =  programStatistics.get(programName);
                programStatistic.updateCreditsAverage(row.getCycles());
        }

        }
    }


    private Object getUserLock(String username) {
        return userLocks.computeIfAbsent(username, u -> new Object());
    }

    @Override
    public ProgramFunctionDto displayProgram(String name, boolean isProgram) {
        if (programFunction == null) {
            return null;
        }

        if (isProgram) {
            Program program = programs.get(name);
            return new ProgramDescription(program, functions);
        } else {
            for (Program function : functions.values()) {
                Function f = (Function) function;
                if (f.getUserString().equals(name)) {
                    return new FunctionDto(function, functions);
                }
            }
        }
        return null;
    }

//    @Override
//    public ProgramFunctionDto expand(int desiredDegreeOfExpand) {
//        ProgramFunctionDto programFunctionDto;
//        Program expandedProgram;
//
//        if(programFunction == null){
//            return  null;
//        }
//
//        if(programFunction instanceof ProgramImpl programImpl){
//            expandedProgram = programImpl.expandProgram(programImpl,desiredDegreeOfExpand);
//        }
//        else{
//            Function function =  (Function) programFunction;
//            expandedProgram = function.expandProgram(desiredDegreeOfExpand, this.program);
//        }
//
//        if(expandedProgram instanceof ProgramImpl)
//            programFunctionDto = new ProgramDescription(expandedProgram);
//        else
//            programFunctionDto = new FunctionDto(expandedProgram, program);
//
//        return programFunctionDto;
//    }

//    @Override
//    public ProgramFunctionDto expand(String programName, boolean isProgramBool, int desiredDegreeOfExpand) {
//        if (programName == null) {
//            return null;
//        }
//
//        Program expandedProgram;
//        ProgramFunctionDto dto;
//
//        if (isProgramBool) {
//            // --- Program ---
//            Program p = programs.get(programName);
//            if (!(p instanceof ProgramImpl progImpl)) {
//                return null; // לא קיים/לא טיפוס נכון
//            }
//
//            // אצלך ה־API: ProgramImpl.expandProgram(ProgramImpl, int)
//            expandedProgram = progImpl.expandProgram(progImpl, desiredDegreeOfExpand);
//
//            // בצד הלקוח את מצפה ל־ProgramDescription שמקבל גם את map הפונקציות
//            dto = new ProgramDescription(expandedProgram, functions);
//
//        } else {
//            // --- Function ---
//            Program funcAsProgram = functions.get(programName);
//            if (!(funcAsProgram instanceof Function fn)) {
//                return null; // לא קיים/לא טיפוס נכון
//            }
//
//            // מוצאים את Program האב לפי שם ההורה של הפונקציה
//            // (יש לך getProgramParent() על Function, ע"פ השימוש ב-FunctionRow)
//            Program parent = null;
//            try {
//                String parentName = fn.getProgramParent();
//                if (parentName != null) {
//                    parent = programs.get(parentName);
//                }
//            } catch (Exception ignore) { /* fallback למצב קודם אם צריך */ }
//
//            // אם לא הצלחנו למצוא תכנית אב, נשתמש ב-this.program (כמו בגרסה הישנה שלך)
//            if (parent == null) {
//                parent = this.program;
//            }
//
//            // אצלך ה־API: Function.expandProgram(int degree, Program parentContext)
//            expandedProgram = fn.expandProgram(desiredDegreeOfExpand, functions);
//
//            // בצד הלקוח את מצפה ל־FunctionDto שמקבל את תכנית האב להפקת InstructionLineDto
//            dto = new FunctionDto(expandedProgram, parent);
//        }
//
//        return dto;
//    }

    @Override
    public ProgramFunctionDto expand(String programName, boolean isProgramBool, int degreeOfExpand) {
        if (programName == null) {
            System.out.println("Expanding program " + programName);
            for(String v: functions.keySet()) {
                System.out.println(v+"="+functions.get(v));
            }
            System.out.println("WHYYYYYYYYYYYYYYYYYYYYYYYYYYY null");
            return null;
        }


        Program expandedProgram;
        ProgramFunctionDto dto;
        Program parent = null;


        if (isProgramBool) {
            // --- Program ---
            Program p = programs.get(programName);
            if (!(p instanceof ProgramImpl progImpl)) {
                return null; // לא קיים/לא טיפוס נכון

            }

            System.out.println(programName+"!@!@!@!@!@!");

            expandedProgram = progImpl.expand(degreeOfExpand, functions);
            } else {
                Program funcAsProgram = functions.get(programName);
                System.out.println(funcAsProgram.getName()+"!@!@!@!@!@!");
                if (!(funcAsProgram instanceof Function fn)) {
                    return null; // לא קיים/לא טיפוס נכון
                }

                // מוצאים את Program האב לפי שם ההורה של הפונקציה
                // (יש לך getProgramParent() על Function, ע"פ השימוש ב-FunctionRow)

                try {
                    String parentName = fn.getProgramParent();
                    if (parentName != null) {
                        parent = programs.get(parentName);
                    }
                } catch (Exception ignore) { /* fallback למצב קודם אם צריך */ }

                // אם לא הצלחנו למצוא תכנית אב, נשתמש ב-this.program (כמו בגרסה הישנה שלך)
                if (parent == null) {
                    parent = this.program;
                }
            expandedProgram = fn.expand(degreeOfExpand, functions);
                System.out.println("EXPAND YESSSSSSSSSSSSSSSS");
                System.out.println(parent.getName()+"!@!@!@!@!@!");
            }


        if (expandedProgram instanceof ProgramImpl)
            dto = new ProgramDescription(expandedProgram, functions);
        else
            dto = new FunctionDto(expandedProgram, functions);


        return dto;
    }



    @Override
    public ExecutionRunDto runProgram(long credits,int desiredDegreeOfExpand, Map<String, Long> originalInputs, String username, String architecture, String programName, boolean isProgramBool,long... input) {
        // ולידציה בסיסית
        if (programName == null) {
            return null;
        }


        long[] original =  new long[input.length];
        for (int i = 0; i < input.length; i++) {
            original[i] = input[i];
        }

        Map<String, Long> safeOriginal = (originalInputs != null) ? originalInputs : java.util.Collections.emptyMap();
        long[] safeInputs = (input != null) ? input : new long[0];

        Program programInContext;
        if (isProgramBool) {
            programInContext = programs.get(programName);
        } else {
            programInContext = functions.get(programName);
        }
        if (programInContext == null) {
            return null;
        }

        Program toRun;
        if (isProgramBool) {
            if (!(programInContext instanceof ProgramImpl progImpl)) {
                return null;
            }
            // אצלך: ProgramImpl.expandProgram(ProgramImpl, int)
            toRun = progImpl.expand(desiredDegreeOfExpand, functions);
        } else {
            if (!(programInContext instanceof Function fn)) {
                return null;
            }
            // למצוא את תכנית האב להרחבת פונקציה
            Program parent = null;
            try {
                String parentName = fn.getProgramParent();
                if (parentName != null) {
                    parent = programs.get(parentName);
                }
            } catch (Exception ignore) { /* fallback למטה */ }
            if (parent == null) {
                parent = this.program; // fallback כמו בגרסאות הישנות שלך
            }
            // אצלך: Function.expandProgram(int degree, Program parentContext)
            toRun = fn.expand(desiredDegreeOfExpand, functions);
        }

        // 3) ריצה בפועל
        // אצלך ה-ProgramExecutorImpl מקבל (originalProgramContext, toRun)
        ProgramExecutor executor = new ProgramExecutorImpl(toRun, functions);

        ExecutionRunDto runResult = executor.run(credits,desiredDegreeOfExpand, 1, safeOriginal, safeInputs);//TODO CREDit

        // 4) הוספה להיסטוריה לפי משתמש (HistoryRow), בסגנון addProgramRunToHistory שלך
        String programOrFunction = "Program";
        String displayName = programName;
        if (!isProgramBool) {
            programOrFunction = "Function";
            if (programInContext instanceof Function func) {
                displayName = func.getUserString(); // שם תצוגה של הפונקציה
            }
        }

        synchronized (getUserLock(username)) {
            List<HistoryRow> results = runsHistory.computeIfAbsent(username, u -> new ArrayList<>());

            HistoryRow currentRunResult = new HistoryRow(
                    results.size() + 1,                 // runNumber
                    programOrFunction,                  // "Program"/"Function"
                    programName,                        // השם הטכני
                    architecture,                       // הארכיטקטורה שנבחרה
                    desiredDegreeOfExpand,              // דרגת הרחבה
                    runResult.getResult(),              // Y
                    runResult.getCycles(),              // cycles (credits שנצרכו)
                    original,                     // קלטים מקוריים בשם
                    runResult.getVariables(),           // מפה של המשתנים בתום הריצה
                    displayName                         // שם לתצוגה (פונקציה: userString)
            );
            results.add(currentRunResult);

            double newAverage = 0;
            if(isProgramBool){
                ProgramStatistics programStatistic =  programStatistics.get(programName);
                programStatistic.updateCreditsAverage(currentRunResult.getCycles());
                newAverage = programStatistic.getCreditsAverage();
            }
            runResult.setAverageCredits(newAverage);
        }

        // 5) תשובה ללקוח
        return runResult;
    }


}
