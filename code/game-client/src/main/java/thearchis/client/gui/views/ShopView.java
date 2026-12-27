package thearchis.client.gui.views;

import java.util.List;
import java.util.Optional;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.shop.Pack;
import thearchis.common.game.shop.ShopCatalog;

public class ShopView {

	private static final String BACKGROUND_PATH = "/images/game/backgrounds/shopBackground";
	private static final String COINS_IMAGE_PATH = "/images/game/coin";

	private final Client client;

	private final ViewStageHelper stageHelper;
	private final CardViewHelper cardViewHelper;

	private Label coinsLabel;
	private Button backButton;

	public ShopView(Client client, ViewStageHelper stageHelper, CardViewHelper cardViewHelper) {
		this.client = client;
		this.stageHelper = stageHelper;
		this.cardViewHelper = cardViewHelper;
	}

	public void start() {
		Rectangle2D screenBounds = stageHelper.prepareStage(false);
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();
		double minDim = Math.min(width, height);

		double packBoxWidth = Math.max(220.0, width * 0.25);
		double packBoxHeight = Math.max(310.0, height * 0.52);
		double packImageWidth = Math.max(135.0, packBoxWidth * 0.72);
		double packImageMaxHeight = packBoxHeight * 0.65;
		double packSpacing = Math.max(20.0, width * 0.03);
		double smallBtnWidth = Math.max(85.0, packBoxWidth * 0.44);
		double smallBtnHeight = Math.max(32.0, height * 0.045);
		double smallBtnFontSize = Math.max(11.5, minDim * 0.016);
		double coinsFontSize = Math.max(12.0, minDim * 0.018);
		double coinIconSize = Math.max(24.0, minDim * 0.035);

		HBox packsRow = new HBox(packSpacing);
		packsRow.setAlignment(Pos.CENTER);

		List<Pack> availablePacks = ShopCatalog.getInstance().getAvailablePacks();
		for (Pack pack : availablePacks) {
			VBox packCard = buildPack(pack, packBoxWidth, packBoxHeight, packImageWidth, packImageMaxHeight,
					smallBtnWidth, smallBtnHeight, smallBtnFontSize);
			packsRow.getChildren().add(packCard);
		}

		VBox centerBox = new VBox(Math.max(12.0, height * 0.018), packsRow);
		centerBox.setAlignment(Pos.CENTER);

		HBox coinsBox = buildCoinsBox(coinIconSize, coinsFontSize);

		backButton = stageHelper.createBackNavigationButton("Indietro", "btn-secondary", width, height);
		backButton.setOnAction(event -> client.sendBackNavigationRequest());

		BorderPane bottomBox = new BorderPane();
		bottomBox.setLeft(coinsBox);
		BorderPane.setAlignment(coinsBox, Pos.CENTER_LEFT);
		bottomBox.setRight(backButton);
		BorderPane.setAlignment(backButton, Pos.CENTER_RIGHT);

		BorderPane root = stageHelper.createRootPane(BACKGROUND_PATH, width, height);
		root.setCenter(centerBox);
		root.setBottom(bottomBox);

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
	}

	public void updateCoinsBalance(int coins) {
		if (coinsLabel != null) {
			coinsLabel.setText(String.valueOf(coins));
		}
	}

	public void handlePackOpening(List<Integer> openedCards) {
		Alert dialog = new Alert(AlertType.INFORMATION);
		dialog.setTitle("Apertura pacchetto");
		dialog.setHeaderText("Carte trovate");
		dialog.setGraphic(null);

		double[] dims = stageHelper.getStageDimensions();
		double refWidth = dims[0];
		double refHeight = dims[1];

		double minDim = Math.min(refWidth, refHeight);
		double cardSpacing = Math.max(10.0, refWidth * 0.015);
		double cardWidth = Math.max(125.0, Math.min(refWidth * 0.135, 260.0));
		double cardHeight = Math.max(175.0, Math.min(refHeight * 0.34, 380.0));

		HBox cardsBox = new HBox(cardSpacing);
		cardsBox.setAlignment(Pos.CENTER);
		cardsBox.setPadding(new Insets(Math.max(6.0, minDim * 0.01)));

		if (openedCards != null && cardViewHelper != null) {
			for (Integer cardId : openedCards) {
				Card card = MasterSet.getInstance().getCardById(cardId);
				StackPane cardItem = cardViewHelper.createVisibleCardComponent(card, cardWidth, cardHeight);
				cardsBox.getChildren().add(cardItem);

			}
		}

		dialog.getDialogPane().setContent(cardsBox);
		stageHelper.configureAlert(dialog);
		dialog.showAndWait();
	}

