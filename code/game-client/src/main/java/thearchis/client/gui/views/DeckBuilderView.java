package thearchis.client.gui.views;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Window;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;

public class DeckBuilderView {

	private static final String BACKGROUND_PATH = "/images/game/backgrounds/deckBuilderBackground";
	private static final String HERO_IMAGE_BASE_PATH = "/images/game/heroes/";
	private static final String SWORD_IMAGE_PATH = "/images/game/sword";

	private static final int CARDS_PER_PAGE = 10;
	private static final int GRID_ROWS = 2;
	private static final int GRID_COLS = CARDS_PER_PAGE / GRID_ROWS;

	private final Client client;
	private final ViewStageHelper stageHelper;
	private final CardViewHelper cardViewHelper;

	private HeroName selectedHero;
	private Deck workingDeck;
	private int currentPage;

	private GridPane cardsGrid;
	private VBox deckCardsList;
	private Label pageLabel;
	private Label deckCountLabel;
	private Button prevPageButton;
	private Button nextPageButton;
	private Button battleDeckButton;

	private double cardWidth;
	private double cardHeight;

	private Popup previewPopup;

	public DeckBuilderView(Client client, ViewStageHelper stageHelper, CardViewHelper cardViewHelper) {
		this.client = client;
		this.stageHelper = stageHelper;
		this.cardViewHelper = cardViewHelper;
		this.selectedHero = null;
		this.currentPage = 0;
	}

	public void start() {
		selectedHero = null;
		workingDeck = null;
		currentPage = 0;
		hidePreviewPopup();
		showHeroSelectionScreen();
	}

	public void returnToHeroSelection() {
		selectedHero = null;
		workingDeck = null;
		currentPage = 0;
		hidePreviewPopup();
		showHeroSelectionScreen();
	}

	private void showHeroSelectionScreen() {
		Rectangle2D screenBounds = stageHelper.prepareStage(false);
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();
		double minDim = Math.min(width, height);

		double heroBtnSize = Math.max(96.0, Math.min(minDim * 0.19, 220.0));
		double heroSpacing = Math.max(18.0, width * 0.03);
		double swordSize = Math.max(28.0, heroBtnSize * 0.28);
		double fontSize = Math.max(12.0, minDim * 0.017);

		Label subtitleLabel = stageHelper.createSubtitleLabel("Seleziona un eroe per comporre un mazzo", minDim);

		HBox heroesRow = new HBox(heroSpacing);
		heroesRow.setAlignment(Pos.CENTER);

		DeckList deckList = getDeckList();
		for (HeroName hero : HeroName.values()) {
			if (!hero.isPlayable()) {
				continue;
			}

			VBox heroSlot = new VBox(6.0);
			heroSlot.setAlignment(Pos.CENTER);
			heroSlot.setPrefHeight(heroBtnSize + swordSize + 10.0);

			Deck deck = deckList != null ? deckList.getDeckByHero(hero) : null;
			boolean isBattleDeck = deck != null && deck.isBattleDeck();

			if (isBattleDeck) {
				ImageView swordIcon = stageHelper.createImageView(SWORD_IMAGE_PATH, swordSize, true);
				if (swordIcon.getImage() != null) {
					heroSlot.getChildren().add(swordIcon);
				} else {
					Label swordLabel = new Label("⚔");
					swordLabel.getStyleClass().add("hero-sword-fallback");
					heroSlot.getChildren().add(swordLabel);
				}
			} else {
				Region spacer = new Region();
				spacer.setPrefHeight(swordSize);
				heroSlot.getChildren().add(spacer);
			}

			Button heroBtn = stageHelper.createButton("", "btn-secondary", heroBtnSize, heroBtnSize, fontSize);
			heroBtn.setMinSize(heroBtnSize, heroBtnSize);
			heroBtn.setMaxSize(heroBtnSize, heroBtnSize);

			ImageView heroIcon = stageHelper.createImageView(HERO_IMAGE_BASE_PATH + hero.name() + "_ICON",
					heroBtnSize * 0.85, true);
			if (heroIcon.getImage() != null) {
				heroBtn.setGraphic(heroIcon);
			} else {
				heroBtn.setText(hero.name());
			}

			heroBtn.setOnAction(event -> openDeckEditor(hero));
			heroSlot.getChildren().add(heroBtn);
			heroesRow.getChildren().add(heroSlot);
		}

		VBox centerBox = new VBox(Math.max(24.0, height * 0.045), subtitleLabel, heroesRow);
		centerBox.setAlignment(Pos.CENTER);

		Button backButton = stageHelper.createBackNavigationButton("Indietro", "btn-secondary", width, height);
		backButton.setOnAction(event -> client.sendBackNavigationRequest());

		HBox bottomBox = new HBox(backButton);
		bottomBox.setAlignment(Pos.CENTER_RIGHT);

		BorderPane root = stageHelper.createRootPane(BACKGROUND_PATH, width, height);
		root.setCenter(centerBox);
		BorderPane.setAlignment(centerBox, Pos.CENTER);
		root.setBottom(bottomBox);

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
	}

