package thearchis.server.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.request.deckbuilder.BattleDeckRequest;
import thearchis.common.message.request.deckbuilder.DeckBuilderRequest;
import thearchis.common.message.request.deckbuilder.ModifyDeckRequest;
import thearchis.common.message.response.DeckBuilderResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.db.DeckBuilderRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

@ExtendWith(MockitoExtension.class)
class DeckBuilderControllerTest {

	@Mock
	private ClientHandler mockClientHandler;
	@Mock
	private GameState mockGameState;
	@Mock
	private Server mockServer;
	@Mock
	private User mockUser;
	@Mock
	private DeckBuilderRepository mockDeckBuilderRepository;
	@InjectMocks
	private DeckBuilderController deckBuilderController;

	private MockedStatic<Server> mockedServer;

	@BeforeEach
	void initStaticMock() {
		mockedServer = mockStatic(Server.class);
		mockedServer.when(Server::getInstance).thenReturn(mockServer);
		lenient().when(mockClientHandler.getGameState()).thenReturn(mockGameState);
	}

	@AfterEach
	void closeStaticMock() {
		mockedServer.close();
	}

	private void setupAuthenticatedUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("AuthenticatedUser");
		when(mockServer.isUserAuthenticated("AuthenticatedUser")).thenReturn(true);
	}

	private Deck buildValid30CardDeck(HeroName hero, boolean battleDeck) {
		Map<Integer, Integer> cards = new HashMap<>();
		for (int id = 1; id <= 15; id++) {
			cards.put(id, 2);
		}
		Deck deck = new Deck(hero, cards);
		deck.setBattleDeck(battleDeck);
		return deck;
	}

	private void stubMasterSetForBattleDeck(MockedStatic<MasterSet> mockedMasterSet, HeroName hero) {
		MasterSet mockMasterSet = mock(MasterSet.class);
		mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);

		Card mockCard = mock(Card.class);
		when(mockCard.getHero()).thenReturn(hero);
		when(mockCard.getRarity()).thenReturn(CardRarity.COMMON);
		when(mockMasterSet.getCardById(anyInt())).thenReturn(mockCard);
	}

	@Test
	@DisplayName("Rifiuta DECKBUILDER_REQUEST per user null")
	void testHandleDeckBuilderRequestNullUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta DECKBUILDER_REQUEST per utente non autenticato")
	void testHandleDeckBuilderRequestUserNotAuthenticated() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta DECKBUILDER_REQUEST per payload null")
	void testHandleDeckBuilderRequestNullPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, null);

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta DECKBUILDER_REQUEST per payload di tipo errato")
	void testHandleDeckBuilderRequestBadPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new BackNavigationRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB_ERROR")
	void testHandleDeckBuilderRequestDbError() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		verify(mockGameState, never()).setState(ClientState.IN_DECKBUILDER);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BAD_REQUEST")
	void testHandleDeckBuilderRequestBadRequest() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		verify(mockGameState, never()).setState(ClientState.IN_DECKBUILDER);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se DECKBUILDER_OK ha data null")
	void testHandleDeckBuilderRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, null));

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		verify(mockGameState, never()).setState(ClientState.IN_DECKBUILDER);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DECKBUILDER_OK, result.getStatus());
	}

	@Test
	@DisplayName("Accetta DECKBUILDER_REQUEST e aggiorna stato client")
	void testHandleDeckBuilderRequestSuccess() {
		setupAuthenticatedUser();

		Deck mockDeck = mock(Deck.class);
		when(mockDeck.getHero()).thenReturn(HeroName.BRAKKAR);
		List<Deck> fakeDecks = new ArrayList<>();
		fakeDecks.add(mockDeck);
		DeckList fakeDeckList = new DeckList(fakeDecks);
		DeckBuilderResponse fakeResponseData = new DeckBuilderResponse(fakeDeckList);

		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, fakeResponseData));

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		verify(mockUser).setDeckList(fakeDeckList);
		verify(mockGameState).setState(ClientState.IN_DECKBUILDER);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DECKBUILDER_OK, result.getStatus());
		assertSame(fakeResponseData, result.getData());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST per user null")
	void testHandleModifyDeckRequestNullUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(mock(Deck.class)));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST per utente non autenticato")
	void testHandleModifyDeckRequestUserNotAuthenticated() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(mock(Deck.class)));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST per payload null")
	void testHandleModifyDeckRequestNullPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.MODIFYDECK_REQUEST, null);

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST per payload di tipo errato")
	void testHandleModifyDeckRequestBadPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.MODIFYDECK_REQUEST, new BackNavigationRequest());

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se deck è null")
	void testHandleModifyDeckRequestNullDeck() {
		setupAuthenticatedUser();

		ModifyDeckRequest mockRequest = mock(ModifyDeckRequest.class);
		when(mockRequest.getDeck()).thenReturn(null);
		Message message = new Message(MessageType.MODIFYDECK_REQUEST, mockRequest);

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se eroe del mazzo non è giocabile")
	void testHandleModifyDeckRequestUnplayableHero() {
		setupAuthenticatedUser();

		Deck mockDeck = mock(Deck.class);
		when(mockDeck.getHero()).thenReturn(HeroName.NONE);
		Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(mockDeck));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se mappa carte del deck è null")
	void testHandleModifyDeckRequestNullCardsMap() {
		setupAuthenticatedUser();

		Deck mockDeck = mock(Deck.class);
		when(mockDeck.getHero()).thenReturn(HeroName.BRAKKAR);
		when(mockDeck.getCards()).thenReturn(null);
		Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(mockDeck));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se quantità carta non è positiva")
	void testHandleModifyDeckRequestInvalidQuantity() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(10, 0);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se deck supera il limite massimo di 30 carte")
	void testHandleModifyDeckRequestExceedsMaxSize() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(1, 2);
		cards.put(2, 2);
		cards.put(3, 2);
		cards.put(4, 2);
		cards.put(5, 2);
		cards.put(6, 2);
		cards.put(7, 2);
		cards.put(8, 2);
		cards.put(9, 2);
		cards.put(10, 2);
		cards.put(11, 2);
		cards.put(12, 2);
		cards.put(13, 2);
		cards.put(14, 2);
		cards.put(15, 2);
		cards.put(16, 1);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockStandardCard = mock(Card.class);
		when(mockStandardCard.getHero()).thenReturn(HeroName.NONE);
		when(mockStandardCard.getRarity()).thenReturn(CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(anyInt())).thenReturn(mockStandardCard);

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
			verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
		}
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se carta non esiste in MasterSet")
	void testHandleModifyDeckRequestUnknownCard() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(999, 1);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(999)).thenReturn(null);

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
			verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
		}
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se carta non è compatibile con l'eroe del mazzo")
	void testHandleModifyDeckRequestIncompatibleHeroCard() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(10, 1);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockCard = mock(Card.class);
		when(mockCard.getHero()).thenReturn(HeroName.MALAKOR);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(10)).thenReturn(mockCard);

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
			verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
		}
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se si supera il limite di copie per carta leggendaria")
	void testHandleModifyDeckRequestTooManyLegendaryCopies() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(20, 2);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockLegendaryCard = mock(Card.class);
		when(mockLegendaryCard.getHero()).thenReturn(HeroName.BRAKKAR);
		when(mockLegendaryCard.getRarity()).thenReturn(CardRarity.LEGENDARY);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(20)).thenReturn(mockLegendaryCard);

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
			verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
		}
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST se si superano le 2 copie per carta non leggendaria")
	void testHandleModifyDeckRequestTooManyStandardCopies() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(20, 3);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockCommonCard = mock(Card.class);
		when(mockCommonCard.getHero()).thenReturn(HeroName.BRAKKAR);
		when(mockCommonCard.getRarity()).thenReturn(CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(20)).thenReturn(mockCommonCard);

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
			verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
		}
	}

	@Test
	@DisplayName("Non aggiorna mazzi del user se repository restituisce DB_ERROR")
	void testHandleModifyDeckRequestDbError() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(30, 1);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockCard = mock(Card.class);
		when(mockCard.getHero()).thenReturn(HeroName.BRAKKAR);
		when(mockCard.getRarity()).thenReturn(CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(30)).thenReturn(mockCard);

			when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", deck))
					.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			verify(mockUser, never()).setDeckList(any(DeckList.class));

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		}
	}

	@Test
	@DisplayName("Non aggiorna mazzi del user se repository restituisce BAD_REQUEST")
	void testHandleModifyDeckRequestBadRequest() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(30, 1);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockCard = mock(Card.class);
		when(mockCard.getHero()).thenReturn(HeroName.BRAKKAR);
		when(mockCard.getRarity()).thenReturn(CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(30)).thenReturn(mockCard);

			when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", deck))
					.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			verify(mockUser, never()).setDeckList(any(DeckList.class));

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		}
	}

	@Test
	@DisplayName("Non aggiorna stato client se MODIFYDECK_OK ha data null")
	void testHandleModifyDeckRequestOkNullData() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(40, 1);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockCard = mock(Card.class);
		when(mockCard.getHero()).thenReturn(HeroName.BRAKKAR);
		when(mockCard.getRarity()).thenReturn(CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(40)).thenReturn(mockCard);

			when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", deck))
					.thenReturn(new OperationResult<>(OperationStatus.MODIFYDECK_OK, null));

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			verify(mockUser, never()).setDeckList(any(DeckList.class));

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.MODIFYDECK_OK, result.getStatus());
		}
	}

	@Test
	@DisplayName("Restituisce vecchia DeckList come fallback se deck non valido in isDeckValid")
	void testHandleModifyDeckRequestInvalidDeckReturnsFallbackDeckList() {
		setupAuthenticatedUser();

		Deck currentDeckList = new Deck(HeroName.BRAKKAR, Map.of(1, 2));
		DeckList previousDeckList = new DeckList(List.of(currentDeckList));
		when(mockUser.getDeckList()).thenReturn(previousDeckList);

		Deck invalidDeck = new Deck(HeroName.BRAKKAR, Map.of(10, 0));
		Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(invalidDeck));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
		verify(mockUser, never()).setDeckList(any(DeckList.class));

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
		DeckBuilderResponse responseData = (DeckBuilderResponse) result.getData();
		assertSame(previousDeckList, responseData.getDeckList());
	}

	@Test
	@DisplayName("Restituisce vecchia DeckList come fallback se repository restituisce DECK_NOT_VALID")
	void testHandleModifyDeckRequestRepositoryDeckNotValidReturnsFallback() {
		setupAuthenticatedUser();

		DeckList previousDeckList = new DeckList(List.of(new Deck(HeroName.BRAKKAR, Map.of(30, 1))));
		when(mockUser.getDeckList()).thenReturn(previousDeckList);

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(30, 1);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockCard = mock(Card.class);
		when(mockCard.getHero()).thenReturn(HeroName.BRAKKAR);
		when(mockCard.getRarity()).thenReturn(CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(30)).thenReturn(mockCard);

			when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", deck))
					.thenReturn(new OperationResult<>(OperationStatus.DECK_NOT_VALID, null));

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));
			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			verify(mockUser, never()).setDeckList(any(DeckList.class));

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
			assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
			DeckBuilderResponse responseData = (DeckBuilderResponse) result.getData();
			assertSame(previousDeckList, responseData.getDeckList());
		}
	}

	@Test
	@DisplayName("Accetta MODIFYDECK_REQUEST valido e aggiorna mazzi del user")
	void testHandleModifyDeckRequestSuccess() {
		setupAuthenticatedUser();

		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(40, 2);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Card mockCard = mock(Card.class);
		when(mockCard.getHero()).thenReturn(HeroName.BRAKKAR);
		when(mockCard.getRarity()).thenReturn(CardRarity.COMMON);

		List<Deck> updatedDecks = new ArrayList<>();
		updatedDecks.add(deck);
		DeckList updatedDeckList = new DeckList(updatedDecks);
		DeckBuilderResponse fakeResponseData = new DeckBuilderResponse(updatedDeckList);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(40)).thenReturn(mockCard);

			when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", deck))
					.thenReturn(new OperationResult<>(OperationStatus.MODIFYDECK_OK, fakeResponseData));

			Message message = new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(deck));

			deckBuilderController.handleModifyDeckRequest(mockClientHandler, message);

			verify(mockUser).setDeckList(updatedDeckList);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(mockClientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.MODIFYDECK_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.MODIFYDECK_OK, result.getStatus());
			assertSame(fakeResponseData, result.getData());
		}
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST per user null")
	void testHandleBattleDeckRequestNullUser() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));

		deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		assertEquals(MessageType.BATTLEDECK_RESPONSE, captor.getValue().getType());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST per utente non autenticato")
	void testHandleBattleDeckRequestUserNotAuthenticated() {
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));

		deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST per payload null o di tipo errato")
	void testHandleBattleDeckRequestBadPayload() {
		setupAuthenticatedUser();

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, null));
		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BackNavigationRequest()));

		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST con eroe non giocabile")
	void testHandleBattleDeckRequestUnplayableHero() {
		setupAuthenticatedUser();
		BattleDeckRequest mockRequest = mock(BattleDeckRequest.class);
		when(mockRequest.getHero()).thenReturn(HeroName.NONE);

		Message message = new Message(MessageType.BATTLEDECK_REQUEST, mockRequest);
		deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);

		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Propaga DB_ERROR se getDeckBuilderData fallisce senza chiamare setBattleDeck")
	void testHandleBattleDeckRequestDbErrorOnLoad() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));

		deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
	}

	@Test
	@DisplayName("Restituisce BAD_REQUEST se getDeckBuilderData restituisce DECKBUILDER_OK con DeckList null")
	void testHandleBattleDeckRequestNullDeckListOnLoad() {
		setupAuthenticatedUser();

		@SuppressWarnings("unchecked")
		OperationResult<DeckBuilderResponse> mockLoadResult = mock(OperationResult.class);
		when(mockLoadResult.getStatus()).thenReturn(OperationStatus.DECKBUILDER_OK);
		when(mockLoadResult.getData()).thenReturn(null);
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser")).thenReturn(mockLoadResult);

		Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));
		deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST se il mazzo dell'eroe non è presente in dbDeckList")
	void testHandleBattleDeckRequestMissingHeroDeck() {
		setupAuthenticatedUser();
		Deck malakorDeck = buildValid30CardDeck(HeroName.MALAKOR, false);
		DeckList dbDeckList = new DeckList(List.of(malakorDeck));
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, new DeckBuilderResponse(dbDeckList)));

		Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));
		deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		verify(mockUser).setDeckList(dbDeckList);
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BATTLEDECK_NOT_VALID, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST se mazzo su DB non supera isDeckValid")
	void testHandleBattleDeckRequestInvalidDeckInDb() {
		setupAuthenticatedUser();
		Deck invalidDeck = buildValid30CardDeck(HeroName.BRAKKAR, false);
		invalidDeck.getCards().put(1, 3);
		DeckList dbDeckList = new DeckList(List.of(invalidDeck));
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, new DeckBuilderResponse(dbDeckList)));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			stubMasterSetForBattleDeck(mockedMasterSet, HeroName.BRAKKAR);

			Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));
			deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);
		}

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		verify(mockUser).setDeckList(dbDeckList);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BATTLEDECK_NOT_VALID, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST se mazzo su DB non ha 30 carte e restituisce fallback")
	void testHandleBattleDeckRequestNotReadyDeck() {
		setupAuthenticatedUser();
		Deck incompleteDeck = new Deck(HeroName.BRAKKAR, Map.of(1, 2));
		DeckList dbDeckList = new DeckList(List.of(incompleteDeck));
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, new DeckBuilderResponse(dbDeckList)));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			stubMasterSetForBattleDeck(mockedMasterSet, HeroName.BRAKKAR);

			Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));
			deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);
		}

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		verify(mockUser).setDeckList(dbDeckList);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BATTLEDECK_NOT_VALID, result.getStatus());
		assertSame(dbDeckList, ((DeckBuilderResponse) result.getData()).getDeckList());
	}

	@Test
	@DisplayName("Non sovrascrive user.deckList se setBattleDeck restituisce DB_ERROR")
	void testHandleBattleDeckRequestDbErrorOnSave() {
		setupAuthenticatedUser();
		Deck brakkarDeck = buildValid30CardDeck(HeroName.BRAKKAR, false);
		DeckList dbDeckList = new DeckList(new ArrayList<>(List.of(brakkarDeck)));

		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, new DeckBuilderResponse(dbDeckList)));
		when(mockDeckBuilderRepository.setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR, dbDeckList))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			stubMasterSetForBattleDeck(mockedMasterSet, HeroName.BRAKKAR);

			Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));
			deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);
		}

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BATTLEDECK_OK ha data null")
	void testHandleBattleDeckRequestOkNullData() {
		setupAuthenticatedUser();
		Deck brakkarDeck = buildValid30CardDeck(HeroName.BRAKKAR, false);
		DeckList dbDeckList = new DeckList(new ArrayList<>(List.of(brakkarDeck)));

		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, new DeckBuilderResponse(dbDeckList)));
		when(mockDeckBuilderRepository.setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR, dbDeckList))
				.thenReturn(new OperationResult<>(OperationStatus.BATTLEDECK_OK, null));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			stubMasterSetForBattleDeck(mockedMasterSet, HeroName.BRAKKAR);

			Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));
			deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);
		}

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BATTLEDECK_OK, result.getStatus());
	}

	@Test
	@DisplayName("Accetta BATTLEDECK_REQUEST, aggiorna flag battleDeck, salva e sincronizza user")
	void testHandleBattleDeckRequestSuccess() {
		setupAuthenticatedUser();
		Deck brakkarDeck = buildValid30CardDeck(HeroName.BRAKKAR, false);
		Deck malakorDeck = buildValid30CardDeck(HeroName.MALAKOR, true);
		List<Deck> decks = new ArrayList<>(List.of(brakkarDeck, malakorDeck));
		DeckList dbDeckList = new DeckList(decks);
		DeckBuilderResponse savedResponse = new DeckBuilderResponse(dbDeckList);

		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, new DeckBuilderResponse(dbDeckList)));
		when(mockDeckBuilderRepository.setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR, dbDeckList))
				.thenReturn(new OperationResult<>(OperationStatus.BATTLEDECK_OK, savedResponse));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			stubMasterSetForBattleDeck(mockedMasterSet, HeroName.BRAKKAR);

			Message message = new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR));
			deckBuilderController.handleBattleDeckRequest(mockClientHandler, message);
		}

		assertEquals(true, brakkarDeck.isBattleDeck());
		assertEquals(false, malakorDeck.isBattleDeck());
		verify(mockDeckBuilderRepository).setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR, dbDeckList);
		verify(mockUser).setDeckList(dbDeckList);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		OperationResult<?> result = (OperationResult<?>) captor.getValue().getData();
		assertEquals(OperationStatus.BATTLEDECK_OK, result.getStatus());
		assertSame(savedResponse, result.getData());
	}

}