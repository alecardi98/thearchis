package thearchis.server.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.DeckBuilderRequest;
import thearchis.common.message.response.DeckBuilderResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.db.DeckBuilderRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

public class DeckBuilderController {

	private static final Logger logger = LogManager.getLogger("[" + DeckBuilderController.class.getSimpleName() + "]");

	private final DeckBuilderRepository deckBuilderRepository;

	public DeckBuilderController(DeckBuilderRepository deckBuilderRepository) {
		this.deckBuilderRepository = deckBuilderRepository;
	}

	public void handleDeckBuilderRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleDeckBuilderRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleDeckBuilderRequest: " + msg.getType() + " rifiutata ("
					+ User.class.getSimpleName() + " locale null).", clientId);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.DECKBUILDER_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getGameState().getUser().getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleDeckBuilderRequest : " + msg.getType()
					+ " rifiutata (utente {} non autenticato).", clientId, nickname);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.DECKBUILDER_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof DeckBuilderRequest)) {
			logger.warn("Client #{} : handleDeckBuilderRequest : " + msg.getType() + " rifiutata (payload non di tipo "
					+ DeckBuilderRequest.class.getSimpleName() + ").", clientId);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.DECKBUILDER_RESPONSE, result));
			return;
		}

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData(nickname);
		OperationStatus status = result.getStatus();

		if (status == OperationStatus.DECKBUILDER_OK && result.getData() != null) {
			clientHandler.getGameState().setState(ClientState.IN_DECKBUILDER);
			clientHandler.getGameState().getUser().setDecks(result.getData().getDecks());
		}

		clientHandler.sendMessage(new Message(MessageType.DECKBUILDER_RESPONSE, result));
		logger.info("Client #{} : handleDeckBuilderRequest : Esito " + msg.getType() + " inviato (status {}).",
				clientId, status);
	}

	public void handleModifyDeckRequest(ClientHandler clientHandler, Message msg) {
		// TODO
	}

	public void handleBattleDeckRequest(ClientHandler clientHandler, Message msg) {
		// TODO
	}

}
