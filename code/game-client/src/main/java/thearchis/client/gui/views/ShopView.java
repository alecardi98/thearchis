package thearchis.client.gui.views;

import java.net.URL;
import java.util.List;
import java.util.Optional;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.shop.Pack;
import thearchis.common.game.shop.ShopCatalog;

public class ShopView {

	private static final String BACKGROUND_PATH = "/images/shopBackground.jpg";
	private static final String COINS_IMAGE_PATH = "/images/coin.png";

	private final Client client;
	private final Stage stage;
	private final ViewStageHelper stageHelper;
	private final CardViewHelper cardViewHelper;

	private Label coinsLabel;
	private Button backButton;

	public ShopView(Stage stage, Client client, ViewStageHelper stageHelper, CardViewHelper cardViewHelper) {
		this.stage = stage;
		this.client = client;
		this.stageHelper = stageHelper;
		this.cardViewHelper = cardViewHelper;
	}

	public void start() {
		Rectangle2D screenBounds = stageHelper.prepareStage(false);
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();
		double minDim = Math.min(width, height);

		double subtitleFontSize = Math.max(14.0, minDim * 0.022);
		double packBoxWidth = Math.max(220.0, width * 0.25);
		double packBoxHeight = Math.max(310.0, height * 0.52);
		double packImageWidth = Math.max(135.0, packBoxWidth * 0.72);
		double packImageMaxHeight = packBoxHeight * 0.65;
		double packSpacing = Math.max(20.0, width * 0.03);
		double smallBtnWidth = Math.max(85.0, packBoxWidth * 0.44);
		double smallBtnHeight = Math.max(32.0, height * 0.045);
		double smallBtnFontSize = Math.max(11.5, minDim * 0.016);
		double backButtonWidth = Math.min(width * 0.12, 200.0);
		double backButtonHeight = Math.max(34.0, height * 0.045);
		double backButtonFontSize = Math.max(12.0, minDim * 0.018);
		double coinIconSize = Math.max(24.0, minDim * 0.035);
		double rootPaddingV = Math.max(10.0, height * 0.015);
		double rootPaddingH = Math.max(20.0, width * 0.035);

		Label subtitleLabel = new Label("Shop");
		subtitleLabel.setStyle("-fx-font-size: " + subtitleFontSize + "px;");
		subtitleLabel.getStyleClass().add("auth-subtitle");

		HBox packsRow = new HBox(packSpacing);
		packsRow.setAlignment(Pos.CENTER);

		List<Pack> availablePacks = ShopCatalog.getInstance().getAvailablePacks();
		for (Pack pack : availablePacks) {
			VBox packCard = buildPack(pack, packBoxWidth, packBoxHeight, packImageWidth, packImageMaxHeight,
					smallBtnWidth, smallBtnHeight, smallBtnFontSize);
			packsRow.getChildren().add(packCard);
		}

		VBox centerBox = new VBox(Math.max(12.0, height * 0.018), subtitleLabel, packsRow);
		centerBox.setAlignment(Pos.CENTER);

		HBox coinsBox = buildCoinsBox(coinIconSize, backButtonFontSize);

		backButton = new Button("Indietro");
		backButton.setPrefWidth(backButtonWidth);
		backButton.setPrefHeight(backButtonHeight);
		backButton.setStyle("-fx-font-size: " + backButtonFontSize + "px;");
		backButton.getStyleClass().add("btn-secondary");
		backButton.setOnAction(event -> client.sendBackNavigationRequest());

		BorderPane bottomBox = new BorderPane();
		bottomBox.setLeft(coinsBox);
		BorderPane.setAlignment(coinsBox, Pos.CENTER_LEFT);
		bottomBox.setRight(backButton);
		BorderPane.setAlignment(backButton, Pos.CENTER_RIGHT);

		BorderPane root = new BorderPane();
		root.getStyleClass().add("auth-root");
		root.setPadding(new Insets(rootPaddingV, rootPaddingH, rootPaddingV, rootPaddingH));
		stageHelper.applyBackground(root, BACKGROUND_PATH);
		root.setCenter(centerBox);
		root.setBottom(bottomBox);

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
	}