	private void openDeckEditor(HeroName hero) {
		this.selectedHero = hero;
		this.currentPage = 0;
		this.workingDeck = copyDeckForHero(hero);

		Rectangle2D screenBounds = stageHelper.prepareStage(false);
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();
		double minDim = Math.min(width, height);

		double gridSpacingH = Math.max(16.0, width * 0.016);
		double gridSpacingV = Math.max(12.0, height * 0.015);

		double rightColumnWidth = Math.max(220.0, Math.min(width * 0.22, 340.0));
		double availableGridWidth = width - rightColumnWidth - (width * 0.12);

		this.cardWidth = Math.max(115.0, Math.min(availableGridWidth / GRID_COLS - gridSpacingH, 210.0));
		this.cardHeight = Math.max(160.0, Math.min(height * 0.275, 295.0));

		double navBtnWidth = Math.max(66.0, width * 0.065);
		double navBtnHeight = Math.max(30.0, height * 0.038);
		double navFontSize = Math.max(11.5, minDim * 0.016);

		double actionBtnWidth = rightColumnWidth;
		double actionBtnHeight = Math.max(34.0, height * 0.045);
		double actionFontSize = Math.max(12.0, minDim * 0.017);

		cardsGrid = new GridPane();
		cardsGrid.setHgap(gridSpacingH);
		cardsGrid.setVgap(gridSpacingV);
		cardsGrid.setAlignment(Pos.CENTER);

		HBox paginationBar = buildPaginationBar(navBtnWidth, navBtnHeight, navFontSize);

		VBox leftContainer = new VBox(Math.max(12.0, height * 0.016), cardsGrid, paginationBar);
		leftContainer.setAlignment(Pos.CENTER);
		leftContainer.setPadding(new Insets(16.0));
		leftContainer.getStyleClass().add("pack-card");

		deckCountLabel = new Label("Carte: 0");
		deckCountLabel.getStyleClass().add("page-label");

		deckCardsList = new VBox(4.0);
		deckCardsList.setAlignment(Pos.TOP_CENTER);
		deckCardsList.getStyleClass().add("deck-list-container");

		ScrollPane deckScrollPane = new ScrollPane(deckCardsList);
		deckScrollPane.setFitToWidth(true);
		deckScrollPane.setPrefWidth(rightColumnWidth);
		deckScrollPane.setMaxWidth(rightColumnWidth);
		deckScrollPane.getStyleClass().add("deck-list-scroll");
		VBox.setVgrow(deckScrollPane, Priority.ALWAYS);

		Button saveDeckButton = stageHelper.createButton("Salva mazzo", "btn-primary", actionBtnWidth, actionBtnHeight,
				actionFontSize);
		saveDeckButton.setOnAction(event -> client.sendModifyDeckRequest(workingDeck));

		battleDeckButton = stageHelper.createButton("Mazzo da battaglia", "btn-secondary", actionBtnWidth,
				actionBtnHeight, actionFontSize);
		battleDeckButton.setOnAction(event -> {
			if (hasUnsavedDeckChanges()) {
				stageHelper.showErrorDialog("Salva prima le modifiche al mazzo.");
				return;
			}
			if (!canSetBattleDeck()) {
				stageHelper.showErrorDialog(
						"Il mazzo deve contenere 30 carte valide per essere impostato come mazzo da battaglia.");
				return;
			}
			client.sendBattleDeckRequest(selectedHero);
		});

		Button deleteDeckButton = stageHelper.createButton("Elimina mazzo", "btn-danger", actionBtnWidth,
				actionBtnHeight, actionFontSize);
		deleteDeckButton.setOnAction(event -> {
			Deck emptyDeck = new Deck(selectedHero);
			client.sendModifyDeckRequest(emptyDeck);
		});

		VBox actionsBox = new VBox(8.0, saveDeckButton, battleDeckButton, deleteDeckButton);
		actionsBox.setAlignment(Pos.BOTTOM_CENTER);

		VBox rightColumn = new VBox(12.0, deckCountLabel, deckScrollPane, actionsBox);
		rightColumn.setPrefWidth(rightColumnWidth);
		rightColumn.setMaxWidth(rightColumnWidth);
		rightColumn.setPadding(new Insets(12.0));
		rightColumn.getStyleClass().add("pack-card");

		HBox centerBox = new HBox(Math.max(18.0, width * 0.025), leftContainer, rightColumn);
		centerBox.setAlignment(Pos.CENTER);

		Button backButton = stageHelper.createBackNavigationButton("Indietro", "btn-secondary", width, height);
		backButton.setOnAction(event -> returnToHeroSelection());

		HBox bottomBox = new HBox(backButton);
		bottomBox.setAlignment(Pos.CENTER_RIGHT);

		BorderPane root = stageHelper.createRootPane(BACKGROUND_PATH, width, height);
		root.setCenter(centerBox);
		root.setBottom(bottomBox);

		refreshDeckEditor();

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
	}

