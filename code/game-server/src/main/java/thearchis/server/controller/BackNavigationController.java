package thearchis.server.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.user.User;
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

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleBackNavigationRequest : " + msg.getType() + " rifiutata ("
					+ User.class.getSimpleName() + " locale null).", clientId);
			OperationResult<ClientState> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BACKNAVIGATION_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getGameState().getUser().getNickname();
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

		ClientState start = clientHandler.getGameState().getState();
		ClientState destination = getDestination(start);

		if (destination == start) {
			logger.warn(
					"Client #{} : handleBackNavigationRequest : Tentativo di backNavigation non valido (partenza da {}).",
					clientId, start);
			OperationResult<ClientState> result = new OperationResult<>(OperationStatus.BAD_REQUEST, start);
			clientHandler.sendMessage(new Message(MessageType.BACKNAVIGATION_RESPONSE, result));
			return;
		}

		clientHandler.getGameState().setState(destination);

		if (destination == ClientState.NOT_AUTHENTICATED) {
			server.removeAuthenticatedUser(nickname);
			clientHandler.clearUser();
			logger.info("Client #{} : handleBackNavigationRequest : Logout completato per l'utente {} ({} -> {}).",
					clientId, nickname, start, destination);
		} else {
			logger.info("Client #{} : handleBackNavigationRequest : Transizione completata con successo ({} -> {}).",
					clientId, start, destination);
		}

		OperationResult<ClientState> result = new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, destination);
		clientHandler.sendMessage(new Message(MessageType.BACKNAVIGATION_RESPONSE, result));
	}

	private ClientState getDestination(ClientState start) {
		return switch (start) {
		case MAIN_MENU -> ClientState.NOT_AUTHENTICATED;
		case IN_COLLECTION, IN_DECKBUILDER, IN_SHOP, IN_QUEUE -> ClientState.MAIN_MENU;
		default -> start;
		};
	}

}
