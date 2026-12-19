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
		lenient().when(mockClientHandler.getClientId()).thenReturn(1);
	}

	@AfterEach
	void closeStaticMock() {
		mockedServer.close();
	}

	private void setupAuthenticatedUser() {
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

	private OperationResult<?> captureResponse() {
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		return (OperationResult<?>) captor.getValue().getData();
	}

	@Test
	@DisplayName("Rifiuta DECKBUILDER_REQUEST per user null")
	void testHandleDeckBuilderRequestNullUser() {
		when(mockGameState.getUser()).thenReturn(null);

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler,
				new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest()));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta DECKBUILDER_REQUEST per utente non autenticato")
	void testHandleDeckBuilderRequestUserNotAuthenticated() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler,
				new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest()));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta DECKBUILDER_REQUEST per payload null o di tipo errato")
	void testHandleDeckBuilderRequestBadPayload() {
		setupAuthenticatedUser();

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler,
				new Message(MessageType.DECKBUILDER_REQUEST, null));
		deckBuilderController.handleDeckBuilderRequest(mockClientHandler,
				new Message(MessageType.DECKBUILDER_REQUEST, new BackNavigationRequest()));

		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Non aggiorna stato client se DB_ERROR")
	void testHandleDeckBuilderRequestDbError() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler,
				new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest()));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		verify(mockGameState, never()).setState(ClientState.IN_DECKBUILDER);
		assertEquals(OperationStatus.DB_ERROR, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BAD_REQUEST")
	void testHandleDeckBuilderRequestBadRequest() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler,
				new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest()));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		verify(mockGameState, never()).setState(ClientState.IN_DECKBUILDER);
		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se DECKBUILDER_OK ha data null")
	void testHandleDeckBuilderRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, null));

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler,
				new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest()));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		verify(mockGameState, never()).setState(ClientState.IN_DECKBUILDER);
		assertEquals(OperationStatus.DECKBUILDER_OK, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Accetta DECKBUILDER_REQUEST e aggiorna stato client")
	void testHandleDeckBuilderRequestSuccess() {
		setupAuthenticatedUser();

		Deck mockDeck = mock(Deck.class);
		when(mockDeck.getHero()).thenReturn(HeroName.BRAKKAR);
		DeckList fakeDeckList = new DeckList(List.of(mockDeck));
		DeckBuilderResponse fakeResponseData = new DeckBuilderResponse(fakeDeckList);

		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, fakeResponseData));

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler,
				new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest()));

		verify(mockUser).setDeckList(fakeDeckList);
		verify(mockGameState).setState(ClientState.IN_DECKBUILDER);
		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.DECKBUILDER_OK, result.getStatus());
		assertSame(fakeResponseData, result.getData());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST per user null")
	void testHandleModifyDeckRequestNullUser() {
		when(mockGameState.getUser()).thenReturn(null);

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(mock(Deck.class))));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST per utente non autenticato")
	void testHandleModifyDeckRequestUserNotAuthenticated() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(mock(Deck.class))));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta MODIFYDECK_REQUEST per payload null, tipo errato o deck null")
	void testHandleModifyDeckRequestInvalidPayloadOrDeck() {
		setupAuthenticatedUser();

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, null));
		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new BackNavigationRequest()));

		ModifyDeckRequest nullDeckReq = mock(ModifyDeckRequest.class);
		when(nullDeckReq.getDeck()).thenReturn(null);
		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, nullDeckReq));

		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
	}

	@Test
	@DisplayName("Restituisce vecchia DeckList come fallback se deck non valido in isDeckValid")
	void testHandleModifyDeckRequestInvalidDeckReturnsFallbackDeckList() {
		setupAuthenticatedUser();

		DeckList previousDeckList = new DeckList(List.of(new Deck(HeroName.BRAKKAR, Map.of(1, 2))));
		when(mockUser.getDeckList()).thenReturn(previousDeckList);

		Deck invalidDeck = mock(Deck.class);
		when(invalidDeck.getHero()).thenReturn(HeroName.BRAKKAR);
		when(invalidDeck.isDeckValid()).thenReturn(false);

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(invalidDeck)));

		verify(mockDeckBuilderRepository, never()).modifyDeck(any(), any());
		verify(mockUser, never()).setDeckList(any(DeckList.class));

		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
		assertSame(previousDeckList, ((DeckBuilderResponse) result.getData()).getDeckList());
	}

	@Test
	@DisplayName("Restituisce vecchia DeckList come fallback se repository restituisce DECK_NOT_VALID")
	void testHandleModifyDeckRequestRepositoryDeckNotValidReturnsFallback() {
		setupAuthenticatedUser();

		DeckList previousDeckList = new DeckList(List.of(new Deck(HeroName.BRAKKAR, Map.of(30, 1))));
		when(mockUser.getDeckList()).thenReturn(previousDeckList);

		Deck validDeck = mock(Deck.class);
		when(validDeck.isDeckValid()).thenReturn(true);
		when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", validDeck))
				.thenReturn(new OperationResult<>(OperationStatus.DECK_NOT_VALID, null));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(validDeck)));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
		assertSame(previousDeckList, ((DeckBuilderResponse) result.getData()).getDeckList());
	}

	@Test
	@DisplayName("Non aggiorna mazzi del user se repository restituisce DB_ERROR")
	void testHandleModifyDeckRequestDbError() {
		setupAuthenticatedUser();

		Deck validDeck = mock(Deck.class);
		when(validDeck.isDeckValid()).thenReturn(true);
		when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", validDeck))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(validDeck)));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		assertEquals(OperationStatus.DB_ERROR, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna mazzi del user se repository restituisce BAD_REQUEST")
	void testHandleModifyDeckRequestBadRequest() {
		setupAuthenticatedUser();

		Deck validDeck = mock(Deck.class);
		when(validDeck.isDeckValid()).thenReturn(true);
		when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", validDeck))
				.thenReturn(new OperationResult<>(OperationStatus.BAD_REQUEST, null));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(validDeck)));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non aggiorna stato client se MODIFYDECK_OK ha data null")
	void testHandleModifyDeckRequestOkNullData() {
		setupAuthenticatedUser();

		Deck validDeck = mock(Deck.class);
		when(validDeck.isDeckValid()).thenReturn(true);
		when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", validDeck))
				.thenReturn(new OperationResult<>(OperationStatus.MODIFYDECK_OK, null));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(validDeck)));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		assertEquals(OperationStatus.MODIFYDECK_OK, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Accetta MODIFYDECK_REQUEST valido e aggiorna mazzi del user")
	void testHandleModifyDeckRequestSuccess() {
		setupAuthenticatedUser();

		Deck validDeck = mock(Deck.class);
		when(validDeck.getHero()).thenReturn(HeroName.BRAKKAR);
		when(validDeck.isDeckValid()).thenReturn(true);

		DeckList updatedDeckList = new DeckList(List.of(validDeck));
		DeckBuilderResponse fakeResponseData = new DeckBuilderResponse(updatedDeckList);
		when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", validDeck))
				.thenReturn(new OperationResult<>(OperationStatus.MODIFYDECK_OK, fakeResponseData));

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(validDeck)));

		verify(mockUser).setDeckList(updatedDeckList);
		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.MODIFYDECK_OK, result.getStatus());
		assertSame(fakeResponseData, result.getData());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST per user null")
	void testHandleBattleDeckRequestNullUser() {
		when(mockGameState.getUser()).thenReturn(null);

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST per utente non autenticato")
	void testHandleBattleDeckRequestUserNotAuthenticated() {
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));

		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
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

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, mockRequest));

		verify(mockDeckBuilderRepository, never()).getDeckBuilderData(any());
		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Propaga DB_ERROR se getDeckBuilderData fallisce senza chiamare setBattleDeck")
	void testHandleBattleDeckRequestDbErrorOnLoad() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		assertEquals(OperationStatus.DB_ERROR, captureResponse().getStatus());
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

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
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

			deckBuilderController.handleBattleDeckRequest(mockClientHandler,
					new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));
		}

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		verify(mockUser).setDeckList(dbDeckList);
		assertEquals(OperationStatus.BATTLEDECK_NOT_VALID, captureResponse().getStatus());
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

			deckBuilderController.handleBattleDeckRequest(mockClientHandler,
					new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));
		}

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any(), any());
		verify(mockUser).setDeckList(dbDeckList);

		OperationResult<?> result = captureResponse();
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

			deckBuilderController.handleBattleDeckRequest(mockClientHandler,
					new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));
		}

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		assertEquals(OperationStatus.DB_ERROR, captureResponse().getStatus());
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

			deckBuilderController.handleBattleDeckRequest(mockClientHandler,
					new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));
		}

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		assertEquals(OperationStatus.BATTLEDECK_OK, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Accetta BATTLEDECK_REQUEST, aggiorna flag battleDeck, salva e sincronizza user")
	void testHandleBattleDeckRequestSuccess() {
		setupAuthenticatedUser();
		Deck brakkarDeck = buildValid30CardDeck(HeroName.BRAKKAR, false);
		Deck malakorDeck = buildValid30CardDeck(HeroName.MALAKOR, true);
		DeckList dbDeckList = new DeckList(new ArrayList<>(List.of(brakkarDeck, malakorDeck)));
		DeckBuilderResponse savedResponse = new DeckBuilderResponse(dbDeckList);

		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, new DeckBuilderResponse(dbDeckList)));
		when(mockDeckBuilderRepository.setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR, dbDeckList))
				.thenReturn(new OperationResult<>(OperationStatus.BATTLEDECK_OK, savedResponse));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			stubMasterSetForBattleDeck(mockedMasterSet, HeroName.BRAKKAR);

			deckBuilderController.handleBattleDeckRequest(mockClientHandler,
					new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));
		}

		assertEquals(true, brakkarDeck.isBattleDeck());
		assertEquals(false, malakorDeck.isBattleDeck());
		verify(mockDeckBuilderRepository).setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR, dbDeckList);
		verify(mockUser).setDeckList(dbDeckList);

		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.BATTLEDECK_OK, result.getStatus());
		assertSame(savedResponse, result.getData());
	}
}