	public void refreshDeckEditor() {
		if (selectedHero == null || workingDeck == null) {
			return;
		}

		Collection collection = getCollection();
		Map<Integer, Integer> ownedCards = collection != null ? collection.getCards() : new HashMap<>();

		List<Card> availableCards = new ArrayList<>();
		for (Map.Entry<Integer, Integer> entry : ownedCards.entrySet()) {
			int qty = entry.getValue() != null ? entry.getValue() : 0;
			if (qty <= 0) {
				continue;
			}
			Card card = MasterSet.getInstance().getCardById(entry.getKey());
			if (card == null) {
				continue;
			}
			HeroName cardHero = card.getHero();
			if (cardHero == HeroName.NONE || cardHero == selectedHero) {
				availableCards.add(card);
			}
		}
		availableCards.sort(Comparator.comparingInt((Card c) -> c.getHero() == selectedHero ? 0 : 1)
				.thenComparingInt(Card::getManaCost).thenComparingInt(Card::getId));

		int totalDeckCards = 0;
		for (Integer qty : workingDeck.getCards().values()) {
			if (qty != null && qty > 0) {
				totalDeckCards += qty;
			}
		}
		boolean isDeckFull = totalDeckCards >= workingDeck.getMaxDeckSize();

		if (cardsGrid != null) {
			cardsGrid.getChildren().clear();

			int totalCards = availableCards.size();
			int totalPages = Math.max(1, (totalCards + CARDS_PER_PAGE - 1) / CARDS_PER_PAGE);
			if (currentPage >= totalPages) {
				currentPage = totalPages - 1;
			}
			if (currentPage < 0) {
				currentPage = 0;
			}

			int startIndex = currentPage * CARDS_PER_PAGE;
			int endIndex = Math.min(startIndex + CARDS_PER_PAGE, totalCards);
			List<Card> pageCards = availableCards.subList(startIndex, endIndex);

			for (int i = 0; i < pageCards.size(); i++) {
				Card card = pageCards.get(i);
				int row = i / GRID_COLS;
				int col = i % GRID_COLS;
				VBox cardEntry = buildCollectionCardEntry(card, ownedCards, isDeckFull);
				cardsGrid.add(cardEntry, col, row);
			}

			updatePaginationControls(totalPages);
		}

		rebuildDeckListView();
		updateBattleDeckButtonState();
	}