	public void showErrorDialog(String message) {
		Platform.runLater(() -> {
			ButtonType okButton = new ButtonType("Ok");
			Alert alert = new Alert(AlertType.ERROR, message, okButton);
			alert.setTitle("Errore");
			alert.setHeaderText(null);
			if (stage != null) {
				alert.initOwner(stage);
			}
			alert.showAndWait();
		});
	}

	public void updateCoinsBalance(int coins) {
		if (coinsLabel != null) {
			coinsLabel.setText("Monete: " + coins);
		}
	}

	public void handlePackOpening(List<Card> openedCards) {
		Platform.runLater(() -> {
			Alert dialog = new Alert(AlertType.INFORMATION);
			dialog.setTitle("Apertura pacchetto");
			dialog.setHeaderText("Nuove carte trovate");
			dialog.setGraphic(null);
			if (stage != null) {
				dialog.initOwner(stage);
			}

			double refWidth = 1280.0;
			double refHeight = 720.0;
			if (stage != null && stage.getWidth() > 0.0 && stage.getHeight() > 0.0) {
				refWidth = stage.getWidth();
				refHeight = stage.getHeight();
			} else if (stage != null && stage.getScene() != null && stage.getScene().getWidth() > 0.0
					&& stage.getScene().getHeight() > 0.0) {
				refWidth = stage.getScene().getWidth();
				refHeight = stage.getScene().getHeight();
			}

			double minDim = Math.min(refWidth, refHeight);
			double cardSpacing = Math.max(10.0, refWidth * 0.015);
			double cardWidth = Math.max(125.0, Math.min(refWidth * 0.135, 260.0));
			double cardHeight = Math.max(175.0, Math.min(refHeight * 0.34, 380.0));
			double safeCardWidth = Math.max(100.0, cardWidth);
			double safeCardHeight = Math.max(140.0, cardHeight);

			HBox cardsBox = new HBox(cardSpacing);
			cardsBox.setAlignment(Pos.CENTER);
			cardsBox.setPadding(new Insets(Math.max(6.0, minDim * 0.01)));

			if (openedCards != null && cardViewHelper != null) {
				for (Card card : openedCards) {
					if (card != null) {
						StackPane cardItem = cardViewHelper.createVisibleCardComponent(card, safeCardWidth,
								safeCardHeight);
						cardsBox.getChildren().add(cardItem);
					}
				}
			}

			dialog.getDialogPane().setContent(cardsBox);
			if (stage != null && stage.getScene() != null) {
				dialog.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
			}
			dialog.getDialogPane().getStyleClass().add("auth-root");

			dialog.setOnShown(event -> {
				if (stage != null && stage.getWidth() > 0.0 && stage.getHeight() > 0.0) {
					double centerX = stage.getX() + (stage.getWidth() - dialog.getWidth()) / 2.0;
					double centerY = stage.getY() + (stage.getHeight() - dialog.getHeight()) / 2.0;
					dialog.setX(centerX);
					dialog.setY(centerY);
				}
			});

			dialog.showAndWait();
		});
	}

