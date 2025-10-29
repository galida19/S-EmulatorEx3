package logic.function;

import logic.instruction.InstructionLineDto;

import java.util.List;

public interface ProgramFunctionDto {
        String getProgramName();
        List<String> getAllTypeVariablesInOrder();
        List<String> getLabelNames();
        List<InstructionLineDto> getInstructions();
        int getDegree();
        int getMaxDegree();
        List<String> getInputNames();


    }

