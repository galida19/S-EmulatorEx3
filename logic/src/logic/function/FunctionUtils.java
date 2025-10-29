package logic.function;

import logic.program.Program;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static logic.expansionContext.ExpansionContext.findFreeZNumber;

public class FunctionUtils {

    public static List<String> splitFunctionArguments(String functionArguments) {
        List<String> arguments = new ArrayList<>();

        boolean isFunction = false;
        String currFunctionArgument="";

        for (int i = 0; i < functionArguments.length(); i++) {
            char c = functionArguments.charAt(i);
            if(c=='('){
                isFunction = true;
                currFunctionArgument = currFunctionArgument + c;
            }
            else if(c==','){
                if(isFunction)
                    currFunctionArgument = currFunctionArgument + c;
                else{
                    arguments.add(currFunctionArgument);
                    currFunctionArgument ="";
                }
            }
            else if(c==')'){
                currFunctionArgument = currFunctionArgument + c;
                isFunction = false;
            }
            else
                currFunctionArgument = currFunctionArgument + c;
        }

        if (!currFunctionArgument.equals(""))
            arguments.add(currFunctionArgument);

        return arguments;

    }



    public static boolean isVariableIsAFunction(String variableName) {
        boolean result = false;
        variableName = variableName.trim();
        if(variableName.startsWith("("))
            result = true;

        return result;
    }

    public static String getFunctionName(String call) {
        if (call == null) return "";
        String s = call.trim();

        if (s.length() < 2 || s.charAt(0) != '(') return s;

        s = s.substring(1);
        int comma = s.indexOf(',');
        int close = s.indexOf(')');

        int end = (comma != -1) ? comma : (close != -1 ? close : s.length());
        return s.substring(0, end).trim();
    }

    public static String getFunctionarguments(String currArgument) {
        String parts[] = currArgument.split(",");
        String functionArguments = "";
        if (parts.length > 1) {
            for (int i = 1; i < parts.length; i++) {
                if (i == parts.length - 1)
                    functionArguments = functionArguments + parts[i].substring(0, parts[i].length() - 1);
                else
                    functionArguments = functionArguments + parts[i] + ",";
            }
        }
        return functionArguments;
    }


    public static String generateNewFunctionArguments(String functionArguments, Set<Integer> zUsedNumbers, Set<Integer> usedLabelsNumbers, Map<String, String> oldAndNew){
        String arguments = "";
        String currVariable = "";
        String newVariable = "";

        boolean isFunction = false;
        boolean isFunctionName = false;
        boolean isArg = true;

        for (int i = 0; i < functionArguments.length(); i++) {
            char c = functionArguments.charAt(i);
            if(c=='('){
                isFunction = true;
                isFunctionName = true;
                isArg = false;
                arguments = arguments + c;
            }
            else if(c==')'){
                isFunction = false;
                if(isArg){
                    if(!currVariable.equals("")){
                        if(oldAndNew.containsKey(currVariable)){
                            newVariable = oldAndNew.get(currVariable);
                        }
                        else{
                            int validZnumber = findFreeZNumber(zUsedNumbers);
                            zUsedNumbers.add(validZnumber);
                            newVariable = "z" + validZnumber;
                            oldAndNew.put(currVariable, newVariable);
                        }
                        arguments = arguments + newVariable + c;
                        currVariable = "";
                    }
                    else
                        arguments = arguments + c;
                }
                else
                    arguments = arguments + c;

                isFunctionName = false;
                isArg = true;
            }
            else if(c==',') {
                if (isFunction) {
                    if (isFunctionName) {
                        isFunctionName = false;
                        isArg = true;
                        arguments = arguments + c;
                    } else {
                        if (oldAndNew.containsKey(currVariable)) {
                            newVariable = oldAndNew.get(currVariable);
                        } else {
                            int validZnumber = findFreeZNumber(zUsedNumbers);
                            zUsedNumbers.add(validZnumber);
                            newVariable = "z" + validZnumber;
                            oldAndNew.put(currVariable, newVariable);
                        }
                        arguments = arguments + newVariable + c;
                        currVariable = "";
                    }
                }
                else
                    arguments = arguments + c;
            }
            else if(isArg){
                currVariable = currVariable + c;
            }
            else
                arguments = arguments + c;
        }

        return arguments;
    }

