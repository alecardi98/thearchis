package thearchis.client.gui.views;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.hero.HeroName;

public class CollectionView {

	private static final String BACKGROUND_PATH = "/images/game/backgrounds/collectionBackground";
	private static final String DUST_IMAGE_PATH = "/images/game/dust";
	private static final String HERO_IMAGE_BASE_PATH = "/images/game/heroes/";
	private static final String CRAFT_BUTTON_IMAGE_PATH = "/images/game/buttons/craft";
	private static final String DISENCHANT_BUTTON_IMAGE_PATH = "/images/game/buttons/disenchant";

	private static final int CARDS_PER_PAGE = 10;
	private static final int GRID_ROWS = 2;
	private static final int GRID_COLS = CARDS_PER_PAGE / GRID_ROWS;

	private final Client client;

	private final ViewStageHelper stageHelper;
	private final CardViewHelper cardViewHelper;

	private HeroName selectedHero;
	private int currentPage;
	private HBox heroSelectorBar;
	private VBox collectionContainer;
	private GridPane cardsGrid;
	private Label pageLabel;
	private Button prevPageButton;
	private Button nextPageButton;
	private Label dustLabel;
	private Button backButton;

	private double cardWidth;
	private double cardHeight;
	private double actionBtnWidth;
	private double actionBtnHeight;
	private double actionBtnFontSize;
	private double copiesFontSize;

	public CollectionView(Client client, ViewStageHelper stageHelper, CardViewHelper cardViewHelper) {
		this.client = client;
		this.stageHelper = stageHelper;
		this.cardViewHelper = cardViewHelper;
		this.selectedHero = resolveInitialHero();
		this.currentPage = 0;
	}

	public void start() {
		Rectangle2D screenBounds = stageHelper.prepareStage(false);
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();
		double minDim = Math.min(width, height);

		double heroBtnSize = Math.max(58.0, Math.min(minDim * 0.105, 130.0));
		double heroSpacing = Math.max(12.0, width * 0.018);
		double gridSpacingH = Math.max(18.0, width * 0.018);
		double gridSpacingV = Math.max(14.0, height * 0.016);

		this.cardWidth = Math.max(135.0, Math.min(width * 0.135, 240.0));
		this.cardHeight = Math.max(190.0, Math.min(height * 0.295, 330.0));
		this.actionBtnWidth = Math.max(62.0, cardWidth * 0.34);
		this.actionBtnHeight = Math.max(26.0, height * 0.035);
		this.actionBtnFontSize = Math.max(10.5, minDim * 0.0145);
		this.copiesFontSize = Math.max(11.0, minDim * 0.016);

		double navBtnWidth = Math.max(70.0, width * 0.07);
		double navBtnHeight = Math.max(30.0, height * 0.038);
		double navFontSize = Math.max(11.5, minDim * 0.016);

		double dustFontSize = Math.max(12.0, minDim * 0.018);
		double dustIconSize = Math.max(24.0, minDim * 0.035);

		heroSelectorBar = buildHeroSelectorBar(heroBtnSize, heroSpacing);

		cardsGrid = new GridPane();
		cardsGrid.setHgap(gridSpacingH);
		cardsGrid.setVgap(gridSpacingV);
		cardsGrid.setAlignment(Pos.CENTER);

		HBox paginationBar = buildPaginationBar(navBtnWidth, navBtnHeight, navFontSize);

		double containerPadV = Math.max(16.0, height * 0.02);
		double containerPadH = Math.max(24.0, width * 0.025);
		double entryHeight = cardHeight + Math.max(4.0, cardHeight * 0.02) + actionBtnHeight;
		double fixedContainerWidth = (GRID_COLS * cardWidth) + ((GRID_COLS - 1) * gridSpacingH) + (containerPadH * 2.0);
		double fixedContainerHeight = (GRID_ROWS * entryHeight) + gridSpacingV + navBtnHeight
				+ Math.max(12.0, height * 0.018) + (containerPadV * 2.0);

		collectionContainer = new VBox(Math.max(12.0, height * 0.018), cardsGrid, paginationBar);
		collectionContainer.setAlignment(Pos.CENTER);
		collectionContainer.setPadding(new Insets(containerPadV, containerPadH, containerPadV, containerPadH));
		collectionContainer.setPrefSize(fixedContainerWidth, fixedContainerHeight);
		collectionContainer.setMinSize(fixedContainerWidth, fixedContainerHeight);
		collectionContainer.setMaxSize(fixedContainerWidth, fixedContainerHeight);
		collectionContainer.getStyleClass().add("pack-card");

		VBox centerBox = new VBox(Math.max(14.0, height * 0.022), heroSelectorBar, collectionContainer);
		centerBox.setAlignment(Pos.CENTER);
		VBox.setMargin(collectionContainer, new Insets(Math.max(8.0, height * 0.014), 0, 0, 0));

		HBox dustBox = buildDustBox(dustIconSize, dustFontSize);

		backButton = stageHelper.createBackNavigationButton("Indietro", "btn-secondary", width, height);
		backButton.setOnAction(event -> client.sendBackNavigationRequest());

		BorderPane bottomBox = new BorderPane();
		bottomBox.setLeft(dustBox);
		BorderPane.setAlignment(dustBox, Pos.CENTER_LEFT);
		bottomBox.setRight(backButton);
		BorderPane.setAlignment(backButton, Pos.CENTER_RIGHT);

		BorderPane root = stageHelper.createRootPane(BACKGROUND_PATH, width, height);
		root.setCenter(centerBox);
		root.setBottom(bottomBox);

		currentPage = 0;
		refreshCollectionView();

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
	}

