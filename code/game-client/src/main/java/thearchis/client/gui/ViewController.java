package thearchis.client.gui;

import java.util.List;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.gui.views.AuthenticationView;
import thearchis.client.gui.views.CollectionView;
import thearchis.client.gui.views.DeckBuilderView;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.views.MainMenuView;
import thearchis.client.gui.views.ShopView;
import thearchis.client.handler.Client;
import thearchis.client.handler.ClientObserver;
import thearchis.common.game.state.ClientState;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.OperationResult;

public class ViewController implements ClientObserver {

	private final ViewStageHelper viewStageHelper;
	private final AuthenticationView authenticationView;
	private final MainMenuView mainMenuView;
	private final ShopView shopView;
	private final CollectionView collectionView;
	private final DeckBuilderView deckBuilderView;

	private final Client client;
	private final Stage stage;

	public ViewController(Stage stage, Client client) {
		if (stage != null) {
			this.stage = stage;
		} else {
			this.stage = new Stage();
		}

		this.client = client;

		this.viewStageHelper = new ViewStageHelper(this.stage);
		CardViewHelper cardViewHelper = new CardViewHelper();

		this.authenticationView = new AuthenticationView(this.client, this.viewStageHelper);
		this.mainMenuView = new MainMenuView(this.client, this.viewStageHelper);
		this.shopView = new ShopView(this.client, this.viewStageHelper, cardViewHelper);
		this.collectionView = new CollectionView(this.client, this.viewStageHelper, cardViewHelper);
		this.deckBuilderView = new DeckBuilderView(this.client, this.viewStageHelper, cardViewHelper);

		this.client.addObserver(this);
	}

	public void start() {
		initViewController();
		showAuthenticationView();
	}

	public void showAuthenticationView() {
		Platform.runLater(() -> {
			authenticationView.start();
		});
	}

	public void showMainMenuView() {
		Platform.runLater(() -> {
			mainMenuView.start();
		});
	}

	public void showShopView() {
		Platform.runLater(() -> {
			shopView.start();
		});
	}

	public void showCollectionView() {
		Platform.runLater(() -> {
			collectionView.start();
		});
	}

	public void showDeckBuilderView() {
		Platform.runLater(() -> {
			deckBuilderView.start();
		});
	}

	@Override
	public void onServerResponse(OperationResult<?> result) {
		switch (result.getStatus()) {
		case REGISTER_OK -> viewStageHelper.showSuccessDialog("Account creato con successo.");
		case NICKNAME_ALREADY_EXISTS -> viewStageHelper.showErrorDialog("Nickname già esistente.");

		case LOGIN_OK -> showMainMenuView();
		case INVALID_CREDENTIALS -> viewStageHelper.showErrorDialog("Credenziali non valide.");
		case ALREADY_LOGGED_IN -> viewStageHelper.showErrorDialog("Utente già loggato.");

		case SHOP_OK -> showShopView();
		case BUY_OK -> {
			BuyResponse buyResponse = (BuyResponse) result.getData();
			List<Integer> openedCards = buyResponse.getCards();
			Platform.runLater(() -> {
				shopView.updateCoinsBalance(client.getGameState().getUser().getCoins());
				shopView.handlePackOpening(openedCards);
			});
		}
		case NOT_ENOUGH_COINS -> viewStageHelper.showErrorDialog("Monete non sufficienti.");

		case COLLECTION_OK -> showCollectionView();
		case CRAFT_OK -> Platform.runLater(() -> collectionView.refreshCollectionView());
		case NOT_ENOUGH_DUST -> viewStageHelper.showErrorDialog("Polvere non sufficiente.");
		case DISENCHANT_OK -> Platform.runLater(() -> collectionView.refreshCollectionView());
		case CARD_NOT_OWNED -> viewStageHelper.showErrorDialog("Carta non posseduta.");

		case DECKBUILDER_OK -> showDeckBuilderView();
		case MODIFYDECK_OK -> Platform.runLater(() -> {
			ButtonType okButton = new ButtonType("Ok");
			Alert alert = new Alert(AlertType.INFORMATION, "Mazzo aggiornato con successo.", okButton);
			alert.setTitle("Successo");
			alert.setHeaderText(null);
			viewStageHelper.configureAlert(alert);
			alert.showAndWait();
			deckBuilderView.reloadWorkingDeck();
		});
		case DECK_NOT_VALID -> viewStageHelper.showErrorDialog("Mazzo non valido.");
		case BATTLEDECK_OK -> Platform.runLater(() -> {
			ButtonType okButton = new ButtonType("Ok");
			Alert alert = new Alert(AlertType.INFORMATION, "Mazzo da battaglia impostato con successo.", okButton);
			alert.setTitle("Successo");
			alert.setHeaderText(null);
			viewStageHelper.configureAlert(alert);
			alert.showAndWait();
			deckBuilderView.refreshDeckEditor();
		});
		case BATTLEDECK_NOT_VALID -> viewStageHelper.showErrorDialog("Mazzo non valido come mazzo da battaglia.");

		case BACKNAVIGATION_OK -> handleBackNavigation();

		case BAD_REQUEST -> viewStageHelper.showErrorDialog("Richiesta non valida.");
		case DB_ERROR -> viewStageHelper.showErrorDialog("Errore del server.");
		default -> {
		}
		}
	}

	private void initViewController() {
		stage.setOnCloseRequest(event -> {
			if (!canCloseWindow()) {
				event.consume();
				viewStageHelper.showErrorDialog(
						"Puoi chiudere il gioco solo dalla schermata di accesso e dal menu principale.");
				return;
			}
			client.serverDisconnection();
		});
	}

	private boolean canCloseWindow() {
		if (client == null || client.getGameState() == null) {
			return true;
		}
		ClientState state = client.getGameState().getState();
		return state == ClientState.MAIN_MENU || state == ClientState.NOT_AUTHENTICATED;
	}

	private void handleBackNavigation() {
		ClientState state = client.getGameState().getState();
		switch (state) {
		case NOT_AUTHENTICATED -> showAuthenticationView();
		case MAIN_MENU -> showMainMenuView();
		default -> viewStageHelper.showErrorDialog("Stato non valido per la navigazione indietro.");
		}
	}

}