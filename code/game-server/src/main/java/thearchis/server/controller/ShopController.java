package thearchis.server.controller;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.state.ClientState;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.OperationResult;
import thearchis.common.message.OperationStatus;
import thearchis.common.message.ShopRequest;
import thearchis.server.db.ShopRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

public class ShopController {

	private static final Logger logger = LogManager.getLogger("[ShopController]");

	private final ShopRepository shopRepository;

	public ShopController(ShopRepository shopRepository) {
		this.shopRepository = shopRepository;
	}

	public void handleShopRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleShopRequest : Ricevuta richiesta di shop.", clientId);

		if (clientHandler.getPlayer() == null) {
			logger.warn("Client #{} : handleShopRequest: Richiesta shop rifiutata (player null).", clientId);
			OperationResult<Integer> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.SHOP_RESPONSE, result));
			return;
		}

		String nickname = clientHandler.getPlayer().getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleShopRequest : Richiesta shop rifiutata (utente {} non autenticato).",
					clientId, nickname);
			OperationResult<Integer> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.SHOP_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof ShopRequest)) {
			logger.warn("Client #{} : handleShopRequest : Richiesta shop rifiutata (payload non di tipo ShopRequest).",
					clientId);
			OperationResult<Integer> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.SHOP_RESPONSE, result));
			return;
		}

		OperationResult<Integer> result = shopRepository.getShopData(nickname);
		OperationStatus status = result.getStatus();

		if (status == OperationStatus.SHOP_OK && result.getData() != null) {
			clientHandler.setClientState(ClientState.IN_SHOP);
			clientHandler.getPlayer().setCoins(result.getData());
		}

		clientHandler.sendMessage(new Message(MessageType.SHOP_RESPONSE, result));
		logger.info("Client #{} : handleShopRequest : Esito shop inviato (status {}).", clientId, status);

	}

	public void handleBuyRequest(ClientHandler clientHandler, Message msg) {
		// TODO
	}

}