	public void refreshCollectionView() {
		if (selectedHero == null) {
			selectedHero = resolveInitialHero();
		}

		if (heroSelectorBar != null) {
			updateHeroSelectorStyles();
		}

		if (cardsGrid != null) {
			cardsGrid.getChildren().clear();

			List<Card> heroCards = new ArrayList<>(MasterSet.getInstance().getCardsByHero(selectedHero));
			heroCards.sort(Comparator.comparingInt(Card::getId));

			int totalCards = heroCards.size();
			int totalPages = Math.max(1, (totalCards + CARDS_PER_PAGE - 1) / CARDS_PER_PAGE);
			if (currentPage >= totalPages) {
				currentPage = totalPages - 1;
			}
			if (currentPage < 0) {
				currentPage = 0;
			}

			int startIndex = currentPage * CARDS_PER_PAGE;
			int endIndex = Math.min(startIndex + CARDS_PER_PAGE, totalCards);
			List<Card> pageCards = heroCards.subList(startIndex, endIndex);

			int pageCardCount = pageCards.size();
			for (int i = 0; i < pageCardCount; i++) {
				Card card = pageCards.get(i);
				int row = i / GRID_COLS;
				int col = i % GRID_COLS;
				VBox cardEntry = buildCardEntry(card);
				cardsGrid.add(cardEntry, col, row);
			}

			updatePaginationControls(totalPages);
		}

		updateDustBalance(client.getGameState().getUser().getCollection().getDust());
	}

	public void updateDustBalance(int dust) {
		if (dustLabel != null) {
			dustLabel.setText(String.valueOf(dust));
		}
	}

	private HeroName resolveInitialHero() {
		HeroName[] values = HeroName.values();
		return values.length > 0 ? values[0] : HeroName.NONE;
	}

	private HBox buildPaginationBar(double btnWidth, double btnHeight, double fontSize) {
		prevPageButton = stageHelper.createButton("<", "btn-secondary", btnWidth, btnHeight, fontSize);
		prevPageButton.setOnAction(event -> {
			if (currentPage > 0) {
				currentPage--;
				refreshCollectionView();
			}
		});

		pageLabel = new Label("1 / 1");
		pageLabel.setStyle("-fx-font-size: " + fontSize + "px; -fx-font-weight: bold; -fx-text-fill: #f9fafb;");

		nextPageButton = stageHelper.createButton(">", "btn-secondary", btnWidth, btnHeight, fontSize);
		nextPageButton.setOnAction(event -> {
			currentPage++;
			refreshCollectionView();
		});

		HBox paginationBar = new HBox(12.0, prevPageButton, pageLabel, nextPageButton);
		paginationBar.setAlignment(Pos.CENTER);
		return paginationBar;
	}

