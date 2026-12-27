package thearchis.server.controller;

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
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;
import thearchis.common.message.Message;
import thearchis.common.message.MessageType;
import thearchis.common.message.request.AuthenticationRequest;
import thearchis.common.message.request.collection.CollectionRequest;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;
import thearchis.server.db.AuthenticationRepository;
import thearchis.server.handler.ClientHandler;
import thearchis.server.handler.Server;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationControllerTest {

	@Mock
	private ClientHandler clientHandler;
	@Mock
	private GameState mockGameState;
	@Mock
	private Server mockServer;
	@Mock
	private AuthenticationRepository mockAuthenticationRepository;
	@InjectMocks
	private AuthenticationController authenticationController;

	@BeforeEach
	void setUp() {
		lenient().when(clientHandler.getClientId()).thenReturn(1);
		lenient().when(clientHandler.getGameState()).thenReturn(mockGameState);
	}

	@Test
	@DisplayName("Rifiuta REGISTER_REQUEST per payload nullo")
	void testHandleRegisterNullPayload() {
		Message message = new Message(MessageType.REGISTER_REQUEST, null);

		authenticationController.handleRegister(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.REGISTER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta REGISTER_REQUEST per payload errato")
	void testHandleRegisterBadPayload() {
		Message message = new Message(MessageType.REGISTER_REQUEST, new CollectionRequest());

		authenticationController.handleRegister(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.REGISTER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta REGISTER_REQUEST per credenziali nulle")
	void testHandleRegisterNullCredentials() {
		AuthenticationRequest nullCredentials = mock(AuthenticationRequest.class);

		Message message = new Message(MessageType.REGISTER_REQUEST, nullCredentials);

		authenticationController.handleRegister(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.REGISTER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta REGISTER_REQUEST per credenziali vuote")
	void testHandleRegisterEmptyCredentials() {
		AuthenticationRequest emptyCredentials = mock(AuthenticationRequest.class);
		when(emptyCredentials.getNickname()).thenReturn("");
		when(emptyCredentials.getPassword()).thenReturn("");

		Message message = new Message(MessageType.REGISTER_REQUEST, emptyCredentials);

		authenticationController.handleRegister(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.REGISTER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Propaga errore di registrazione per nickname già esistente")
	void testHandleRegisterDuplicateNickname() {
		when(mockAuthenticationRepository.registerUser("ExistingUser", "Pass123"))
				.thenReturn(new OperationResult<>(OperationStatus.NICKNAME_ALREADY_EXISTS, null));

		AuthenticationRequest credentials = new AuthenticationRequest("ExistingUser", "Pass123");
		Message message = new Message(MessageType.REGISTER_REQUEST, credentials);

		authenticationController.handleRegister(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.REGISTER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.NICKNAME_ALREADY_EXISTS, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("Registrazione eseguita con successo.")
	void testHandleRegisterSuccess() {
		when(mockAuthenticationRepository.registerUser("NewUser", "Pass123"))
				.thenReturn(new OperationResult<>(OperationStatus.REGISTER_OK, null));

		AuthenticationRequest credentials = new AuthenticationRequest("NewUser", "Pass123");
		Message message = new Message(MessageType.REGISTER_REQUEST, credentials);

		authenticationController.handleRegister(clientHandler, message);

		verify(mockAuthenticationRepository).registerUser("NewUser", "Pass123");

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.REGISTER_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.REGISTER_OK, result.getStatus());
		assertNull(result.getData(), "Il payload di esito della registrazione deve essere null");
	}

	@Test
	@DisplayName("Rifiuta LOGIN_REQUEST per payload nullo")
	void testHandleLoginBadMessage() {
		Message message = new Message(MessageType.LOGIN_REQUEST, null);

		authenticationController.handleLogin(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.LOGIN_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta LOGIN_REQUEST per payload errato")
	void testHandleLoginBadPayload() {
		Message message = new Message(MessageType.LOGIN_REQUEST, new CollectionRequest());

		authenticationController.handleLogin(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.LOGIN_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta LOGIN_REQUEST per credenziali nulle")
	void testHandleLoginNullCredentials() {
		AuthenticationRequest nullCredentials = mock(AuthenticationRequest.class);

		Message message = new Message(MessageType.LOGIN_REQUEST, nullCredentials);

		authenticationController.handleLogin(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.LOGIN_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta LOGIN_REQUEST per credenziali vuote")
	void testHandleLoginEmptyCredentials() {
		AuthenticationRequest emptyCredentials = mock(AuthenticationRequest.class);
		when(emptyCredentials.getNickname()).thenReturn("");
		when(emptyCredentials.getPassword()).thenReturn("");

		Message message = new Message(MessageType.LOGIN_REQUEST, emptyCredentials);

		authenticationController.handleLogin(clientHandler, message);

		ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
		verify(clientHandler).sendMessage(captor.capture());

		Message response = captor.getValue();
		assertEquals(MessageType.LOGIN_RESPONSE, response.getType());

		OperationResult<?> result = (OperationResult<?>) response.getData();
		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
	}

	@Test
	@DisplayName("Rifiuta LOGIN_REQUEST di un utente già loggato")
	void testHandleLoginAlreadyLoggedIn() {
		try (MockedStatic<Server> mockedServer = mockStatic(Server.class)) {
			mockedServer.when(Server::getInstance).thenReturn(mockServer);
			when(mockServer.isUserAuthenticated("alreadyLoggedUser")).thenReturn(true);

			AuthenticationRequest credentials = new AuthenticationRequest("alreadyLoggedUser", "password123");
			Message message = new Message(MessageType.LOGIN_REQUEST, credentials);

			authenticationController.handleLogin(clientHandler, message);

			verify(mockAuthenticationRepository, never()).loginUser(any(), any());
			verify(mockGameState, never()).setUser(any());
			verify(mockGameState, never()).setState(any());
			verify(mockServer, never()).registerLoggedUser(any(), anyInt());

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(clientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.LOGIN_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.ALREADY_LOGGED_IN, result.getStatus());
		}
	}

	@Test
	@DisplayName("Non aggiorna stato o sessione se LOGIN_REQUEST fallisce")
	void testHandleLoginFailure() {
		try (MockedStatic<Server> mockedServer = mockStatic(Server.class)) {
			mockedServer.when(Server::getInstance).thenReturn(mockServer);
			when(mockServer.isUserAuthenticated("ValidUser")).thenReturn(false);
			when(mockAuthenticationRepository.loginUser("ValidUser", "WrongPass"))
					.thenReturn(new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null));

			AuthenticationRequest credentials = new AuthenticationRequest("ValidUser", "WrongPass");
			Message message = new Message(MessageType.LOGIN_REQUEST, credentials);

			authenticationController.handleLogin(clientHandler, message);

			verify(mockGameState, never()).setUser(any());
			verify(mockGameState, never()).setState(any());
			verify(mockServer, never()).registerLoggedUser(any(), anyInt());

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(clientHandler).sendMessage(captor.capture());
			assertEquals(MessageType.LOGIN_RESPONSE, captor.getValue().getType());
			assertEquals(OperationStatus.INVALID_CREDENTIALS,
					((OperationResult<?>) captor.getValue().getData()).getStatus());
		}
	}

	@Test
	@DisplayName("Login eseguito con successo.")
	void testHandleLoginSuccess() {
		try (MockedStatic<Server> mockedServer = mockStatic(Server.class)) {
			mockedServer.when(Server::getInstance).thenReturn(mockServer);
			when(mockServer.isUserAuthenticated("ValidUser")).thenReturn(false);

			User fakeuser = new User("ValidUser", 100, new Collection(0), new DeckList(), 0, 0);
			when(mockAuthenticationRepository.loginUser("ValidUser", "Pass123"))
					.thenReturn(new OperationResult<>(OperationStatus.LOGIN_OK, fakeuser));

			AuthenticationRequest credentials = new AuthenticationRequest("ValidUser", "Pass123");
			Message message = new Message(MessageType.LOGIN_REQUEST, credentials);

			authenticationController.handleLogin(clientHandler, message);

			verify(mockGameState).setUser(fakeuser);
			verify(mockGameState).setState(ClientState.MAIN_MENU);
			verify(mockServer).registerLoggedUser("ValidUser", 1);

			ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
			verify(clientHandler).sendMessage(captor.capture());

			Message response = captor.getValue();
			assertEquals(MessageType.LOGIN_RESPONSE, response.getType());

			OperationResult<?> result = (OperationResult<?>) response.getData();
			assertEquals(OperationStatus.LOGIN_OK, result.getStatus());
		}
	}

}