package logic.loading;

    public class LoadResult {
        private final boolean success;
        private final String message;
        private final int numberOfPrograms;
        private final int numberOfFunctions;

        public LoadResult(boolean success, String message,int numberOfPrograms, int numberOfFunctions) {
            this.success = success;
            this.message = message;
            this.numberOfPrograms = numberOfPrograms;
            this.numberOfFunctions = numberOfFunctions;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public int getNumberOfPrograms() { return numberOfPrograms; }
        public int getNumberOfFunctions() { return numberOfFunctions; }

        @Override
        public String toString() {
            return "LoadResult{success=" + success + ", message='" + message + "'}";
        }
    }

