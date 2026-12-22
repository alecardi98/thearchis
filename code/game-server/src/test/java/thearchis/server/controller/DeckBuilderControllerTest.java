package thearchis.server.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

	private OperationResult<?> captureResponse() {
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		return (OperationResult<?>) captor.getValue().getData();
	}

	private Message captureMessage() {
		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());
		return captor.getValue();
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

		DeckList fakeDeckList = new DeckList();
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
	@DisplayName("Inoltra DECK_NOT_VALID dal repository senza sovrascrivere user.deckList")
	void testHandleModifyDeckRequestRepositoryDeckNotValid() {
		setupAuthenticatedUser();

		Deck validDeck = mock(Deck.class);
		when(validDeck.isValid()).thenReturn(true);
		OperationResult<DeckBuilderResponse> repoResult = new OperationResult<>(OperationStatus.DECK_NOT_VALID, null);
		when(mockDeckBuilderRepository.modifyDeck("AuthenticatedUser", validDeck)).thenReturn(repoResult);

		deckBuilderController.handleModifyDeckRequest(mockClientHandler,
				new Message(MessageType.MODIFYDECK_REQUEST, new ModifyDeckRequest(validDeck)));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		Message sent = captureMessage();
		assertEquals(MessageType.MODIFYDECK_RESPONSE, sent.getType());
		OperationResult<?> result = (OperationResult<?>) sent.getData();
		assertSame(repoResult, result);
		assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("Non aggiorna mazzi del user se repository restituisce DB_ERROR")
	void testHandleModifyDeckRequestDbError() {
		setupAuthenticatedUser();

		Deck validDeck = mock(Deck.class);
		when(validDeck.isValid()).thenReturn(true);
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
		when(validDeck.isValid()).thenReturn(true);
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
		when(validDeck.isValid()).thenReturn(true);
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
		when(validDeck.isValid()).thenReturn(true);

		DeckList updatedDeckList = new DeckList();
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
		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any());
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
		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST per payload null o di tipo errato")
	void testHandleBattleDeckRequestBadPayload() {
		setupAuthenticatedUser();

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, null));
		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BackNavigationRequest()));

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST con eroe non giocabile")
	void testHandleBattleDeckRequestUnplayableHero() {
		setupAuthenticatedUser();
		BattleDeckRequest mockRequest = mock(BattleDeckRequest.class);
		when(mockRequest.getHero()).thenReturn(HeroName.NONE);

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, mockRequest));

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any());
		assertEquals(OperationStatus.BAD_REQUEST, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Non sovrascrive user.deckList se setBattleDeck restituisce BATTLEDECK_NOT_VALID")
	void testHandleBattleDeckRequestNotValid() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR))
				.thenReturn(new OperationResult<>(OperationStatus.BATTLEDECK_NOT_VALID, null));

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.BATTLEDECK_NOT_VALID, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("Non sovrascrive user.deckList se setBattleDeck restituisce DB_ERROR")
	void testHandleBattleDeckRequestDbError() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		assertEquals(OperationStatus.DB_ERROR, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Rifiuta BATTLEDECK_REQUEST con eroe null")
	void testHandleBattleDeckRequestNullHero() {
		setupAuthenticatedUser();
		BattleDeckRequest nullHeroRequest = mock(BattleDeckRequest.class);
		when(nullHeroRequest.getHero()).thenReturn(null);

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, nullHeroRequest));

		verify(mockDeckBuilderRepository, never()).setBattleDeck(any(), any());
		Message sent = captureMessage();
		assertEquals(MessageType.BATTLEDECK_RESPONSE, sent.getType());
		OperationResult<?> result = (OperationResult<?>) sent.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("Non aggiorna stato client se BATTLEDECK_OK ha data null")
	void testHandleBattleDeckRequestOkNullData() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR))
				.thenReturn(new OperationResult<>(OperationStatus.BATTLEDECK_OK, null));

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));

		verify(mockUser, never()).setDeckList(any(DeckList.class));
		assertEquals(OperationStatus.BATTLEDECK_OK, captureResponse().getStatus());
	}

	@Test
	@DisplayName("Accetta BATTLEDECK_REQUEST e sincronizza user.deckList")
	void testHandleBattleDeckRequestSuccess() {
		setupAuthenticatedUser();
		DeckList updatedDeckList = new DeckList();
		DeckBuilderResponse savedResponse = new DeckBuilderResponse(updatedDeckList);

		when(mockDeckBuilderRepository.setBattleDeck("AuthenticatedUser", HeroName.BRAKKAR))
				.thenReturn(new OperationResult<>(OperationStatus.BATTLEDECK_OK, savedResponse));

		deckBuilderController.handleBattleDeckRequest(mockClientHandler,
				new Message(MessageType.BATTLEDECK_REQUEST, new BattleDeckRequest(HeroName.BRAKKAR)));

		verify(mockUser).setDeckList(updatedDeckList);

		OperationResult<?> result = captureResponse();
		assertEquals(OperationStatus.BATTLEDECK_OK, result.getStatus());
		assertSame(savedResponse, result.getData());
	}
}