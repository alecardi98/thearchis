package thearchis.client.handler;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.card.Card;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.user.Collection;
import thearchis.common.game.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

public class ServerListener implements Runnable {

	private static final Logger logger = LogManager.getLogger("[" + ServerListener.class.getSimpleName() + "]");
	private final ObjectInputStream in;
	private final Client client;
	private volatile boolean running = true;

	public ServerListener(ObjectInputStream in, Client client) {
		if (in == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : in non può essere null.");
		}
		this.in = in;

		if (client == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : client non può essere null.");
		}
		this.client = client;
	}

	@Override
	public void run() {
		try {
			Object obj;
			while (running && (obj = in.readObject()) != null) {

				if (obj instanceof Message msg) {
					processMessage(msg);
				} else {
					logger.warn("run : Oggetto {} ricevuto non riconosciuto.", obj.getClass().getSimpleName());
				}
			}
		} catch (IOException | ClassNotFoundException e) {
			if (!running) { // Disconnessione avviata volontariamente dal Client
				logger.info("run : " + this.getClass().getSimpleName() + " arrestato correttamente.");
			} else {
				logger.error("run : Comunicazione con il server persa in modo inatteso ({}).", e.getMessage());
			}
		} finally {
			if (running) {
				client.serverDisconnection();
			}
		}
	}

	public void stopListener() {
		this.running = false;
	}

	private void processMessage(Message msg) {
		if (msg == null) {
			logger.warn(
					"processMessage : " + Message.class.getSimpleName() + " null ricevuto dal server, non processato.");
			return;
		}

		if (msg.getType() == null) {
			logger.warn("processMessage : " + Message.class.getSimpleName() + " con "
					+ MessageType.class.getSimpleName() + " null ricevuto dal server, non processato.");
			return;
		}

		switch (msg.getType()) {
		case REGISTER_RESPONSE -> handleRegisterResponse(msg);
		case LOGIN_RESPONSE -> handleLoginResponse(msg);
		case COLLECTION_RESPONSE -> handleCollectionResponse(msg);
		case CRAFT_RESPONSE -> handleCraftResponse(msg);
		case DISENCHANT_RESPONSE -> handleDisenchantResponse(msg);
		case SHOP_RESPONSE -> handleShopResponse(msg);
		case BUY_RESPONSE -> handleBuyResponse(msg);

		case BACKNAVIGATION_RESPONSE -> handleBackNavigationResponse(msg);

		default ->
			logger.warn("processMessage : " + MessageType.class.getSimpleName() + " {} non gestito, non processato.",
					msg.getType());
		}

	}

