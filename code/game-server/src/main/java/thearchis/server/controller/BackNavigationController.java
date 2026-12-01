package thearchis.server.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.state.ClientState;
import thearchis.common.game.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

public class BackNavigationController {

	private static final Logger logger = LogManager
			.getLogger("[" + BackNavigationController.class.getSimpleName() + "]");

	public BackNavigationController() {
	}

	public void handleBackNavigationRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleBackNavigationRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getUser() == null) {
			logger.warn("Client #{} : handleBackNavigationRequest : " + msg.getType() + " rifiutata ("
					+ User.class.getSimpleName() + " locale null).", clientId);
			OperationResult<ClientState> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BACKNAVIGATION_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getUser().getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleBackNavigationRequest : " + msg.getType()
					+ " rifiutata (utente {} non autenticato).", clientId, nickname);
			OperationResult<ClientState> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BACKNAVIGATION_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof BackNavigationRequest)) {
			logger.warn("Client #{} : handleBackNavigationRequest : " + msg.getType()
					+ " rifiutata (payload non di tipo " + BackNavigationRequest.class.getSimpleName() + ").",
					clientId);
			OperationResult<ClientState> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BACKNAVIGATION_RESPONSE, result));
			return;
		}

		BackNavigationRequest backNavigationData = (BackNavigationRequest) msg.getData();
		ClientState destination = backNavigationData.getDestination();
		ClientState start = clientHandler.getClientState();

		if (!isValidTransition(start, destination)) {
			logger.warn("Client #{} : handleBackNavigationRequest : Tentativo di navigazione non valida ({} -> {}).",
					clientId, start, destination);
			OperationResult<ClientState> result = new OperationResult<>(OperationStatus.BAD_REQUEST, start);
			clientHandler.sendMessage(new Message(MessageType.BACKNAVIGATION_RESPONSE, result));
			return;
		}

		clientHandler.setClientState(destination);
		logger.info("Client #{} : handleBackNavigationRequest : Transizione completata con successo ({} -> {}).",
				clientId, start, destination);

		OperationResult<ClientState> result = new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, destination);
		clientHandler.sendMessage(new Message(MessageType.BACKNAVIGATION_RESPONSE, result));
	}

	private boolean isValidTransition(ClientState start, ClientState destination) {
		return switch (start) {
		case IN_COLLECTION, IN_DECKBUILDER, IN_SHOP, IN_QUEUE -> destination == ClientState.MAIN_MENU;
		case MAIN_MENU -> destination == ClientState.LOGOUT;
		case IN_GAME, NOT_AUTHENTICATED, LOGOUT -> false;
		default -> false;
		};
	}

}