    public static String generateUserStringFunctionArguments(String functionArguments, Map<String, Program> functions) {
        String result;
        boolean isFunction;

        String userStringFunctionArgument;

        List<String> functionArgs = splitFunctionArguments(functionArguments);
        List<String> newFunctionArguments = new ArrayList<>();

        for (String functionArg : functionArgs) {
            isFunction = isVariableIsAFunction(functionArg);
            if (isFunction) {
                userStringFunctionArgument = FunctionUtils.mapArgument(functionArg, functions);
                newFunctionArguments.add(userStringFunctionArgument);
            } else
                newFunctionArguments.add(functionArg);
        }

        result = String.join(",", newFunctionArguments);

        return result;
    }

    public static String splitArgument(String functionArg, List<Program> functions) {
        String result = "";
        boolean isFunctionName = true;
        boolean isArg = false;
        boolean isFunction = false;
        String functionName = "";

        for (int i = 0; i < functionArg.length(); i++) {
            char c = functionArg.charAt(i);
            if(c=='('){
                isFunctionName = true;
                isFunction = true;
                isArg = false;
                result += c;
            }
            else if(c==','){
                if(isFunction) {
                    if (isFunctionName) {
                        isFunctionName = false;
                        isArg = true;
                        isFunctionName = false;
                        isArg = true;
                        Function currFunction = findFunctionInProgram(functions, functionName);
                        String userStringFunctionName = currFunction.getUserString();
                        result += userStringFunctionName;
                        functionName = "";
                    }
                }
                result += c;
            }
            else if(c==')'){
                if(isFunctionName) {
                    Function currFunction = findFunctionInProgram(functions, functionName);
                    String userStringFunctionName = currFunction.getUserString();
                    result += userStringFunctionName;
                }
                isFunction = false;
                isFunctionName = false;
                isArg = true;
                functionName = "";
                result += c;
            }
            else{
                if(isArg)
                    result += c;
                else
                    functionName += c;
            }
        }
        return result;
    }

    public static Function findFunctionWithUserString(List<Program> functions, String functionName) {
        Function functionToReturn = null;
        for (Program function : functions) {
            if(function instanceof Function f) {
                if(functionName.equals(f.getUserString())) {
                    functionToReturn = f;
                    break;
                }
            }
        }
        return functionToReturn;
    }

    public static Program findFunction(String functionName, List<Program> functions){
        for (Program function : functions) {
            if(function.getName().equals(functionName)){
                return function;
            }
        }
        return null;
    }

    public static int findDepthOfFunction(String functionArguments){
        int depth = 1;

        for(int i=0; i<functionArguments.length(); i++){
            char c = functionArguments.charAt(i);
            if(c=='('){
                depth++;
            }
            else if(c==')'){
                if(i!=functionArguments.length()-1)
                    depth--;
            }
        }
        return depth;
    }


    public static Function findFunctionInProgram(List<Program> functions, String functionName) {
        Function functionToRun = null;
        for (Program function : functions) {
            if(function instanceof Function f) {
                if(functionName.equals(f.getName())) {
                    functionToRun = f;
                    break;
                }
            }
        }
        return functionToRun;
    }

    public static boolean isFunctionExist(String functionName, List<Program> functions){
        for (Program function : functions) {
            if(function.getName().equals(functionName)){
                return true;
            }
        }
        return false;
    }

    public static String mapArgument(String functionArg, Map<String, Program> functions) {
        String result = "";
        boolean isFunctionName = true;
        boolean isArg = false;
        boolean isFunction = false;
        String functionName = "";

        for (int i = 0; i < functionArg.length(); i++) {
            char c = functionArg.charAt(i);
            if(c=='('){
                isFunctionName = true;
                isFunction = true;
                isArg = false;
                result += c;
            }
            else if(c==','){
                if(isFunction) {
                    if (isFunctionName) {
                        isFunctionName = false;
                        isArg = true;
                        isFunctionName = false;
                        isArg = true;
                        Function currFunction = (Function)functions.get(functionName);
                        String userStringFunctionName = currFunction.getUserString();
                        result += userStringFunctionName;
                        functionName = "";
                    }
                }
                result += c;
            }
            else if(c==')'){
                if(isFunctionName) {
                    Function currFunction = (Function)functions.get(functionName);
                    String userStringFunctionName = currFunction.getUserString();
                    result += userStringFunctionName;
                }
                isFunction = false;
                isFunctionName = false;
                isArg = true;
                functionName = "";
                result += c;
            }
            else{
                if(isArg)
                    result += c;
                else
                    functionName += c;
            }
        }
        return result;
    }

}
