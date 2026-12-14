package thearchis.client.gui;

import java.util.List;

import javafx.application.Platform;
import javafx.stage.Stage;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.gui.views.AuthenticationView;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.views.MainMenuView;
import thearchis.client.gui.views.ShopView;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.state.ClientState;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.OperationResult;

public class ViewController implements ClientObserver {

	private final ViewStageHelper viewStageHelper;
	private final AuthenticationView authenticationView;
	private final MainMenuView mainMenuView;
	private final ShopView shopView;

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
			List<Card> openedCards = buyResponse.getCards();
			Platform.runLater(() -> {
				shopView.updateCoinsBalance(client.getGameState().getUser().getCoins());
				shopView.handlePackOpening(openedCards);
			});
		}
		case NOT_ENOUGH_COINS -> viewStageHelper.showErrorDialog("Monete non sufficienti.");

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
						"Puoi chiudere il gioco solo dalla schermata di accesso o dal menu principale.");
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