	private VBox buildCollectionCardEntry(Card card, Map<Integer, Integer> ownedCards, boolean isDeckFull) {
		int ownedQty = ownedCards.getOrDefault(card.getId(), 0);
		int inDeckQty = workingDeck.getCards().getOrDefault(card.getId(), 0);
		int remainingVisualQty = Math.max(0, ownedQty - inDeckQty);
		boolean reachedDeckLimit = inDeckQty >= 2;

		StackPane cardVisual = cardViewHelper.createVisibleCardComponent(card, cardWidth, cardHeight);
		if (remainingVisualQty <= 0 || reachedDeckLimit || isDeckFull) {
			cardVisual.getStyleClass().add("deck-card-disabled");
		} else {
			cardVisual.setOnMouseClicked(event -> {
				if (workingDeck.addCard(card.getId())) {
					refreshDeckEditor();
				}
			});
		}

		Label diffLabel = new Label("x" + remainingVisualQty);
		diffLabel.getStyleClass().add("copies-label");

		VBox entryBox = new VBox(4.0, cardVisual, diffLabel);
		entryBox.setAlignment(Pos.CENTER);
		return entryBox;
	}

	private void rebuildDeckListView() {
		if (deckCardsList == null || workingDeck == null) {
			return;
		}
		deckCardsList.getChildren().clear();

		int totalCards = 0;
		for (Integer qty : workingDeck.getCards().values()) {
			if (qty != null && qty > 0) {
				totalCards += qty;
			}
		}
		if (deckCountLabel != null) {
			deckCountLabel.setText("Carte: " + totalCards);
		}

		List<Card> deckCards = new ArrayList<>();
		for (Map.Entry<Integer, Integer> entry : workingDeck.getCards().entrySet()) {
			int qty = entry.getValue() != null ? entry.getValue() : 0;
			if (qty <= 0) {
				continue;
			}
			Card card = MasterSet.getInstance().getCardById(entry.getKey());
			if (card != null) {
				deckCards.add(card);
			}
		}

		deckCards.sort(Comparator.comparingInt((Card c) -> c.getHero() == HeroName.NONE ? 1 : 0)
				.thenComparingInt(Card::getManaCost).thenComparingInt(Card::getId));

		for (Card card : deckCards) {
			int cardId = card.getId();
			int qty = workingDeck.getCards().getOrDefault(cardId, 0);
			if (qty <= 0) {
				continue;
			}

			String labelText = qty > 1 ? card.getName() + " x" + qty : card.getName();
			Button rowBtn = new Button(labelText);
			rowBtn.setMaxWidth(Double.MAX_VALUE);
			rowBtn.getStyleClass().addAll("btn-secondary", "deck-card-row");

			HeroName cardHero = card.getHero() != null ? card.getHero() : HeroName.NONE;
			String templatePath = "/images/cards/templates/CARDDECK_" + cardHero.name();
			ImageView templateBg = stageHelper.createImageView(templatePath, 0, false);
			if (templateBg.getImage() != null) {
				String url = templateBg.getImage().getUrl();
				if (url != null && !url.isBlank()) {
					rowBtn.setStyle("-fx-background-image: url('" + url + "');");
				}
			}

			rowBtn.setOnMouseEntered(event -> showPreviewPopup(card, event.getScreenX(), event.getScreenY()));
			rowBtn.setOnMouseMoved(event -> movePreviewPopup(event.getScreenX(), event.getScreenY()));
			rowBtn.setOnMouseExited(event -> hidePreviewPopup());

			rowBtn.setOnAction(event -> {
				hidePreviewPopup();
				if (workingDeck.removeCard(cardId)) {
					refreshDeckEditor();
				}
			});

			deckCardsList.getChildren().add(rowBtn);
		}
	}

