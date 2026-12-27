package thearchis.server.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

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
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.BackNavigationRequest;
import thearchis.common.message.request.collection.CollectionRequest;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

@ExtendWith(MockitoExtension.class)
class BackNavigationControllerTest {

	@Mock
	private ClientHandler clientHandler;
	@Mock
	private GameState mockGameState;
	@Mock
	private User mockUser;
	@Mock
	private Server mockServer;
	@InjectMocks
	private BackNavigationController backNavigationController;

	private MockedStatic<Server> mockedServer;

	@BeforeEach
	void initStaticMock() {
		mockedServer = mockStatic(Server.class);
		mockedServer.when(Server::getInstance).thenReturn(mockServer);
		lenient().when(clientHandler.getGameState()).thenReturn(mockGameState);
	}

	@AfterEach
	void closeStaticMock() {
		mockedServer.close();
	}

	private void setupAuthenticatedUser() {
		lenient().when(clientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("AuthenticatedUser");
		when(mockServer.isUserAuthenticated("AuthenticatedUser")).thenReturn(true);
	}

	@Test
	@DisplayName("Rifiuta BACKNAVIGATION_REQUEST per user null")
	void testHandleBackNavigationNullUser() {
		when(clientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(null);

		Message message = new Message(MessageType.BACKNAVIGATION_REQUEST, new BackNavigationRequest());
		backNavigationController.handleBackNavigationRequest(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BACKNAVIGATION_REQUEST per utente non autenticato")
	void testHandleBackNavigationUserNotAuthenticated() {
		when(clientHandler.getClientId()).thenReturn(1);
		when(mockGameState.getUser()).thenReturn(mockUser);
		when(mockUser.getNickname()).thenReturn("NotAuthenticatedUser");
		when(mockServer.isUserAuthenticated("NotAuthenticatedUser")).thenReturn(false);

		Message message = new Message(MessageType.BACKNAVIGATION_REQUEST, new BackNavigationRequest());
		backNavigationController.handleBackNavigationRequest(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BACKNAVIGATION_REQUEST per payload null")
	void testHandleBackNavigationNullPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.BACKNAVIGATION_REQUEST, null);
		backNavigationController.handleBackNavigationRequest(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BACKNAVIGATION_REQUEST per payload errato")
	void testHandleBackNavigationBadPayload() {
		setupAuthenticatedUser();

		Message message = new Message(MessageType.BACKNAVIGATION_REQUEST, new CollectionRequest());
		backNavigationController.handleBackNavigationRequest(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta BACKNAVIGATION_REQUEST per transizione non valida")
	void testHandleBackNavigationInvalidTransition() {
		setupAuthenticatedUser();
		when(mockGameState.getState()).thenReturn(ClientState.IN_MATCH);

		Message message = new Message(MessageType.BACKNAVIGATION_REQUEST, new BackNavigationRequest());
		backNavigationController.handleBackNavigationRequest(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertEquals(ClientState.IN_MATCH, result.getData());
		verify(mockGameState, never()).setState(any());
	}

	@Test
	@DisplayName("Accetta BACKNAVIGATION_REQUEST per transizione valida")
	void testHandleBackNavigationValidTransition() {
		setupAuthenticatedUser();
		when(mockGameState.getState()).thenReturn(ClientState.IN_COLLECTION);

		Message message = new Message(MessageType.BACKNAVIGATION_REQUEST, new BackNavigationRequest());
		backNavigationController.handleBackNavigationRequest(clientHandler, message);

		verify(mockGameState).setState(ClientState.MAIN_MENU);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BACKNAVIGATION_OK, result.getStatus());
		assertEquals(ClientState.MAIN_MENU, result.getData());
	}

	@Test
	@DisplayName("Accetta BACKNAVIGATION_REQUEST da MAIN_MENU ed effettua il logout")
	void testHandleBackNavigationLogout() {
		setupAuthenticatedUser();
		when(mockGameState.getState()).thenReturn(ClientState.MAIN_MENU);

		Message message = new Message(MessageType.BACKNAVIGATION_REQUEST, new BackNavigationRequest());
		backNavigationController.handleBackNavigationRequest(clientHandler, message);

		verify(mockGameState).setState(ClientState.NOT_AUTHENTICATED);
		verify(mockServer).removeAuthenticatedUser("AuthenticatedUser");
		verify(clientHandler).clearUser();

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.BACKNAVIGATION_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BACKNAVIGATION_OK, result.getStatus());
		assertEquals(ClientState.NOT_AUTHENTICATED, result.getData());
	}

}