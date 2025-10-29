package client.utils;


// imports נדרשים:
import javafx.scene.layout.*;
import javafx.scene.control.*;
import javafx.geometry.*;

public class Util {

    public static int getCost(String architecture) {
        if(architecture.equals(ArchitectureType.I.getType())){
            return ArchitectureType.I.getRunCost();
        }
        else if(architecture.equals(ArchitectureType.II.getType())){
            return ArchitectureType.II.getRunCost();
        }
        else if(architecture.equals(ArchitectureType.III.getType())){
            return ArchitectureType.III.getRunCost();
        }
        else
            return ArchitectureType.IV.getRunCost();
    }


    public static Alert wideAlert(Alert.AlertType type, String title, String header, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(header);

        // תוכן עטוף שעובר שורות
        Label lbl = new Label(content);
        lbl.setWrapText(true);
        lbl.setMaxWidth(Double.MAX_VALUE);
        lbl.setAlignment(Pos.TOP_LEFT);
        GridPane.setHgrow(lbl, Priority.ALWAYS);
        GridPane.setVgrow(lbl, Priority.ALWAYS);

        // מכניסים ל־DialogPane
        DialogPane pane = alert.getDialogPane();
        pane.setContent(lbl);

        // גודל "נוח" כברירת מחדל + רספונסיבי
        pane.setPrefWidth(520);               // אפשר להגדיל/להקטין
        pane.setMinHeight(Region.USE_PREF_SIZE);
        pane.setMinWidth(Region.USE_PREF_SIZE);
        alert.setResizable(true);

        // אופציונלי: expandable content ארוך מאוד
        // TextArea ta = new TextArea(content); ta.setWrapText(true); ta.setEditable(false);
        // pane.setExpandableContent(ta); pane.setExpanded(false);

        return alert;
    }

}
