package thearchis.client.handler;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.AuthenticationRequest;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.request.CollectionRequest;
import thearchis.common.message.request.ShopRequest;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.user.User;

public class Client {
	private static final Logger logger = LogManager.getLogger("[" + Client.class.getSimpleName() + "]");
	private ObjectOutputStream out;
	private ObjectInputStream in;
	private Socket socket;
	private ServerListener serverListener;
	private final AtomicBoolean isDisconnecting = new AtomicBoolean(false);

	private ClientState state;
	private User user;

	private static final String HOST = "localhost";
//	private static final String HOST = "204.216.208.188";
	private static final int PORT = 443;

	public Client() {
		state = ClientState.NOT_AUTHENTICATED;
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
		if (user == null) {
			logger.error("sendCollectionRequest : Errore nell'invio della " + MessageType.COLLECTION_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		CollectionRequest collectionData = new CollectionRequest();
		Message msg = new Message(MessageType.COLLECTION_REQUEST, collectionData);
		sendMessage(msg);
	}

	public synchronized void sendCraftRequest(int cardId) {
		if (user == null) {
			logger.error("sendCraftRequest : Errore nell'invio della " + MessageType.CRAFT_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		if (cardId <= 0) {
			logger.error("sendCraftRequest : Errore nell'invio della " + MessageType.CRAFT_REQUEST
					+ " (cardId non valido).");
			return;
		}
		CollectionRequest collectionData = new CollectionRequest(cardId);
		Message msg = new Message(MessageType.CRAFT_REQUEST, collectionData);
		sendMessage(msg);
	}

	public synchronized void sendDisenchantRequest(int cardId) {
		if (user == null) {
			logger.error("sendDisenchantRequest : Errore nell'invio della " + MessageType.DISENCHANT_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		if (cardId <= 0) {
			logger.error("sendDisenchantRequest : Errore nell'invio della " + MessageType.DISENCHANT_REQUEST
					+ " (cardId non valido).");
			return;
		}
		CollectionRequest collectionData = new CollectionRequest(cardId);
		Message msg = new Message(MessageType.DISENCHANT_REQUEST, collectionData);
		sendMessage(msg);
	}

	public synchronized void sendBackNavigationRequest(ClientState destination) {
		if (user == null) {
			logger.error("sendBackNavigationRequest : Errore nell'invio della " + MessageType.BACKNAVIGATION_REQUEST
					+ " (" + User.class.getSimpleName() + " locale null).");
			return;
		}
		if (destination == null) {
			logger.error("sendBackNavigationRequest : Errore nell'invio della " + MessageType.BACKNAVIGATION_REQUEST
					+ " (destination null).");
			return;
		}
		BackNavigationRequest backNavigationData = new BackNavigationRequest(destination);
		Message msg = new Message(MessageType.BACKNAVIGATION_REQUEST, backNavigationData);
		sendMessage(msg);
	}

	public synchronized void sendShopRequest() {
		if (user == null) {
			logger.error("sendShopRequest : Errore nell'invio della " + MessageType.SHOP_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		ShopRequest shopData = new ShopRequest();
		Message msg = new Message(MessageType.SHOP_REQUEST, shopData);
		sendMessage(msg);
	}

	public synchronized void sendBuyRequest(CardSet set) {
		if (user == null) {
			logger.error("sendBuyRequest : Errore nell'invio della " + MessageType.BUY_REQUEST + " ("
					+ User.class.getSimpleName() + " locale null).");
			return;
		}
		if (set == CardSet.BASE_SET || set == null) {
			logger.error("sendBuyRequest : Errore nell'invio della " + MessageType.BUY_REQUEST + " (set null o "
					+ CardSet.BASE_SET + ").");
			return;
		}
		ShopRequest shopData = new ShopRequest(set);
		Message msg = new Message(MessageType.BUY_REQUEST, shopData);
		sendMessage(msg);
	}

	/*
	 * Getter & Setter
	 */
	public void setUser(User user) {
		if (user == null) {
			logger.error("setUser : Non può settare user null.");
			return;
		}
		this.user = user;
	}

	public User getUser() {
		return user;
	}

	public void setState(ClientState state) {
		if (state == null) {
			logger.error("setState : Non può settare state null.");
			return;
		}
		this.state = state;
	}

}