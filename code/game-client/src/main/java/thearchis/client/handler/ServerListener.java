package thearchis.client.handler;

import java.io.IOException;
import java.io.ObjectInputStream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.DeckBuilderResponse;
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

		case DECKBUILDER_RESPONSE -> handleDeckBuilderResponse(msg);
		case MODIFYDECK_RESPONSE -> handleModifyDeckResponse(msg);
		case BATTLEDECK_RESPONSE -> handleBattleDeckResponse(msg);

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

		logger.info("handleRegisterResponse : Esito " + MessageType.REGISTER_REQUEST + " -> {}.", result.getStatus());
		client.notifyObservers(result);
	}

	private void handleLoginResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleLoginResponse : Esito " + MessageType.LOGIN_REQUEST + " -> {}.", status);

		if (status == OperationStatus.LOGIN_OK) {
			if (result.getData() instanceof User user) {
				client.getGameState().setUser(user);
				client.getGameState().setState(ClientState.MAIN_MENU);
			} else {
				logger.fatal("ERRORE FATALE : Login : " + OperationStatus.LOGIN_OK
						+ " ma il payload ricevuto non contiene un oggetto " + User.class.getSimpleName()
						+ " valido. Disconnessione.");
				client.serverDisconnection();
				return;
			}
		}

		client.notifyObservers(result);
	}

	private void handleCollectionResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleCollectionResponse : Esito " + MessageType.COLLECTION_REQUEST + " -> {}.", status);

		if (status == OperationStatus.COLLECTION_OK) {
			if (!(result.getData() instanceof Collection collection)) {
				logger.fatal("ERRORE FATALE : Collezione : " + OperationStatus.COLLECTION_OK
						+ " ma il payload ricevuto non contiene una " + Collection.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("ERRORE FATALE : Collezione : " + Collection.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCollection(collection);
			client.getGameState().setState(ClientState.IN_COLLECTION);
		}

		client.notifyObservers(result);
	}

	private void handleCraftResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleCraftResponse : Esito " + MessageType.CRAFT_REQUEST + " -> {}.", status);

		if (status == OperationStatus.CRAFT_OK) {
			if (!(result.getData() instanceof Collection collection)) {
				logger.fatal("ERRORE FATALE : Craft : " + OperationStatus.CRAFT_OK
						+ " ma il payload ricevuto non contiene una " + Collection.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("ERRORE FATALE : Craft : " + Collection.class.getSimpleName() + " valida ma l'oggetto "
						+ User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCollection(collection);
		}

		client.notifyObservers(result);
	}

	private void handleDisenchantResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleDisenchantResponse : Esito " + MessageType.DISENCHANT_REQUEST + " -> {}.", status);

		if (status == OperationStatus.DISENCHANT_OK) {
			if (!(result.getData() instanceof Collection collection)) {
				logger.fatal("ERRORE FATALE : Disenchant : " + OperationStatus.DISENCHANT_OK
						+ " ma il payload ricevuto non contiene una " + Collection.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("ERRORE FATALE : Disenchant : " + Collection.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCollection(collection);
		}

		client.notifyObservers(result);
	}

	private void handleShopResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleShopResponse : Esito " + MessageType.SHOP_REQUEST + " -> {}.", status);

		if (status == OperationStatus.SHOP_OK) {
			if (!(result.getData() instanceof Integer coins) || coins < 0) {
				logger.fatal("ERRORE FATALE : Shop : " + OperationStatus.SHOP_OK
						+ " ma il payload ricevuto non contiene un valore coins valido. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("ERRORE FATALE : Shop : Coins validi ma l'oggetto " + User.class.getSimpleName()
						+ " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCoins(coins);
			client.getGameState().setState(ClientState.IN_SHOP);
		}

		client.notifyObservers(result);
	}

	private void handleBuyResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleBuyResponse : Esito " + MessageType.BUY_REQUEST + " -> {}.", status);

		if (status == OperationStatus.BUY_OK) {
			if (!(result.getData() instanceof BuyResponse buyResponse) || buyResponse.getCoins() < 0
					|| buyResponse.getCollection() == null || buyResponse.getCards() == null) {
				logger.fatal("ERRORE FATALE : Buy : " + OperationStatus.BUY_OK
						+ " ma il payload ricevuto non è valido. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("ERRORE FATALE : Buy : " + BuyResponse.class.getSimpleName() + " valida ma l'oggetto "
						+ User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			client.getGameState().getUser().setCoins(buyResponse.getCoins());
			client.getGameState().getUser().setCollection(buyResponse.getCollection());
		}

		client.notifyObservers(result);
	}

	private void handleDeckBuilderResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleDeckBuilderResponse : Esito " + MessageType.DECKBUILDER_REQUEST + " -> {}.", status);

		if (status == OperationStatus.DECKBUILDER_OK) {
			if (!(result.getData() instanceof DeckBuilderResponse deckBuilderResponse)
					|| deckBuilderResponse.getDeckList() == null) {
				logger.fatal("ERRORE FATALE : DeckBuilder : " + OperationStatus.DECKBUILDER_OK
						+ " ma il payload ricevuto non contiene una " + DeckBuilderResponse.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("ERRORE FATALE : DeckBuilder : " + DeckBuilderResponse.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}
			DeckList deckList = deckBuilderResponse.getDeckList();
			client.getGameState().getUser().setDeckList(deckList);
			client.getGameState().setState(ClientState.IN_DECKBUILDER);
		}

		client.notifyObservers(result);
	}

	private void handleModifyDeckResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleModifyDeckResponse : Esito " + MessageType.MODIFYDECK_REQUEST + " -> {}.", status);

		if (status == OperationStatus.MODIFYDECK_OK) {
			if (!(result.getData() instanceof DeckBuilderResponse deckBuilderResponse)
					|| deckBuilderResponse.getDeckList() == null) {
				logger.fatal("ERRORE FATALE : ModifyDeck : " + OperationStatus.MODIFYDECK_OK
						+ " ma il payload ricevuto non contiene una " + DeckBuilderResponse.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("ERRORE FATALE : ModifyDeck : " + DeckBuilderResponse.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			DeckList deckList = deckBuilderResponse.getDeckList();
			client.getGameState().getUser().setDeckList(deckList);
		} else if (status == OperationStatus.DECK_NOT_VALID) {
			if (result.getData() instanceof DeckBuilderResponse deckBuilderResponse
					&& deckBuilderResponse.getDeckList() != null && client.getGameState().getUser() != null) {
				DeckList deckList = deckBuilderResponse.getDeckList();
				client.getGameState().getUser().setDeckList(deckList);
				logger.warn("handleModifyDeckResponse : Mazzo non valido, ripristinata DeckList precedente.");
			}
		}

		client.notifyObservers(result);
	}

	private void handleBattleDeckResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleBattleDeckResponse : Esito " + MessageType.BATTLEDECK_REQUEST + " -> {}.", status);

		if (status == OperationStatus.BATTLEDECK_OK) {
			if (!(result.getData() instanceof DeckBuilderResponse deckBuilderResponse)
					|| deckBuilderResponse.getDeckList() == null) {
				logger.fatal("ERRORE FATALE : BattleDeck : " + OperationStatus.BATTLEDECK_OK
						+ " ma il payload ricevuto non contiene una " + DeckBuilderResponse.class.getSimpleName()
						+ " valida. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			if (client.getGameState().getUser() == null) {
				logger.fatal("ERRORE FATALE : BattleDeck : " + DeckBuilderResponse.class.getSimpleName()
						+ " valida ma l'oggetto " + User.class.getSimpleName() + " locale è null. Disconnessione.");
				client.serverDisconnection();
				return;
			}

			DeckList deckList = deckBuilderResponse.getDeckList();
			client.getGameState().getUser().setDeckList(deckList);
		} else if (status == OperationStatus.BATTLEDECK_NOT_VALID) {
			if (result.getData() instanceof DeckBuilderResponse deckBuilderResponse
					&& deckBuilderResponse.getDeckList() != null && client.getGameState().getUser() != null) {
				DeckList deckList = deckBuilderResponse.getDeckList();
				client.getGameState().getUser().setDeckList(deckList);
				logger.warn(
						"handleBattleDeckResponse : Mazzo non valido per la battaglia, ripristinata DeckList precedente.");
			}
		}

		client.notifyObservers(result);
	}

	private void handleBackNavigationResponse(Message msg) {
		OperationResult<?> result = extractAndValidateResult(msg);
		if (result == null) {
			return;
		}
		OperationStatus status = result.getStatus();
		logger.info("handleBackNavigationResponse : Esito " + MessageType.BACKNAVIGATION_REQUEST + " -> {}.", status);

		if (status == OperationStatus.BACKNAVIGATION_OK) {
			if (result.getData() instanceof ClientState destination) {
				client.getGameState().setState(destination);
				if (destination == ClientState.NOT_AUTHENTICATED) {
					client.clearUser();
				}
			} else {
				logger.fatal("ERRORE FATALE : BackNavigation : " + OperationStatus.BACKNAVIGATION_OK
						+ " ma il payload ricevuto non contiene un oggetto " + ClientState.class.getSimpleName()
						+ " valido. Disconnessione.");
				client.serverDisconnection();
				return;
			}
		}

		client.notifyObservers(result);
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