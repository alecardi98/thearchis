package thearchis.server.controller;

import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.deckbuilder.BattleDeckRequest;
import thearchis.common.message.request.deckbuilder.DeckBuilderRequest;
import thearchis.common.message.request.deckbuilder.ModifyDeckRequest;
import thearchis.common.message.response.DeckBuilderResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.db.DeckBuilderRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

public class DeckBuilderController {

	private static final Logger logger = LogManager.getLogger("[" + DeckBuilderController.class.getSimpleName() + "]");

	private static final int MAX_DECK_SIZE = 30;
	private static final int MAX_COPIES_STANDARD = 2;
	private static final int MAX_COPIES_LEGENDARY = 1;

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
			DeckList deckList = result.getData().getDeckList();
			clientHandler.getGameState().getUser().setDeckList(deckList);
			clientHandler.getGameState().setState(ClientState.IN_DECKBUILDER);
		}

		clientHandler.sendMessage(new Message(MessageType.DECKBUILDER_RESPONSE, result));
		logger.info("Client #{} : handleDeckBuilderRequest : Esito " + msg.getType() + " inviato (status {}).",
				clientId, status);
	}

	public void handleModifyDeckRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleModifyDeckRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleModifyDeckRequest : " + msg.getType() + " rifiutata ("
					+ User.class.getSimpleName() + " locale null).", clientId);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.MODIFYDECK_RESPONSE, result));
			return;
		}

		User user = clientHandler.getGameState().getUser();
		String nickname = user.getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleModifyDeckRequest : " + msg.getType()
					+ " rifiutata (utente {} non autenticato).", clientId, nickname);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.MODIFYDECK_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof ModifyDeckRequest req) || req.getDeck() == null) {
			logger.warn("Client #{} : handleModifyDeckRequest : " + msg.getType()
					+ " rifiutata (payload o deck non valido).", clientId);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.MODIFYDECK_RESPONSE, result));
			return;
		}

		Deck deck = req.getDeck();
		if (!isDeckValid(deck)) {
			logger.warn("Client #{} : handleModifyDeckRequest : Mazzo {} non valido.", clientId, deck.getHero());
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DECK_NOT_VALID,
					buildFallbackResponse(user));
			clientHandler.sendMessage(new Message(MessageType.MODIFYDECK_RESPONSE, result));
			return;
		}

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck(nickname, deck);
		OperationStatus status = result.getStatus();

		if (status == OperationStatus.MODIFYDECK_OK && result.getData() != null) {
			DeckList deckList = result.getData().getDeckList();
			user.setDeckList(deckList);
		} else if (status == OperationStatus.DECK_NOT_VALID && result.getData() == null) {
			result = new OperationResult<>(status, buildFallbackResponse(user));
		}

		clientHandler.sendMessage(new Message(MessageType.MODIFYDECK_RESPONSE, result));
		logger.info("Client #{} : handleModifyDeckRequest : Esito " + msg.getType() + " inviato (status {}).", clientId,
				status);
	}

	private DeckBuilderResponse buildFallbackResponse(User user) {
		DeckList currentDeckList = user.getDeckList();
		return currentDeckList != null ? new DeckBuilderResponse(currentDeckList) : null;
	}

	private boolean isDeckValid(Deck deck) {
		if (deck == null || deck.getHero() == null || !deck.getHero().isPlayable() || deck.getCards() == null) {
			logger.warn("isDeckValid : Deck non valido.");
			return false;
		}

		HeroName deckHero = deck.getHero();
		int totalCards = 0;

		for (Map.Entry<Integer, Integer> entry : deck.getCards().entrySet()) {
			Integer cardIdObj = entry.getKey();
			Integer quantityObj = entry.getValue();

			if (cardIdObj == null || quantityObj == null || quantityObj <= 0) {
				logger.warn("isDeckValid : Quantità {} o cardId #{} non valido.", quantityObj, cardIdObj);
				return false;
			}

			totalCards += quantityObj;
			if (totalCards > MAX_DECK_SIZE) {
				logger.warn("isDeckValid : Superato limite massimo di {} carte.", MAX_DECK_SIZE);
				return false;
			}

			Card card = MasterSet.getInstance().getCardById(cardIdObj);
			if (card == null) {
				logger.warn("isDeckValid : Carta #{} inesistente in MasterSet.", cardIdObj);
				return false;
			}

			HeroName cardHero = card.getHero();
			if (cardHero != HeroName.NONE && cardHero != deckHero) {
				logger.warn("isDeckValid : Carta #{} (eroe {}) non compatibile con mazzo {}.", cardIdObj, cardHero,
						deckHero);
				return false;
			}

			int maxCopies = (card.getRarity() == CardRarity.LEGENDARY) ? MAX_COPIES_LEGENDARY : MAX_COPIES_STANDARD;
			if (quantityObj > maxCopies) {
				logger.warn("isDeckValid : Troppi esemplari ({} > {}) per carta #{}.", quantityObj, maxCopies,
						cardIdObj);
				return false;
			}
		}

		return true;
	}

	public void handleBattleDeckRequest(ClientHandler clientHandler, Message msg) {
		int clientId = clientHandler.getClientId();
		logger.info("Client #{} : handleBattleDeckRequest : Ricevuta " + msg.getType() + ".", clientId);

		if (clientHandler.getGameState().getUser() == null) {
			logger.warn("Client #{} : handleBattleDeckRequest : " + msg.getType() + " rifiutata ("
					+ User.class.getSimpleName() + " locale null).", clientId);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BATTLEDECK_RESPONSE, result));
			return;
		}

		User user = clientHandler.getGameState().getUser();
		String nickname = user.getNickname();
		Server server = Server.getInstance();
		if (!server.isUserAuthenticated(nickname)) {
			logger.warn("Client #{} : handleBattleDeckRequest : " + msg.getType()
					+ " rifiutata (utente {} non autenticato).", clientId, nickname);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BATTLEDECK_RESPONSE, result));
			return;
		}

		if (!(msg.getData() instanceof BattleDeckRequest req)) {
			logger.warn("Client #{} : handleBattleDeckRequest : " + msg.getType() + " rifiutata (payload non di tipo "
					+ BattleDeckRequest.class.getSimpleName() + ").", clientId);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BATTLEDECK_RESPONSE, result));
			return;
		}

		HeroName hero = req.getHero();
		if (hero == null || !hero.isPlayable()) {
			logger.warn("Client #{} : handleBattleDeckRequest : eroe {} non valido.", clientId, hero);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			clientHandler.sendMessage(new Message(MessageType.BATTLEDECK_RESPONSE, result));
			return;
		}

		OperationResult<DeckBuilderResponse> loadResult = deckBuilderRepository.getDeckBuilderData(nickname);
		OperationStatus loadStatus = loadResult.getStatus();

		if (loadStatus != OperationStatus.DECKBUILDER_OK || loadResult.getData() == null
				|| loadResult.getData().getDeckList() == null) {
			OperationStatus errorStatus = (loadStatus == OperationStatus.DB_ERROR) ? OperationStatus.DB_ERROR
					: OperationStatus.BAD_REQUEST;
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(errorStatus, null);
			clientHandler.sendMessage(new Message(MessageType.BATTLEDECK_RESPONSE, result));
			logger.warn("Client #{} : handleBattleDeckRequest : Impossibile leggere i mazzi dal DB (status {}).",
					clientId, errorStatus);
			return;
		}

		DeckList dbDeckList = loadResult.getData().getDeckList();
		Deck targetDeck = null;
		if (dbDeckList.getDecks() != null) {
			for (Deck deck : dbDeckList.getDecks()) {
				if (deck != null && deck.getHero() == hero) {
					targetDeck = deck;
					break;
				}
			}
		}

		if (!isDeckValid(targetDeck) || !isBattleDeckReady(targetDeck)) {
			logger.warn(
					"Client #{} : handleBattleDeckRequest : Mazzo {} non valido o non pronto per la battaglia (DB).",
					clientId, hero);
			user.setDeckList(dbDeckList);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BATTLEDECK_NOT_VALID,
					new DeckBuilderResponse(dbDeckList));
			clientHandler.sendMessage(new Message(MessageType.BATTLEDECK_RESPONSE, result));
			return;
		}

		for (Deck deck : dbDeckList.getDecks()) {
			if (deck != null) {
				deck.setBattleDeck(deck.getHero() == hero);
			}
		}

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.setBattleDeck(nickname, hero, dbDeckList);
		OperationStatus status = result.getStatus();

		if (status == OperationStatus.BATTLEDECK_OK && result.getData() != null) {
			DeckList deckList = result.getData().getDeckList();
			user.setDeckList(deckList);
		}

		clientHandler.sendMessage(new Message(MessageType.BATTLEDECK_RESPONSE, result));
		logger.info("Client #{} : handleBattleDeckRequest : Esito " + msg.getType() + " inviato (status {}).", clientId,
				status);
	}

	private boolean isBattleDeckReady(Deck deck) {
		if (deck == null || deck.getCards() == null) {
			return false;
		}

		int totalCards = 0;
		for (Integer quantity : deck.getCards().values()) {
			if (quantity == null || quantity <= 0) {
				return false;
			}
			totalCards += quantity;
		}

		if (totalCards != MAX_DECK_SIZE) {
			logger.warn("isBattleDeckReady : Mazzo {} ha {} carte (richieste {}).", deck.getHero(), totalCards,
					MAX_DECK_SIZE);
			return false;
		}

		return true;
	}

}