	private VBox buildPack(Pack pack, double boxWidth, double boxHeight, double imageWidth, double imageMaxHeight,
			double btnWidth, double btnHeight, double btnFontSize) {
		Label setNameLabel = new Label(pack.getName());
		setNameLabel.getStyleClass().add("pack-title");

		ImageView packImageView = createImageView(getPackImagePath(pack), imageWidth, true);
		packImageView.setFitHeight(imageMaxHeight);

		Button buyButton = new Button("Acquista (" + pack.getCost() + ")");
		buyButton.setPrefWidth(btnWidth);
		buyButton.setPrefHeight(btnHeight);
		buyButton.setStyle("-fx-font-size: " + btnFontSize + "px;");
		buyButton.getStyleClass().add("btn-primary");
		buyButton.setOnAction(event -> showPurchaseConfirmDialog(pack));

		Button infoButton = new Button("Informazioni");
		infoButton.setPrefWidth(btnWidth);
		infoButton.setPrefHeight(btnHeight);
		infoButton.setStyle("-fx-font-size: " + btnFontSize + "px;");
		infoButton.getStyleClass().add("btn-secondary");
		infoButton.setOnAction(event -> showPackInfoDialog(pack));

		HBox cardActions = new HBox(8.0);
		cardActions.setAlignment(Pos.CENTER);
		cardActions.getChildren().addAll(buyButton, infoButton);

		VBox cardBox = new VBox(10.0);
		cardBox.setAlignment(Pos.CENTER);
		cardBox.setPrefSize(boxWidth, boxHeight);
		cardBox.setMinSize(boxWidth, boxHeight);
		cardBox.setMaxSize(boxWidth, boxHeight);
		cardBox.getStyleClass().add("pack-card");
		cardBox.getChildren().addAll(setNameLabel, packImageView, cardActions);

		return cardBox;
	}

	private String getPackImagePath(Pack pack) {
		String pathToUse = null;
		if (pack != null && pack.getSet() != null) {
			String setName = pack.getSet().name().toLowerCase();
			String candidatePath = "/images/packs/" + setName + ".png";
			if (getClass().getResource(candidatePath) != null) {
				pathToUse = candidatePath;
			} else {
				String jpgCandidatePath = "/images/packs/" + setName + ".jpg";
				if (getClass().getResource(jpgCandidatePath) != null) {
					pathToUse = jpgCandidatePath;
				}
			}
		}
		return pathToUse;
	}

	private HBox buildCoinsBox(double iconSize, double fontSize) {
		ImageView coinIcon = createImageView(COINS_IMAGE_PATH, iconSize, true);
		int balance = client.getGameState().getUser().getCoins();
		coinsLabel = new Label("" + balance);
		coinsLabel.setStyle("-fx-font-size: " + fontSize + "px;");
		coinsLabel.getStyleClass().add("coins-label");

		HBox coinsBox = new HBox(8.0);
		coinsBox.setAlignment(Pos.CENTER_LEFT);
		coinsBox.getChildren().addAll(coinIcon, coinsLabel);

		return coinsBox;
	}

	private ImageView createImageView(String resourcePath, double fitWidth, boolean preserveRatio) {
		ImageView imageView = new ImageView();
		imageView.setFitWidth(fitWidth);
		imageView.setPreserveRatio(preserveRatio);
		imageView.setSmooth(true);
		if (resourcePath != null && !resourcePath.isBlank()) {
			URL url = getClass().getResource(resourcePath);
			if (url != null) {
				imageView.setImage(new Image(url.toExternalForm()));
			}
		}
		return imageView;
	}

	private void showPurchaseConfirmDialog(Pack pack) {
		ButtonType confirmButton = new ButtonType("Conferma", ButtonData.OK_DONE);
		ButtonType cancelButton = new ButtonType("Annulla", ButtonData.CANCEL_CLOSE);
		Alert alert = new Alert(AlertType.CONFIRMATION,
				"Vuoi acquistare il pacchetto \"" + pack.getName() + "\" per " + pack.getCost() + " monete?",
				confirmButton, cancelButton);
		alert.setTitle("Conferma acquisto");
		alert.setHeaderText(null);
		if (stage != null) {
			alert.initOwner(stage);
		}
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
		if (stage != null) {
			alert.initOwner(stage);
		}
		alert.setOnShown(event -> {
			double centerX = stage.getX() + (stage.getWidth() - alert.getWidth()) / 2.0;
			double centerY = stage.getY() + (stage.getHeight() - alert.getHeight()) / 2.0;
			alert.setX(centerX);
			alert.setY(centerY);
		});
		alert.showAndWait();
	}

}