	private void updatePaginationControls(int totalPages) {
		if (pageLabel != null) {
			pageLabel.setText((currentPage + 1) + " / " + totalPages);
		}
		if (prevPageButton != null) {
			boolean canGoPrev = currentPage > 0;
			prevPageButton.setDisable(!canGoPrev);
			prevPageButton.setOpacity(canGoPrev ? 1.0 : 0.42);
		}
		if (nextPageButton != null) {
			boolean canGoNext = currentPage < totalPages - 1;
			nextPageButton.setDisable(!canGoNext);
			nextPageButton.setOpacity(canGoNext ? 1.0 : 0.42);
		}
	}

	private HBox buildHeroSelectorBar(double btnSize, double spacing) {
		HBox heroBar = new HBox(spacing);
		heroBar.setAlignment(Pos.CENTER);

		for (HeroName hero : HeroName.values()) {
			Button heroBtn = stageHelper.createButton("", "btn-secondary", btnSize, btnSize, actionBtnFontSize);
			heroBtn.setUserData(hero);
			heroBtn.setMinSize(btnSize, btnSize);
			heroBtn.setMaxSize(btnSize, btnSize);

			ImageView heroIcon = stageHelper.createImageView(HERO_IMAGE_BASE_PATH + hero.name() + "_ICON",
					btnSize * 0.8, true);
			if (heroIcon.getImage() != null) {
				heroBtn.setGraphic(heroIcon);
			} else {
				heroBtn.setText(hero.name());
			}

			heroBtn.setOnAction(event -> {
				selectedHero = hero;
				currentPage = 0;
				refreshCollectionView();
			});

			heroBar.getChildren().add(heroBtn);
		}

		return heroBar;
	}

	private void updateHeroSelectorStyles() {
		if (heroSelectorBar == null) {
			return;
		}
		for (Node node : heroSelectorBar.getChildren()) {
			if (node instanceof Button heroBtn && heroBtn.getUserData() instanceof HeroName hero) {
				if (hero == selectedHero) {
					heroBtn.setStyle("-fx-font-size: " + actionBtnFontSize
							+ "px; -fx-background-color: #111827; -fx-border-color: #f0b90b; -fx-border-width: 2;");
				} else {
					heroBtn.setStyle("-fx-font-size: " + actionBtnFontSize + "px;");
				}
			}
		}
	}

