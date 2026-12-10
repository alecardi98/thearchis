package thearchis.client.gui.views;

import java.net.URL;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import thearchis.client.handler.Client;

public class MainMenuView {

	private static final String CSS_PATH = "/css/theme.css";
	private static final String LOGO_PATH = "/images/logo.png";

	private final Client client;
	private final Stage stage;

	private Button findMatchButton;
	private Button collectionButton;
	private Button decksButton;
	private Button shopButton;
	private Button logoutButton;
	private double fixedX;
	private double fixedY;
	private boolean positionLocked;

	public MainMenuView(Stage stage, Client client) {
		this.stage = stage;
		this.client = client;
	}

	public void start() {
		positionLocked = false;

		stage.setTitle("Thearchis®");
		stage.setResizable(false);

		Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();

		VBox headerBox = new VBox(8);
		headerBox.setAlignment(Pos.CENTER);
		URL logoUrl = getClass().getResource(LOGO_PATH);
		if (logoUrl != null) {
			ImageView logoView = new ImageView(new Image(logoUrl.toExternalForm()));
			logoView.setFitWidth(320);
			logoView.setPreserveRatio(true);
			logoView.setSmooth(true);
			logoView.getStyleClass().add("auth-logo");
			headerBox.getChildren().add(logoView);
		} else {
			Label titleLabel = new Label("THEARCHIS®");
			titleLabel.getStyleClass().add("auth-title");
			headerBox.getChildren().add(titleLabel);
		}

		Label subtitleLabel = new Label("Menu Principale");
		subtitleLabel.getStyleClass().add("auth-subtitle");
		headerBox.getChildren().add(subtitleLabel);

		findMatchButton = createMenuButton("Cerca Partita", "btn-primary");
		collectionButton = createMenuButton("Collezione", "btn-secondary");
		decksButton = createMenuButton("Mazzi", "btn-secondary");
		shopButton = createMenuButton("Shop", "btn-secondary");

		// findMatchButton.setOnAction(event -> navigateToMatchmaking());
		collectionButton.setOnAction(event -> client.sendCollectionRequest());
		// decksButton.setOnAction(event -> navigateToDecks());
		// shopButton.setOnAction(event -> client.sendShopRequest());

		VBox centerBox = new VBox(18, findMatchButton, collectionButton, decksButton, shopButton);
		centerBox.setAlignment(Pos.CENTER);

		logoutButton = new Button("Logout");
		logoutButton.setPrefWidth(140);
		logoutButton.setPrefHeight(42);
		logoutButton.getStyleClass().add("btn-danger");
		logoutButton.setOnAction(event -> client.sendBackNavigationRequest());

		HBox bottomBox = new HBox(logoutButton);
		bottomBox.setAlignment(Pos.CENTER_RIGHT);

		BorderPane root = new BorderPane();
		root.getStyleClass().add("auth-root");
		root.setPadding(new Insets(36, 48, 36, 48));
		root.setTop(headerBox);
		BorderPane.setAlignment(headerBox, Pos.CENTER);
		root.setCenter(centerBox);
		root.setBottom(bottomBox);

		Scene scene = new Scene(root, width, height);
		URL cssUrl = getClass().getResource(CSS_PATH);
		if (cssUrl != null) {
			scene.getStylesheets().add(cssUrl.toExternalForm());
		}
		stage.setScene(scene);

		stage.xProperty().addListener((obs, oldVal, newVal) -> {
			if (positionLocked && newVal.doubleValue() != fixedX) {
				stage.setX(fixedX);
			}
		});

		stage.yProperty().addListener((obs, oldVal, newVal) -> {
			if (positionLocked && newVal.doubleValue() != fixedY) {
				stage.setY(fixedY);
			}
		});

		stage.show();

		Platform.runLater(() -> {
			double leftBorder = scene.getX();

			stage.setWidth(width + leftBorder * 2.0);
			stage.setHeight(height + leftBorder);

			fixedX = screenBounds.getMinX() - leftBorder;
			fixedY = screenBounds.getMinY();
			stage.setX(fixedX);
			stage.setY(fixedY);
			positionLocked = true;
		});
	}

	private Button createMenuButton(String text, String styleClass) {
		Button button = new Button(text);
		button.setPrefWidth(280);
		button.setPrefHeight(48);
		button.getStyleClass().add(styleClass);
		return button;
	}

}