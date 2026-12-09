package thearchis.client.gui;

import javafx.application.Application;
import javafx.stage.Stage;
import thearchis.client.gui.authentication.AuthenticationView;
import thearchis.client.handler.Client;

public class ThearchisApp extends Application {

	@Override
	public void start(Stage primaryStage) {
		Client client = new Client();
		client.startClient();

		AuthenticationView authenticationView = new AuthenticationView(client);
		authenticationView.start(primaryStage);
	}

}