	private VBox buildCardEntry(Card card) {
		int ownedCount = client.getGameState().getUser().getCollection().getCardQuantity(card.getId());
		int dustBalance = client.getGameState().getUser().getCollection().getDust();
		boolean isBound = card.isConstrained();
		int craftCost = card.getCraftCost();
		int disenchantValue = card.getDisenchantValue();
		double iconSize = Math.min(actionBtnWidth * 0.75, actionBtnHeight * 0.75);

		StackPane cardVisual = cardViewHelper.createVisibleCardComponent(card, cardWidth, cardHeight);
		if (ownedCount <= 0) {
			cardVisual.setOpacity(0.42);
		}

		Label copiesLabel = new Label("x" + ownedCount);
		copiesLabel.setStyle("-fx-font-size: " + copiesFontSize + "px; -fx-font-weight: bold; -fx-text-fill: #f9fafb;");

		HBox controlsBar = new HBox(4.0);
		controlsBar.setAlignment(Pos.CENTER);
		controlsBar.setPrefWidth(cardWidth);
		controlsBar.setMaxWidth(cardWidth);

		if (!isBound) {
			Button craftButton = stageHelper.createButton("", "btn-primary", actionBtnWidth, actionBtnHeight,
					actionBtnFontSize);
			ImageView craftIcon = stageHelper.createImageView(CRAFT_BUTTON_IMAGE_PATH, iconSize, true);
			if (craftIcon.getImage() != null) {
				craftButton.setGraphic(craftIcon);
			} else {
				craftButton.setText("Craft");
			}
			boolean canCraft = dustBalance >= craftCost;
			craftButton.setDisable(!canCraft);
			craftButton.setOpacity(canCraft ? 1.0 : 0.42);
			craftButton.setOnAction(event -> showCraftConfirmDialog(card, craftCost));

			Button disenchantButton = stageHelper.createButton("", "btn-secondary", actionBtnWidth, actionBtnHeight,
					actionBtnFontSize);
			ImageView disenchantIcon = stageHelper.createImageView(DISENCHANT_BUTTON_IMAGE_PATH, iconSize, true);
			if (disenchantIcon.getImage() != null) {
				disenchantButton.setGraphic(disenchantIcon);
			} else {
				disenchantButton.setText("Disincanta");
			}
			boolean canDisenchant = ownedCount > 0;
			disenchantButton.setDisable(!canDisenchant);
			disenchantButton.setOpacity(canDisenchant ? 1.0 : 0.42);
			disenchantButton.setOnAction(event -> showDisenchantConfirmDialog(card, disenchantValue));

			Region leftSpacer = new Region();
			HBox.setHgrow(leftSpacer, Priority.ALWAYS);

			Region rightSpacer = new Region();
			HBox.setHgrow(rightSpacer, Priority.ALWAYS);

			controlsBar.getChildren().addAll(craftButton, leftSpacer, copiesLabel, rightSpacer, disenchantButton);
		} else {
			controlsBar.getChildren().add(copiesLabel);
		}

		VBox entryBox = new VBox(Math.max(4.0, cardHeight * 0.02), cardVisual, controlsBar);
		entryBox.setAlignment(Pos.CENTER);
		return entryBox;
	}

	private HBox buildDustBox(double iconSize, double fontSize) {
		double dustSpacing = Math.max(6.0, iconSize * 0.25);

		ImageView dustIcon = stageHelper.createImageView(DUST_IMAGE_PATH, iconSize, true);
		int balance = client.getGameState().getUser().getCollection().getDust();
		dustLabel = new Label(String.valueOf(balance));
		dustLabel.setStyle("-fx-font-size: " + fontSize + "px;");
		dustLabel.getStyleClass().add("balance-label");

		HBox dustBox = new HBox(dustSpacing);
		dustBox.setAlignment(Pos.CENTER_LEFT);
		dustBox.getChildren().addAll(dustIcon, dustLabel);

		return dustBox;
	}

	private void showCraftConfirmDialog(Card card, int craftCost) {
		ButtonType confirmButton = new ButtonType("Conferma", ButtonData.OK_DONE);
		ButtonType cancelButton = new ButtonType("Annulla", ButtonData.CANCEL_CLOSE);
		Alert alert = new Alert(AlertType.CONFIRMATION,
				"Vuoi craftare \"" + card.getName() + "\" per il costo di " + craftCost + " polvere?", confirmButton,
				cancelButton);
		alert.setTitle("Conferma craft");
		alert.setHeaderText(null);
		stageHelper.configureAlert(alert);
		Optional<ButtonType> result = alert.showAndWait();
		if (result.isPresent() && result.get() == confirmButton) {
			client.sendCraftRequest(card.getId());
		}
	}

	private void showDisenchantConfirmDialog(Card card, int disenchantValue) {
		ButtonType confirmButton = new ButtonType("Conferma", ButtonData.OK_DONE);
		ButtonType cancelButton = new ButtonType("Annulla", ButtonData.CANCEL_CLOSE);
		Alert alert = new Alert(AlertType.CONFIRMATION,
				"Vuoi disincantare \"" + card.getName() + "\" per ottenere " + disenchantValue + " polvere?",
				confirmButton, cancelButton);
		alert.setTitle("Conferma disenchant");
		alert.setHeaderText(null);
		stageHelper.configureAlert(alert);
		Optional<ButtonType> result = alert.showAndWait();
		if (result.isPresent() && result.get() == confirmButton) {
			client.sendDisenchantRequest(card.getId());
		}
	}

}