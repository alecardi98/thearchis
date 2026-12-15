package thearchis.server.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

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

import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.Deck;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.request.DeckBuilderRequest;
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
	@DisplayName("Non aggiorna stato client a IN_DECKBUILDER ne mazzi se DB restituisce DB_ERROR")
	void testHandleDeckBuilderRequestDbError() {
		setupAuthenticatedUser();
		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DB_ERROR, null));

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		verify(mockUser, never()).setDecks(anyList());
		verify(mockGameState, never()).setState(ClientState.IN_DECKBUILDER);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
	}

	@Test
	@DisplayName("Accetta DECKBUILDER_REQUEST, aggiorna mazzi del user e imposta stato IN_DECKBUILDER")
	void testHandleDeckBuilderRequestSuccess() {
		setupAuthenticatedUser();

		List<Deck> fakeDecks = new ArrayList<>();
		fakeDecks.add(mock(Deck.class));
		DeckBuilderResponse fakeResponseData = new DeckBuilderResponse(fakeDecks);

		when(mockDeckBuilderRepository.getDeckBuilderData("AuthenticatedUser"))
				.thenReturn(new OperationResult<>(OperationStatus.DECKBUILDER_OK, fakeResponseData));

		Message message = new Message(MessageType.DECKBUILDER_REQUEST, new DeckBuilderRequest());

		deckBuilderController.handleDeckBuilderRequest(mockClientHandler, message);

		verify(mockUser).setDecks(fakeDecks);
		verify(mockGameState).setState(ClientState.IN_DECKBUILDER);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(mockClientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.DECKBUILDER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.DECKBUILDER_OK, result.getStatus());
		assertSame(fakeResponseData, result.getData());
	}

}