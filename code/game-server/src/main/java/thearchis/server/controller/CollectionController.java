package thearchis.server.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.collection.CollectionRequest;
import thearchis.common.message.request.collection.CraftDisenchantRequest;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.db.CollectionRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

public class CollectionController {

	private static final Logger logger = LogManager.getLogger("[" + CollectionController.class.getSimpleName() + "]");

	private CollectionRepository collectionRepository;

	public CollectionController(CollectionRepository collectionRepository) {
		this.collectionRepository = collectionRepository;
	}

	public void handleCollectionRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleCollectionRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleCollectionRequest: " + msg.getType() + " rifiutata ("
					+ User.class.getSimpleName() + " locale null).", clientId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.COLLECTION_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getGameState().getUser().getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleCollectionRequest : " + msg.getType()
					+ " rifiutata (utente {} non autenticato).", clientId, nickname);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.COLLECTION_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof CollectionRequest)) {
			logger.warn("Client #{} : handleCollectionRequest : " + msg.getType() + " rifiutata (payload non di tipo "
					+ CollectionRequest.class.getSimpleName() + ").", clientId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.COLLECTION_RESPONSE, result));
			return;
		}

		OperationResult<Collection> result = collectionRepository.getUserCollection(nickname);
		OperationStatus status = result.getStatus();
		Collection collection = result.getData();

		if (status == OperationStatus.COLLECTION_OK && collection != null) {
			clientHandler.getGameState().getUser().setCollection(collection);
			clientHandler.getGameState().setState(ClientState.IN_COLLECTION);
		}

		clientHandler.sendMessage(new Message(MessageType.COLLECTION_RESPONSE, result));
		logger.info("Client #{} : handleCollectionRequest : Esito " + msg.getType() + " inviato (status {}).", clientId,
				status);
	}

	public void handleCraftRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleCraftRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleCraftRequest : " + msg.getType() + " rifiutata ("
					+ User.class.getSimpleName() + " locale null).", clientId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.CRAFT_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getGameState().getUser().getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn(
					"Client #{} : handleCraftRequest : " + msg.getType() + " rifiutata (utente {} non autenticato).",
					clientId, nickname);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.CRAFT_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof CraftDisenchantRequest)) {
			logger.warn("Client #{} : handleCraftRequest : " + msg.getType() + " rifiutata (payload non di tipo "
					+ CraftDisenchantRequest.class.getSimpleName() + ").", clientId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.CRAFT_RESPONSE, result));
			return;
		}

		CraftDisenchantRequest cardToCraft = (CraftDisenchantRequest) msg.getData();
		int cardId = cardToCraft.getCardId();

		Card card = MasterSet.getInstance().getCardById(cardId);
		if (card == null) {
			logger.warn("Client #{} : handleCraftRequest : " + msg.getType() + " fallita (carta #{} non trovata nel "
					+ MasterSet.class.getSimpleName() + ").", clientId, cardId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.CRAFT_RESPONSE, result));
			return;
		}

		if (card.isConstrained()) {
			logger.warn("Client #{} : handleCraftRequest : " + msg.getType() + " rifiutata (carta #{} vincolata).",
					clientId, cardId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.CRAFT_RESPONSE, result));
			return;
		}

		int craftCost = card.getCraftCost();

		OperationResult<Collection> result = collectionRepository.craftCard(nickname, cardId, craftCost);

		Collection collection = result.getData();

		if (result.getStatus() == OperationStatus.CRAFT_OK && collection != null) {
			clientHandler.getGameState().getUser().setCollection(collection);
		}

		clientHandler.sendMessage(new Message(MessageType.CRAFT_RESPONSE, result));

		OperationStatus status = result.getStatus();
		logger.info("Client #{} : handleCraftRequest : Esito " + msg.getType() + " per carta #{} inviato (status {}).",
				clientId, cardId, status);
	}

	public void handleDisenchantRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleDisenchantRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleDisenchantRequest : " + msg.getType() + " rifiutata ("
					+ User.class.getSimpleName() + " locale null).", clientId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.DISENCHANT_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getGameState().getUser().getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleDisenchantRequest : " + msg.getType()
					+ " rifiutata (utente {} non autenticato).", clientId, nickname);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.DISENCHANT_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof CraftDisenchantRequest)) {
			logger.warn("Client #{} : handleDisenchantRequest : " + msg.getType() + " rifiutata (payload non di tipo "
					+ CraftDisenchantRequest.class.getSimpleName() + ").", clientId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.DISENCHANT_RESPONSE, result));
			return;
		}

		CraftDisenchantRequest cardToDisenchant = (CraftDisenchantRequest) msg.getData();
		int cardId = cardToDisenchant.getCardId();

		Card card = MasterSet.getInstance().getCardById(cardId);
		if (card == null) {
			logger.warn("Client #{} : handleDisenchantRequest : " + msg.getType()
					+ " fallita (carta #{} non trovata nel " + MasterSet.class.getSimpleName() + ").", clientId,
					cardId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.DISENCHANT_RESPONSE, result));
			return;
		}

		if (card.isConstrained()) {
			logger.warn("Client #{} : handleDisenchantRequest : " + msg.getType() + " rifiutata (carta #{} vincolata).",
					clientId, cardId);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.DISENCHANT_RESPONSE, result));
			return;
		}

		int disenchantValue = card.getDisenchantValue();

		OperationResult<Collection> result = collectionRepository.disenchantCard(nickname, cardId, disenchantValue);
		if (result.getStatus() == OperationStatus.DISENCHANT_OK && result.getData() != null) {
			clientHandler.getGameState().getUser().setCollection(result.getData());
		}

		clientHandler.sendMessage(new Message(MessageType.DISENCHANT_RESPONSE, result));

		OperationStatus status = result.getStatus();
		logger.info(
				"Client #{} : handleDisenchantRequest : Esito " + msg.getType() + " per carta #{} inviato (status {}).",
				clientId, cardId, status);
	}

}