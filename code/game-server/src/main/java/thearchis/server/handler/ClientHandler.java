package thearchis.server.handler;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.state.ClientState;
import thearchis.common.game.user.User;
import thearchis.common.message.Message;

public class ClientHandler implements Runnable {

	private static final Logger logger = LogManager.getLogger("[" + ClientHandler.class.getSimpleName() + "]");

	private final Socket socket;
	private ObjectOutputStream out;
	private ObjectInputStream in;

	private final int clientId;
	private ClientState clientState;
	private User user;

	public ClientHandler(Socket socket, int clientId) {
		if (socket == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : socket non può essere null.");
		}
		this.socket = socket;

		this.clientId = clientId;
		clientState = ClientState.NOT_AUTHENTICATED;
	}

	public void init() throws IOException {
		out = new ObjectOutputStream(socket.getOutputStream());
		out.flush();
		in = new ObjectInputStream(socket.getInputStream());
	}

	@Override
	public void run() {
		try {
			Object obj;
			while ((obj = in.readObject()) != null) {
				if (obj instanceof Message msg) {
					MessageDispatcher.getInstance().dispatch(this, msg);
				} else {
					logger.warn("Client #{} : run : Oggetto {} non riconosciuto ricevuto dal socket.", clientId,
							obj.getClass().getSimpleName());
				}
			}
		} catch (IOException | ClassNotFoundException e) {
			logger.info("Client #{} : run : Connessione interrotta con il client.", clientId);
		} finally {
			cleanUp();
		}
	}

	public void cleanUp() {
		try {
			if (in != null)
				in.close();
			if (out != null)
				out.close();
			if (socket != null && !socket.isClosed())
				socket.close();
		} catch (IOException e) {
			logger.debug("Client #{} : cleanUp : Socket del client già chiuso o non raggiungibile.", clientId);
		} finally {
			Server.getInstance().removeClient(clientId);
		}
	}

	public synchronized void sendMessage(Object msg) {
		if (msg == null) {
			logger.error("Client #{} : sendMessage : Impossibile inviare messaggio al client ("
					+ Message.class.getSimpleName() + " null).", clientId);
			return;
		}
		if (out == null) {
			logger.error(
					"Client #{} : sendMessage : Impossibile inviare messaggio al client (objectOutputStream non inizializzato).",
					clientId);
			return;
		}
		try {
			out.writeObject(msg);
			out.flush();
		} catch (IOException e) {
			logger.error("Client #{} : sendMessage : Errore I/O durante l'invio del pacchetto al client ({}).",
					clientId, e.getMessage());
		}
	}

	public void clearUser() {
		this.user = null;
	}

	/*
	 * Getter & Setter
	 */
	public int getClientId() {
		return clientId;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		if (user == null) {
			logger.error("Client #{} : setuser : Non può settare user null.", clientId);
			return;
		}
		this.user = user;
	}

	public ClientState getClientState() {
		return clientState;
	}

	public void setClientState(ClientState clientState) {
		if (clientState == null) {
			logger.error("Client #{} : setClientState : Non può settare clientState null.", clientId);
			return;
		}
		this.clientState = clientState;
	}
}