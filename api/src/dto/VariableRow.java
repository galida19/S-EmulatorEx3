package dto;

public class VariableRow {
    private final String name;
    private final String value;

    public VariableRow(String name, String value) { this.name = name; this.value = value; }
    public String getName() { return name; }
    public String getValue() { return value; }
}
