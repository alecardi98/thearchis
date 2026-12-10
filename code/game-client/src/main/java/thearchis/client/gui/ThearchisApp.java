package thearchis.client.gui;

import javafx.application.Application;
import javafx.stage.Stage;
import thearchis.client.handler.Client;

public class ThearchisApp extends Application {

	@Override
	public void start(Stage stage) {
		Client client = new Client();
		client.startClient();

		ViewController viewController = new ViewController(stage, client);
		viewController.start();
	}

}