	private void handleRegisterResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}

		OperationStatus status = result.getStatus();
		logger.info("handleRegisterResponse : Esito " + MessageType.REGISTER_REQUEST + " -> {}.", status);

		switch (status) {
		case REGISTER_OK -> System.out.println("[GUI] Registrazione : registrazione riuscita.");
		case NICKNAME_ALREADY_EXISTS -> System.out.println("[GUI] Registrazione : nickname già esistente.");
		case BAD_REQUEST -> System.out.println("[GUI] Registrazione : richiesta non valida.");
		case DB_ERROR -> System.out.println("[GUI] Registrazione : errore del server/database.");
		default -> System.out.println("[GUI] Registrazione : risposta sconosciuta.");
		}
	}

	private void handleLoginResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();

		logger.info("handleLoginResponse : Esito " + MessageType.LOGIN_REQUEST + " -> {}.", status);

		switch (status) {
		case LOGIN_OK -> {
			if (result.getData() instanceof User user) {
				System.out.println("[GUI] Login : login riuscito.");
				client.getGameState().setUser(user);
				client.getGameState().setState(ClientState.MAIN_MENU);
			} else {
				logger.fatal("[GUI] ERRORE FATALE : Login : " + OperationStatus.LOGIN_OK
						+ " ma il payload ricevuto non contiene un oggetto " + User.class.getSimpleName()
						+ " valido. Disconnessione.");
				client.serverDisconnection();
				return;
			}
		}
		case INVALID_CREDENTIALS -> System.out.println("[GUI] Login : credenziali errate.");
		case ALREADY_LOGGED_IN -> System.out.println("[GUI] Login : utente già loggato.");
		case BAD_REQUEST -> System.out.println("[GUI] Login : richiesta non valida.");
		case DB_ERROR -> System.out.println("[GUI] Login : errore del server/database.");
		default -> System.out.println("[GUI] Login : risposta sconosciuta.");
		}
	}

	private void handleCollectionResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();

		logger.info("handleCollectionResponse : Esito " + MessageType.COLLECTION_REQUEST + " -> {}.", status);

		switch (status) {
		case COLLECTION_OK -> {
			if (!(result.getData() instanceof Collection collection)) {
				logger.fatal("[GUI] ERRORE FATALE : Collezione : " + OperationStatus.COLLECTION_OK
						+ " ma il payload ricevuto non contiene una " + Collection.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("[GUI] ERRORE FATALE : Collezione : " + Collection.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCollection(collection);
			client.getGameState().setState(ClientState.IN_COLLECTION);
			System.out.println("[GUI] Collezione : collezione caricata con successo.");
		}
		case BAD_REQUEST -> System.out.println("[GUI] Collezione : richiesta non valida.");
		case DB_ERROR -> System.out.println("[GUI] Collezione : errore del server/database.");
		default -> System.out.println("[GUI] Collezione : risposta sconosciuta.");
		}
	}

	private void handleCraftResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();

		logger.info("handleCraftResponse : Esito " + MessageType.CRAFT_REQUEST + " -> {}.", status);

		switch (status) {
		case CRAFT_OK -> {
			if (!(result.getData() instanceof Collection collection)) {
				logger.fatal("[GUI] ERRORE FATALE : Craft : " + OperationStatus.CRAFT_OK
						+ " ma il payload ricevuto non contiene una " + Collection.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("[GUI] ERRORE FATALE : Craft : " + Collection.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCollection(collection);
			System.out.println("[GUI] Craft : carta creata con successo.");
		}
		case NOT_ENOUGH_DUST -> System.out.println("[GUI] Craft : polvere insufficiente.");
		case BAD_REQUEST -> System.out.println("[GUI] Craft : richiesta non valida.");
		case DB_ERROR -> System.out.println("[GUI] Craft : errore del server/database.");
		default -> System.out.println("[GUI] Craft : risposta sconosciuta.");
		}
	}

	private void handleDisenchantResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();

		logger.info("handleDisenchantResponse : Esito " + MessageType.DISENCHANT_REQUEST + " -> {}.", status);

		switch (status) {
		case DISENCHANT_OK -> {
			if (!(result.getData() instanceof Collection collection)) {
				logger.fatal("[GUI] ERRORE FATALE : Disenchant : " + OperationStatus.DISENCHANT_OK
						+ " ma il payload ricevuto non contiene una " + Collection.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("[GUI] ERRORE FATALE : Disenchant : " + Collection.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCollection(collection);
			System.out.println("[GUI] Disenchant : carta disincantata con successo.");
		}
		case CARD_NOT_OWNED -> System.out.println("[GUI] Disenchant : carta non posseduta.");
		case BAD_REQUEST -> System.out.println("[GUI] Disenchant : richiesta non valida.");
		case DB_ERROR -> System.out.println("[GUI] Disenchant : errore del server/database.");
		default -> System.out.println("[GUI] Disenchant : risposta sconosciuta.");
		}
	}

	private void handleShopResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();

		logger.info("handleShopResponse : Esito " + MessageType.SHOP_REQUEST + " -> {}.", status);

		switch (status) {
		case SHOP_OK -> {
			if (!(result.getData() instanceof Integer coins) || coins < 0) {
				logger.fatal("[GUI] ERRORE FATALE : Shop : " + OperationStatus.SHOP_OK
						+ " ma il payload ricevuto non contiene un valore coins valido. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("[GUI] ERRORE FATALE : Shop : Coins validi ma l'oggetto " + User.class.getSimpleName()
						+ " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCoins(coins);
			client.getGameState().setState(ClientState.IN_SHOP);
			System.out.println("[GUI] Shop : shop caricato con successo (" + coins + " monete possedute).");
		}
		case BAD_REQUEST -> System.out.println("[GUI] Shop : richiesta non valida.");
		case DB_ERROR -> System.out.println("[GUI] Shop : errore del server/database.");
		default -> System.out.println("[GUI] Shop : risposta sconosciuta.");
		}
	}

	private void handleBuyResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();

		logger.info("handleBuyResponse : Esito " + MessageType.BUY_REQUEST + " -> {}.", status);

		switch (status) {
		case BUY_OK -> {
			if (!(result.getData() instanceof BuyResponse data) || data.getCoins() < 0 || data.getCollection() == null
					|| data.getCards() == null) {
				logger.fatal("[GUI] ERRORE FATALE : Buy : " + OperationStatus.BUY_OK
						+ " ma il payload ricevuto non è valido. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("[GUI] ERRORE FATALE : Buy : " + BuyResponse.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCoins(data.getCoins());
			client.getGameState().getUser().setCollection(data.getCollection());
			List<Card> cards = data.getCards();
			System.out.println(
					"[GUI] Buy : acquisto effettuato con successo (" + data.getCoins() + " monete rimanenti).");
		}
		case NOT_ENOUGH_COINS -> System.out.println("[GUI] Buy : monete insufficienti.");
		case BAD_REQUEST -> System.out.println("[GUI] Buy : richiesta non valida.");
		case DB_ERROR -> System.out.println("[GUI] Buy : errore del server/database.");
		default -> System.out.println("[GUI] Buy : risposta sconosciuta.");
		}
	}

	private void handleBackNavigationResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();

		logger.info("handleBackNavigationResponse : Esito " + MessageType.BACKNAVIGATION_REQUEST + " -> {}.", status);

		switch (status) {
		case BACKNAVIGATION_OK -> {
			if (result.getData() instanceof ClientState destination) {
				client.getGameState().setState(destination);
				if (destination == ClientState.NOT_AUTHENTICATED) {
					client.clearUser();
					System.out.println("[GUI] BackNavigation : logout effettuato con successo.");
				} else {
					System.out.println("[GUI] BackNavigation : arrivato a " + destination + " con successo.");
				}
			} else {
				logger.fatal("[GUI] ERRORE FATALE : BackNavigation : " + OperationStatus.BACKNAVIGATION_OK
						+ " ma il payload ricevuto non contiene un oggetto " + ClientState.class.getSimpleName()
						+ " valido. Disconnessione.");
				client.serverDisconnection();
				return;
			}
		}
		case BAD_REQUEST -> System.out.println("[GUI] BackNavigation : richiesta non valida.");
		default -> System.out.println("[GUI] BackNavigation : risposta sconosciuta.");
		}
	}

	/*
	 * Helper per il controllo della correttezza dei messaggi del Server
	 */
	private OperationResult<?> extractAndValidateResult(Message msg) {
		if (msg.getData() == null) {
			logger.warn("extractAndValidateResult : " + Message.class.getSimpleName()
					+ " con payload null ricevuto dal server, non processato.");
			return null;
		}

		if (!(msg.getData() instanceof OperationResult<?> result)) {
			logger.warn("extractAndValidateResult : " + Message.class.getSimpleName() + " con payload non di tipo "
					+ OperationResult.class.getSimpleName() + " ricevuto dal server, non processato.");
			return null;
		}

		if (result.getStatus() == null) {
			logger.warn("extractAndValidateResult : " + OperationResult.class.getSimpleName()
					+ " con status null ricevuto dal server, non processato.");
			return null;
		}

		return result;
	}

}