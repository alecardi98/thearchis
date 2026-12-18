package thearchis.client.handler;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.AuthenticationRequest;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.request.collection.CollectionRequest;
import thearchis.common.message.request.collection.CraftDisenchantRequest;
import thearchis.common.message.request.deckbuilder.BattleDeckRequest;
import thearchis.common.message.request.deckbuilder.DeckBuilderRequest;
import thearchis.common.message.request.deckbuilder.ModifyDeckRequest;
import thearchis.common.message.request.shop.BuyRequest;
import thearchis.common.message.request.shop.ShopRequest;
import thearchis.common.message.response.OperationResult;
import thearchis.client.gui.ClientObserver;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.User;

public class Client {
	private static final Logger logger = LogManager.getLogger("[" + Client.class.getSimpleName() + "]");

	private static final String HOST = "localhost";
//	private static final String HOST = "204.216.208.188";
	private static final int PORT = 443;

	private ObjectOutputStream out;
	private ObjectInputStream in;
	private Socket socket;
	private ServerListener serverListener;
	private final AtomicBoolean isDisconnecting = new AtomicBoolean(false);

	private final List<ClientObserver> observers = new CopyOnWriteArrayList<>();

	private GameState gameState;

	public Client() {
		gameState = new GameState(ClientState.NOT_AUTHENTICATED);
	}

	public void startClient() {
		serverConnection();
	}

	private void serverConnection() {
		try {
			socket = new Socket(HOST, PORT);
			logger.info("serverConnection : " + this.getClass().getSimpleName() + " connesso al server.");

			out = new ObjectOutputStream(socket.getOutputStream());
			out.flush();
			in = new ObjectInputStream(socket.getInputStream());

			serverListener = new ServerListener(in, this);
			new Thread(serverListener, ServerListener.class.getSimpleName() + "-Thread").start();
		} catch (IOException e) {
			logger.error("serverConnection : Impossibile connettersi al server, chiusura risorse ({}).",
					e.getMessage());
			if (socket != null && !socket.isClosed()) {
				try {
					socket.close();
				} catch (IOException ex) {
					logger.debug("serverConnection : Errore durante la chiusura del socket post-fallimento ({}).",
							ex.getMessage());
				}
			}
			System.exit(1);
		}
	}

	public void serverDisconnection() {
		if (!isDisconnecting.compareAndSet(false, true)) {
			return;
		}

		if (serverListener != null) {
			serverListener.stopListener();
		}

		try {
			if (in != null)
				in.close();
			if (out != null)
				out.close();
			if (socket != null && !socket.isClosed())
				socket.close();

			logger.info("serverDisconnection : " + this.getClass().getSimpleName()
					+ " disconnesso dal server con successo.");
		} catch (IOException e) {
			logger.error("serverDisconnection : Errore durante la chiusura delle risorse di rete ({}).",
					e.getMessage());
		}
	}

	public synchronized void sendMessage(Object msg) {
		if (msg == null) {
			logger.warn("sendMessage : Impossibile inviare il messaggio (" + Message.class.getSimpleName() + " null).");
			return;
		}

		if (out == null || socket == null || socket.isClosed() || !socket.isConnected()) {
			logger.warn("sendMessage : Impossibile inviare il messaggio al server (socket chiuso o non connesso).");
			return;
		}

		try {
			out.writeObject(msg);
			out.flush();
			logger.debug("sendMessage : Messaggio inviato con successo.");
		} catch (IOException e) {
			logger.error("sendMessage : Errore di I/O durante l'invio del messaggio ({}).", e.getMessage());
		}
	}

	public synchronized void sendRegisterRequest(String nickname, String password) {
		if (nickname == null || password == null || nickname.isBlank() || password.isBlank()) {
			logger.error("sendRegisterRequest : Errore nell'invio della " + MessageType.REGISTER_REQUEST
					+ " (credenziali non valide).");
			return;
		}
		AuthenticationRequest authenticationData = new AuthenticationRequest(nickname, password);
		Message msg = new Message(MessageType.REGISTER_REQUEST, authenticationData);
		sendMessage(msg);
	}

	public synchronized void sendLoginRequest(String nickname, String password) {
		if (nickname == null || password == null || nickname.isBlank() || password.isBlank()) {
			logger.error("sendLoginRequest : Errore nell'invio della " + MessageType.LOGIN_REQUEST
					+ " (credenziali non valide).");
			return;
		}
		AuthenticationRequest authenticationData = new AuthenticationRequest(nickname, password);
		Message msg = new Message(MessageType.LOGIN_REQUEST, authenticationData);
		sendMessage(msg);
	}

