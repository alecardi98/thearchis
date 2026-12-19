package thearchis.server.controller;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.shop.Pack;
import thearchis.common.game.shop.ShopCatalog;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.shop.BuyRequest;
import thearchis.common.message.request.shop.ShopRequest;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.db.ShopRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

public class ShopController {

	private static final Logger logger = LogManager.getLogger("[" + ShopController.class.getSimpleName() + "]");

	private final ShopRepository shopRepository;

	public ShopController(ShopRepository shopRepository) {
		this.shopRepository = shopRepository;
	}

	public void handleShopRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleShopRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleShopRequest: " + msg.getType() + " rifiutata (" + User.class.getSimpleName()
					+ " locale null).", clientId);
			OperationResult<Integer> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.SHOP_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getGameState().getUser().getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleShopRequest : " + msg.getType() + " rifiutata (utente {} non autenticato).",
					clientId, nickname);
			OperationResult<Integer> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.SHOP_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof ShopRequest)) {
			logger.warn("Client #{} : handleShopRequest : " + msg.getType() + " rifiutata (payload non di tipo "
					+ ShopRequest.class.getSimpleName() + ").", clientId);
			OperationResult<Integer> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.SHOP_RESPONSE, result));
			return;
		}

		OperationResult<Integer> result = shopRepository.getShopData(nickname);
		OperationStatus status = result.getStatus();

		if (status == OperationStatus.SHOP_OK && result.getData() != null) {
			clientHandler.getGameState().setState(ClientState.IN_SHOP);
			clientHandler.getGameState().getUser().setCoins(result.getData());
		}

		clientHandler.sendMessage(new Message(MessageType.SHOP_RESPONSE, result));
		logger.info("Client #{} : handleShopRequest : Esito " + msg.getType() + " inviato (status {}).", clientId,
				status);

	}

	public void handleBuyRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleBuyRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleBuyRequest: " + msg.getType() + " rifiutata (" + User.class.getSimpleName()
					+ " locale null).", clientId);
			OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BUY_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getGameState().getUser().getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleBuyRequest : " + msg.getType() + " rifiutata (utente {} non autenticato).",
					clientId, nickname);
			OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BUY_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof BuyRequest)) {
			logger.warn("Client #{} : handleBuyRequest : " + msg.getType() + " rifiutata (payload non di tipo "
					+ BuyRequest.class.getSimpleName() + ").", clientId);
			OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BUY_RESPONSE, result));
			return;
		}

		BuyRequest shopRequest = (BuyRequest) msg.getData();
		CardSet set = shopRequest.getSet();
		if (set == null || !set.validSetToBuy()) {
			logger.warn("Client #{} : handleBuyRequest : " + msg.getType() + " rifiutata (set richiesto non valido).",
					clientId);
			OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BUY_RESPONSE, result));
			return;
		}

		ShopCatalog catalog = ShopCatalog.getInstance();
		Pack pack = catalog.getPackBySet(set);
		if (pack == null) {
			logger.warn("Client #{} : handleBuyRequest : " + msg.getType()
					+ " rifiutata (pacchetto non trovato per il set {}).", clientId, set);
			OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BUY_RESPONSE, result));
			return;
		}

		pack.generatePack();

		int cost = pack.getCost();
		List<Card> drawnCards = pack.getCards();
		List<Integer> cardIds = drawnCards.stream().map(Card::getId).toList();

		logger.info("Client #{} : generatePack : generate carte {} del set {}.", clientId, cardIds, set);

		OperationResult<BuyResponse> result = shopRepository.buyPack(nickname, cost, drawnCards);
		OperationStatus status = result.getStatus();

		if (status == OperationStatus.BUY_OK && result.getData() != null) {
			clientHandler.getGameState().getUser().setCoins(result.getData().getCoins());
			clientHandler.getGameState().getUser().setCollection(result.getData().getCollection());
		}

		clientHandler.sendMessage(new Message(MessageType.BUY_RESPONSE, result));
		logger.info("Client #{} : handleBuyRequest : Esito " + msg.getType() + " inviato (status {}).", clientId,
				status);
	}

}
