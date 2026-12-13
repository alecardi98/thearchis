package thearchis.client.gui.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;

public class MainMenuView {

	private static final String BACKGROUND_PATH = "/images/mainMenuBackground.jpg";

	private final Client client;
	private final ViewStageHelper stageHelper;

	private Button findMatchButton;
	private Button collectionButton;
	private Button decksButton;
	private Button shopButton;
	private Button logoutButton;

	public MainMenuView(Client client, ViewStageHelper stageHelper) {
		this.client = client;
		this.stageHelper = stageHelper;
	}

	public void start() {
		Rectangle2D screenBounds = stageHelper.prepareStage(false);
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();
		double minDim = Math.min(width, height);

		double headerSpacing = Math.max(2.0, height * 0.004);
		double logoWidth = width * 0.5;
		double titleFontSize = Math.max(24.0, minDim * 0.048);
		double subtitleFontSize = Math.max(13.0, minDim * 0.02);
		double menuButtonWidth = Math.min(width * 0.24, 380.0);
		double menuButtonHeight = Math.max(36.0, height * 0.052);
		double menuButtonFontSize = Math.max(12.0, minDim * 0.019);
		double centerSpacing = Math.max(8.0, height * 0.015);
		double logoutButtonWidth = Math.min(width * 0.12, 200.0);
		double logoutButtonHeight = Math.max(34.0, height * 0.045);
		double logoutButtonFontSize = Math.max(12.0, minDim * 0.018);
		double rootPaddingV = Math.max(10.0, height * 0.015);
		double rootPaddingH = Math.max(20.0, width * 0.035);

		VBox headerBox = stageHelper.buildHeaderBox(headerSpacing, logoWidth, titleFontSize);

		Label subtitleLabel = new Label("Menu Principale");
		subtitleLabel.setStyle("-fx-font-size: " + subtitleFontSize + "px;");
		subtitleLabel.getStyleClass().add("auth-subtitle");

		findMatchButton = createMenuButton("Cerca Partita", "btn-primary", menuButtonWidth, menuButtonHeight,
				menuButtonFontSize);
		collectionButton = createMenuButton("Collezione", "btn-secondary", menuButtonWidth, menuButtonHeight,
				menuButtonFontSize);
		decksButton = createMenuButton("Mazzi", "btn-secondary", menuButtonWidth, menuButtonHeight, menuButtonFontSize);
		shopButton = createMenuButton("Shop", "btn-secondary", menuButtonWidth, menuButtonHeight, menuButtonFontSize);

		// findMatchButton.setOnAction(event -> navigateToMatchmaking());
		collectionButton.setOnAction(event -> client.sendCollectionRequest());
		// decksButton.setOnAction(event -> navigateToDecks());
		shopButton.setOnAction(event -> client.sendShopRequest());

		VBox centerBox = new VBox(centerSpacing, subtitleLabel, findMatchButton, collectionButton, decksButton,
				shopButton);
		centerBox.setAlignment(Pos.TOP_CENTER);
		BorderPane.setMargin(centerBox, new Insets(-(height * 0.04), 0, 0, 0));

		logoutButton = new Button("Logout");
		logoutButton.setPrefWidth(logoutButtonWidth);
		logoutButton.setPrefHeight(logoutButtonHeight);
		logoutButton.setStyle("-fx-font-size: " + logoutButtonFontSize + "px;");
		logoutButton.getStyleClass().add("btn-danger");
		logoutButton.setOnAction(event -> client.sendBackNavigationRequest());

		HBox bottomBox = new HBox(logoutButton);
		bottomBox.setAlignment(Pos.CENTER_RIGHT);

		BorderPane root = new BorderPane();
		root.getStyleClass().add("auth-root");
		root.setPadding(new Insets(rootPaddingV, rootPaddingH, rootPaddingV, rootPaddingH));
		stageHelper.applyBackground(root, BACKGROUND_PATH);
		root.setTop(headerBox);
		BorderPane.setAlignment(headerBox, Pos.CENTER);
		root.setCenter(centerBox);
		root.setBottom(bottomBox);

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
	}

	private Button createMenuButton(String text, String styleClass, double width, double height, double fontSize) {
		Button button = new Button(text);
		button.setPrefWidth(width);
		button.setPrefHeight(height);
		button.setStyle("-fx-font-size: " + fontSize + "px;");
		button.getStyleClass().add(styleClass);
		return button;
	}

}