	public synchronized void sendCollectionRequest() {
		if (gameState.getUser() == null) {
			logger.error("sendCollectionRequest : Errore nell'invio della " + MessageType.COLLECTION_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		CollectionRequest collectionData = new CollectionRequest();
		Message msg = new Message(MessageType.COLLECTION_REQUEST, collectionData);
		sendMessage(msg);
	}

	public synchronized void sendCraftRequest(int cardId) {
		if (gameState.getUser() == null) {
			logger.error("sendCraftRequest : Errore nell'invio della " + MessageType.CRAFT_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		if (cardId <= 0) {
			logger.error("sendCraftRequest : Errore nell'invio della " + MessageType.CRAFT_REQUEST
					+ " (cardId non valido).");
			return;
		}
		CraftDisenchantRequest collectionData = new CraftDisenchantRequest(cardId);
		Message msg = new Message(MessageType.CRAFT_REQUEST, collectionData);
		sendMessage(msg);
	}

	public synchronized void sendDisenchantRequest(int cardId) {
		if (gameState.getUser() == null) {
			logger.error("sendDisenchantRequest : Errore nell'invio della " + MessageType.DISENCHANT_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		if (cardId <= 0) {
			logger.error("sendDisenchantRequest : Errore nell'invio della " + MessageType.DISENCHANT_REQUEST
					+ " (cardId non valido).");
			return;
		}
		CraftDisenchantRequest collectionData = new CraftDisenchantRequest(cardId);
		Message msg = new Message(MessageType.DISENCHANT_REQUEST, collectionData);
		sendMessage(msg);
	}

	public synchronized void sendBackNavigationRequest() {
		if (gameState.getUser() == null) {
			logger.error("sendBackNavigationRequest : Errore nell'invio della " + MessageType.BACKNAVIGATION_REQUEST
					+ " (" + User.class.getSimpleName() + " locale null).");
			return;
		}
		BackNavigationRequest backNavigationData = new BackNavigationRequest();
		Message msg = new Message(MessageType.BACKNAVIGATION_REQUEST, backNavigationData);
		sendMessage(msg);
	}

	public synchronized void sendShopRequest() {
		if (gameState.getUser() == null) {
			logger.error("sendShopRequest : Errore nell'invio della " + MessageType.SHOP_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		ShopRequest shopData = new ShopRequest();
		Message msg = new Message(MessageType.SHOP_REQUEST, shopData);
		sendMessage(msg);
	}

	public synchronized void sendBuyRequest(CardSet set) {
		if (gameState.getUser() == null) {
			logger.error("sendBuyRequest : Errore nell'invio della " + MessageType.BUY_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		if (set == CardSet.BASE_SET || set == null) {
			logger.error("sendBuyRequest : Errore nell'invio della " + MessageType.BUY_REQUEST + " (set null o "
					+ CardSet.BASE_SET + ").");
			return;
		}
		BuyRequest shopData = new BuyRequest(set);
		Message msg = new Message(MessageType.BUY_REQUEST, shopData);
		sendMessage(msg);
	}

	public synchronized void sendDeckBuilderRequest() {
		if (gameState.getUser() == null) {
			logger.error("sendDeckBuilderRequest : Errore nell'invio della " + MessageType.DECKBUILDER_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}

		DeckBuilderRequest deckBuilderData = new DeckBuilderRequest();
		Message msg = new Message(MessageType.DECKBUILDER_REQUEST, deckBuilderData);
		sendMessage(msg);
	}

	public synchronized void sendModifyDeckRequest(Deck deck) {
		if (gameState.getUser() == null) {
			logger.error("sendModifyDeckRequest : Errore nell'invio della " + MessageType.MODIFYDECK_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		if (deck == null) {
			logger.error("sendModifyDeckRequest : Errore nell'invio della " + MessageType.MODIFYDECK_REQUEST + " ("
					+ Deck.class.getSimpleName() + " null).");
			return;
		}

		ModifyDeckRequest deckBuilderData = new ModifyDeckRequest(deck);
		Message msg = new Message(MessageType.MODIFYDECK_REQUEST, deckBuilderData);
		sendMessage(msg);
	}

	public synchronized void sendBattleDeckRequest(HeroName hero) {
		if (gameState.getUser() == null) {
			logger.error("sendBattleDeckRequest : Errore nell'invio della " + MessageType.BATTLEDECK_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		if (hero == null || !hero.isPlayable()) {
			logger.error("sendBattleDeckRequest : Errore nell'invio della " + MessageType.BATTLEDECK_REQUEST + " ("
					+ HeroName.class.getSimpleName() + " non valido).");
			return;
		}

		BattleDeckRequest deckBuilderData = new BattleDeckRequest(hero);
		Message msg = new Message(MessageType.BATTLEDECK_REQUEST, deckBuilderData);
		sendMessage(msg);
	}

	public synchronized void clearUser() {
		gameState.setUser(null);
	}

	public void addObserver(ClientObserver observer) {
		if (observer != null) {
			observers.add(observer);
		}
	}

	public void removeObserver(ClientObserver observer) {
		observers.remove(observer);
	}

	public void notifyObservers(OperationResult<?> result) {
		if (result != null) {
			for (ClientObserver observer : observers) {
				observer.onServerResponse(result);
			}
		} else {
			logger.warn("notifyObservers : result non può essere null.");
		}
	}

	/*
	 * Getter & Setter
	 */
	public GameState getGameState() {
		return gameState;
	}

}