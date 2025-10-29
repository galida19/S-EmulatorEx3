package client.main;

import client.utils.constantsClient.ConstantsClient;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainSEmulator extends Application{

        @Override
        public void start(Stage stage) throws Exception {
            Scene scene = new Scene(
                    FXMLLoader.load(getClass().getResource(ConstantsClient.LOGIN_PAGE_FXML_RESOURCE_LOCATION)),
                    370,140
            );
            stage.setTitle("S-Emulator – Login");
            stage.setScene(scene);
            stage.show();
        }

        public static void main(String[] args) {
            launch(args);
        }
    }
