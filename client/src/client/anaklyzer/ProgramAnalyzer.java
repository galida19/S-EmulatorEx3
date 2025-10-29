package client.anaklyzer;

import logic.function.ProgramFunctionDto;

import java.util.ArrayList;
import java.util.List;

public class ProgramAnalyzer {

    public static int getProgramDegree(ProgramFunctionDto dto) {
        return dto.getDegree();
    }

    public static int getProgramMaxDegree(ProgramFunctionDto dto) {
        return dto.getMaxDegree();
    }

    public static List<Integer> makeNewExpandOptions(int currentDegree, int maxDegree) {
        List<Integer> newExpandOptions = new ArrayList<>();
        for(int i = currentDegree + 1; i <= maxDegree; i++) {
            newExpandOptions.add(i);
        }
        return newExpandOptions;
    }

    public static List<Integer> makeNewCollapseOptions(int currentDegree, int maxDegree) {
        List<Integer> newCollapseOptions = new ArrayList<>();
        for(int i = 0; i < currentDegree; i++) {
            newCollapseOptions.add(i);
        }
        return newCollapseOptions;
    }

    public static List<String> getProgramVariables(ProgramFunctionDto dto) {
        List<String> variables = new ArrayList<>();
        if(dto == null) return java.util.Collections.emptyList();
        variables = dto.getAllTypeVariablesInOrder();
        return variables;
    }

        public static List<String> getProgramLabels(ProgramFunctionDto dto) {
        List<String> labels = new ArrayList<>();
        if(dto == null) return java.util.Collections.emptyList();
        labels = dto.getLabelNames();
        return labels;
    }

}