	private void showPreviewPopup(Card card, double screenX, double screenY) {
		hidePreviewPopup();
		double[] dims = stageHelper.getStageDimensions();
		double previewWidth = Math.max(180.0, Math.min(dims[0] * 0.16, 280.0));
		double previewHeight = previewWidth * (190.0 / 135.0);

		StackPane previewCard = cardViewHelper.createVisibleCardComponent(card, previewWidth, previewHeight);
		previewCard.getStyleClass().add("preview-popup-root");
		previewPopup = new Popup();
		previewPopup.setAutoHide(false);
		previewPopup.getContent().add(previewCard);
		movePreviewPopup(screenX, screenY);
		if (stageHelper != null) {
			Window owner = stageHelper.getStage();
			previewPopup.show(owner, screenX + 16.0, screenY + 16.0);
		}
	}

	private void movePreviewPopup(double screenX, double screenY) {
		if (previewPopup != null && previewPopup.isShowing()) {
			previewPopup.setX(screenX + 16.0);
			previewPopup.setY(screenY + 16.0);
		}
	}

	private void hidePreviewPopup() {
		if (previewPopup != null) {
			previewPopup.hide();
			previewPopup = null;
		}
	}

	private HBox buildPaginationBar(double btnWidth, double btnHeight, double fontSize) {
		prevPageButton = stageHelper.createButton("<", "btn-secondary", btnWidth, btnHeight, fontSize);
		prevPageButton.setOnAction(event -> {
			if (currentPage > 0) {
				currentPage--;
				refreshDeckEditor();
			}
		});

		pageLabel = new Label("1 / 1");
		pageLabel.getStyleClass().add("page-label");

		nextPageButton = stageHelper.createButton(">", "btn-secondary", btnWidth, btnHeight, fontSize);
		nextPageButton.setOnAction(event -> {
			currentPage++;
			refreshDeckEditor();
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
			prevPageButton.setDisable(currentPage <= 0);
		}
		if (nextPageButton != null) {
			nextPageButton.setDisable(currentPage >= totalPages - 1);
		}
	}

	private boolean hasUnsavedDeckChanges() {
		if (selectedHero == null || workingDeck == null) {
			return false;
		}
		DeckList deckList = getDeckList();
		Deck savedDeck = deckList != null ? deckList.getDeckByHero(selectedHero) : null;
		Map<Integer, Integer> savedCards = savedDeck != null ? savedDeck.getCards() : new HashMap<>();
		return !savedCards.equals(workingDeck.getCards());
	}

	private boolean canSetBattleDeck() {
		if (selectedHero == null || workingDeck == null) {
			return false;
		}
		if (hasUnsavedDeckChanges()) {
			return false;
		}
		DeckList deckList = getDeckList();
		Deck savedDeck = deckList != null ? deckList.getDeckByHero(selectedHero) : null;
		return workingDeck.isBattleDeckReady() && (savedDeck == null || savedDeck.isBattleDeckReady());
	}

	private void updateBattleDeckButtonState() {
		if (battleDeckButton == null) {
			return;
		}
		battleDeckButton.setDisable(!canSetBattleDeck());
	}

	private DeckList getDeckList() {
		if (client == null || client.getGameState() == null || client.getGameState().getUser() == null) {
			return null;
		}
		return client.getGameState().getUser().getDeckList();
	}

	private Collection getCollection() {
		if (client == null || client.getGameState() == null || client.getGameState().getUser() == null) {
			return null;
		}
		return client.getGameState().getUser().getCollection();
	}

	private Deck copyDeckForHero(HeroName hero) {
		Deck copy = new Deck(hero);
		DeckList deckList = getDeckList();
		if (deckList != null) {
			Deck existing = deckList.getDeckByHero(hero);
			if (existing != null) {
				copy.setBattleDeck(existing.isBattleDeck());
				for (Map.Entry<Integer, Integer> entry : existing.getCards().entrySet()) {
					int qty = entry.getValue() != null ? entry.getValue() : 0;
					for (int i = 0; i < qty; i++) {
						copy.addCard(entry.getKey());
					}
				}
			}
		}
		return copy;
	}

	public void reloadWorkingDeck() {
		if (selectedHero == null) {
			return;
		}
		this.workingDeck = copyDeckForHero(selectedHero);
		refreshDeckEditor();
	}

}