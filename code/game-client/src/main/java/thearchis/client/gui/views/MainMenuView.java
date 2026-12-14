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

	private static final String BACKGROUND_PATH = "/images/game/backgrounds/mainMenuBackground";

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

		double subtitleFontSize = Math.max(13.0, minDim * 0.02);
		double menuButtonWidth = Math.min(width * 0.24, 380.0);
		double menuButtonHeight = Math.max(36.0, height * 0.052);
		double menuButtonFontSize = Math.max(12.0, minDim * 0.019);
		double centerSpacing = Math.max(8.0, height * 0.015);

		VBox headerBox = stageHelper.buildHeaderBox(width, height);

		Label subtitleLabel = stageHelper.createSubtitleLabel("Menu Principale", subtitleFontSize);

		findMatchButton = stageHelper.createButton("Cerca Partita", "btn-primary", menuButtonWidth, menuButtonHeight,
				menuButtonFontSize);
		collectionButton = stageHelper.createButton("Collezione", "btn-secondary", menuButtonWidth, menuButtonHeight,
				menuButtonFontSize);
		decksButton = stageHelper.createButton("Mazzi", "btn-secondary", menuButtonWidth, menuButtonHeight,
				menuButtonFontSize);
		shopButton = stageHelper.createButton("Shop", "btn-secondary", menuButtonWidth, menuButtonHeight,
				menuButtonFontSize);

		// findMatchButton.setOnAction(event -> navigateToMatchmaking());
		// collectionButton.setOnAction(event -> client.sendCollectionRequest());
		// decksButton.setOnAction(event -> navigateToDecks());
		shopButton.setOnAction(event -> client.sendShopRequest());

		VBox centerBox = new VBox(centerSpacing, subtitleLabel, findMatchButton, collectionButton, decksButton,
				shopButton);
		centerBox.setAlignment(Pos.TOP_CENTER);
		BorderPane.setMargin(centerBox, new Insets(-(height * 0.04), 0, 0, 0));

		logoutButton = stageHelper.createBackNavigationButton("Logout", "btn-danger", width, height);
		logoutButton.setOnAction(event -> client.sendBackNavigationRequest());

		HBox bottomBox = new HBox(logoutButton);
		bottomBox.setAlignment(Pos.CENTER_RIGHT);

		BorderPane root = stageHelper.createRootPane(BACKGROUND_PATH, width, height);
		root.setTop(headerBox);
		BorderPane.setAlignment(headerBox, Pos.CENTER);
		root.setCenter(centerBox);
		root.setBottom(bottomBox);

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
	}

}