	private VBox buildPack(Pack pack, double boxWidth, double boxHeight, double imageWidth, double imageMaxHeight,
			double btnWidth, double btnHeight, double btnFontSize) {
		double minBoxDim = Math.min(boxWidth, boxHeight);
		double boxSpacing = Math.max(6.0, minBoxDim * 0.04);
		double actionSpacing = Math.max(6.0, boxWidth * 0.035);
		double coinIconSize = Math.min(btnWidth * 0.35, btnHeight * 0.65);

		Label setNameLabel = new Label(pack.getName());
		setNameLabel.getStyleClass().add("pack-title");

		ImageView packImageView = stageHelper.createImageView(getPackImagePath(pack), imageWidth, true);
		packImageView.setFitHeight(imageMaxHeight);

		Button buyButton = stageHelper.createButton("", "btn-primary", btnWidth, btnHeight, btnFontSize);
		Label priceLabel = new Label(String.valueOf(pack.getCost()));
		priceLabel.setStyle("-fx-font-size: " + btnFontSize + "px;");
		ImageView coinIcon = stageHelper.createImageView(COINS_IMAGE_PATH, coinIconSize, true);
		HBox buyContent = new HBox(4.0);
		buyContent.setAlignment(Pos.CENTER);
		if (coinIcon.getImage() != null) {
			buyContent.getChildren().addAll(priceLabel, coinIcon);
		} else {
			buyContent.getChildren().add(priceLabel);
		}
		buyButton.setGraphic(buyContent);
		buyButton.setOnAction(event -> showPurchaseConfirmDialog(pack));

		Button infoButton = stageHelper.createButton("Informazioni", "btn-secondary", btnWidth, btnHeight, btnFontSize);
		infoButton.setOnAction(event -> showPackInfoDialog(pack));

		HBox cardActions = new HBox(actionSpacing);
		cardActions.setAlignment(Pos.CENTER);
		cardActions.getChildren().addAll(buyButton, infoButton);

		VBox cardBox = new VBox(boxSpacing);
		cardBox.setAlignment(Pos.CENTER);
		cardBox.setPrefSize(boxWidth, boxHeight);
		cardBox.setMinSize(boxWidth, boxHeight);
		cardBox.setMaxSize(boxWidth, boxHeight);
		cardBox.getStyleClass().add("pack-card");
		cardBox.getChildren().addAll(setNameLabel, packImageView, cardActions);

		return cardBox;
	}

	private HBox buildCoinsBox(double iconSize, double fontSize) {
		double coinsSpacing = Math.max(6.0, iconSize * 0.25);

		ImageView coinIcon = stageHelper.createImageView(COINS_IMAGE_PATH, iconSize, true);
		int balance = client.getGameState().getUser().getCoins();
		coinsLabel = new Label(String.valueOf(balance));
		coinsLabel.setStyle("-fx-font-size: " + fontSize + "px;");
		coinsLabel.getStyleClass().add("balance-label");

		HBox coinsBox = new HBox(coinsSpacing);
		coinsBox.setAlignment(Pos.CENTER_LEFT);
		coinsBox.getChildren().addAll(coinIcon, coinsLabel);

		return coinsBox;
	}

	private String getPackImagePath(Pack pack) {
		String pathToUse = null;
		if (pack != null && pack.getSet() != null) {
			String setName = pack.getSet().name().toLowerCase();
			pathToUse = "/images/game/packs/" + setName;
		}
		return pathToUse;
	}

	private void showPurchaseConfirmDialog(Pack pack) {
		ButtonType confirmButton = new ButtonType("Conferma", ButtonData.OK_DONE);
		ButtonType cancelButton = new ButtonType("Annulla", ButtonData.CANCEL_CLOSE);
		Alert alert = new Alert(AlertType.CONFIRMATION,
				"Vuoi acquistare il pacchetto \"" + pack.getName() + "\" per " + pack.getCost() + " monete?",
				confirmButton, cancelButton);
		alert.setTitle("Conferma acquisto");
		alert.setHeaderText(null);
		stageHelper.configureAlert(alert);
		Optional<ButtonType> result = alert.showAndWait();
		if (result.isPresent() && result.get() == confirmButton) {
			client.sendBuyRequest(pack.getSet());
		}
	}

	private void showPackInfoDialog(Pack pack) {
		ButtonType okButton = new ButtonType("Ok", ButtonData.OK_DONE);
		String content = "Contiene " + pack.getCardsPerPack() + " " + pack.getDescription();
		Alert alert = new Alert(AlertType.INFORMATION, content, okButton);
		alert.setTitle("Informazioni pacchetto");
		alert.setHeaderText(pack.getName());
		stageHelper.configureAlert(alert);
		alert.showAndWait();
	}

}