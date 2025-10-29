package logic.debug;

import java.util.*;

/**
 * DTO למצב דיבוג רגעי (אחרי צעד/רזיום אחד).
 * - previousVariablesValues: מצב משתנים לפני הצעד (ל־Step Back/Highlight).
 * - currentVariablesValues: מצב משתנים אחרי הצעד.
 * - changedVariableNames: (אופציונלי) שמות משתנים שהשתנו בצעד הזה.
 * - cycles: סך כל ה־cycles עד הנקודה הזו.
 * - nextInstructionNumber: מספר השורה הבא לביצוע (1-based). 0 = הסתיים.
 * - finished: האם ההרצה הצעדית הסתיימה.
 */
public class DebugContextDto {

    private Map<String, Long> previousVariablesValues;
    private Map<String, Long> currentVariablesValues;
    private List<String> changedVariableNames;
    private int cycles;
    private long nextInstructionNumber;
    private long previousInstructionNumber;
    private boolean finished;
    private int prevCycels;
    private long[] originalInput;
    private String userName;
    private  boolean isSuccess;
    private double averageCredits;
    public int currentInstructionsCycles;

    public DebugContextDto() {
        this.previousVariablesValues = Collections.emptyMap();
        this.currentVariablesValues  = Collections.emptyMap();
        this.changedVariableNames    = Collections.emptyList();
        this.originalInput = new long[0];
        this.cycles = 0;
        this.nextInstructionNumber = 0;
        this.finished = false;
        this.prevCycels = 0;
        this.userName          = "";
        this.averageCredits    = 0;
        this.isSuccess        = false;
    }

    public DebugContextDto(boolean isSuccess,Map<String, Long> prev,
                           Map<String, Long> curr,
                           List<String> changed,
                           int cycles,
                           long nextInstructionNumber,
                           boolean finished,int prevCycels,long previousInstructionNumber,long[] originalInput,String userName) {
        setPreviousVariablesValues(prev);
        setCurrentVariablesValues(curr);
        setChangedVariableNames(changed);
        this.cycles = cycles;
        this.nextInstructionNumber = nextInstructionNumber;
        this.finished = finished;
        this.prevCycels = prevCycels;
        this.previousInstructionNumber = previousInstructionNumber;
        this.originalInput = originalInput;
        this.userName = userName;
        this.averageCredits    = 0;
        this.isSuccess        = isSuccess;
        this.currentInstructionsCycles = 0;

    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    // --- Getters ---

    /** מצב המשתנים לפני הצעד האחרון (יכול להיות ריק בתחילת דיבוג). */
    public Map<String, Long> getPreviousVariablesValues() {
        return previousVariablesValues;
    }

    /** מצב המשתנים אחרי הצעד האחרון. */
    public Map<String, Long> getCurrentVariablesValues() {
        return currentVariablesValues;
    }

    /** שמות המשתנים שהשתנו בצעד האחרון (אם המנוע מחשב את זה; אפשר גם להשאיר ריק ולחשב ב-UI). */
    public List<String> getChangedVariableNames() {
        return changedVariableNames;
    }

    /** סך ה-cycles עד כה. */
    public int getCycles() {
        return cycles;
    }

    /** מספר השורה הבא (1-based) לצביעה/ביצוע; 0 אם הסתיים. */
    public long getNextInstructionNumber() {
        return nextInstructionNumber;
    }

    /** האם ההרצה הצעדית הסתיימה. */
    public boolean isFinished() {
        return finished;
    }

    public long getPreviousInstructionNumber() {
        return previousInstructionNumber;
    }

    public void setPreviousInstructionNumber(long previousInstructionNumber) {
        this.previousInstructionNumber = previousInstructionNumber;
    }

    // --- Setters ---

    public void setPreviousVariablesValues(Map<String, Long> previousVariablesValues) {
        // שומר סדר הוספה (נחמד להצגה עקבית בטבלה)
        this.previousVariablesValues = (previousVariablesValues == null)
                ? Collections.emptyMap()
                : new LinkedHashMap<>(previousVariablesValues);
    }

    public void setCurrentVariablesValues(Map<String, Long> currentVariablesValues) {
        this.currentVariablesValues = (currentVariablesValues == null)
                ? Collections.emptyMap()
                : new LinkedHashMap<>(currentVariablesValues);
    }

    public void setChangedVariableNames(List<String> changedVariableNames) {
        this.changedVariableNames = (changedVariableNames == null)
                ? Collections.emptyList()
                : new ArrayList<>(changedVariableNames);
    }

    public Map<String, Long> getCurrentVariablesValuesMap() {
        return currentVariablesValues;
    }

    public void setCycles(int cycles) {
        this.cycles = cycles;
    }

    public void setPrevCycels(int prevCycels) {
        this.prevCycels = prevCycels;
    }

    public int getPrevCycels() {
        return prevCycels;
    }

    public void setNextInstructionNumber(long nextInstructionNumber) {
        this.nextInstructionNumber = nextInstructionNumber;
    }

    public void setFinished(boolean finished) {
        this.finished = finished;
    }

    public long[] getOriginalInput() {
        return originalInput;
    }

    // --- Utilities (לא חובה) ---

    @Override
    public String toString() {
        return "DebugContextDto{" +
                "prev=" + previousVariablesValues +
                ", curr=" + currentVariablesValues +
                ", changed=" + changedVariableNames +
                ", cycles=" + cycles +
                ", next=" + nextInstructionNumber +
                ", finished=" + finished +
                '}';
    }

    /** בנאי נוח לשימוש שרשרת (אופציונלי) */
    public static Builder builder() { return new Builder(); }
    public static final class Builder {
        private Map<String, Long> prev = Collections.emptyMap();
        private Map<String, Long> curr = Collections.emptyMap();
        private List<String> changed = Collections.emptyList();
        private int cycles;
        private long next;
        private boolean finished;

        public Builder previous(Map<String, Long> m) { this.prev = m; return this; }
        public Builder current(Map<String, Long> m) { this.curr = m; return this; }
        public Builder changed(List<String> c) { this.changed = c; return this; }
        public Builder cycles(int c) { this.cycles = c; return this; }
        //public Builder nextInstruction(long n) { this.next = n; return this; }
        public Builder finished(boolean f) { this.finished = f; return this; }

        /*public DebugContextDto build() {
            return new DebugContextDto(prev, curr, changed, cycles, next, finished);
        }*/
    }

    public void setOriginalVars(long[] originalInput) {
        this.originalInput = originalInput;
    }

    public String getUserName() {
        return userName;
    }

    public boolean isSuccess() {
        return isSuccess;
    }

    public double getAverageCredits() {
        return averageCredits;
    }

    public void setSuccess(boolean success) {
        this.isSuccess=success;
    }

    public void setAverageCredits(double averageCredits) {
        this.averageCredits = averageCredits;
    }

    public int getCurrentInstructionsCycles() {
        return currentInstructionsCycles;
    }

    public void setCurrentInstructionsCycles(int currentInstructionsCycles) {
        this.currentInstructionsCycles = currentInstructionsCycles;
    }

}
