package thearchis.server.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;

import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.User;
import thearchis.server.db.MongoDBManager;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServerTest {

	@Mock
	private MongoDBManager mockDbManager;
	@Mock
	private ServerSocket mockServerSocket;
	@Mock
	private Socket mockSocket;
	@Mock
	private ExecutorService mockThreadPool;

	private Server server;

	@BeforeEach
	void setUp() throws Exception {
		resetSingleton();
		server = Server.getInstance();
	}

	private void resetSingleton() throws Exception {
		Field instanceField = Server.class.getDeclaredField("instance");
		instanceField.setAccessible(true);
		instanceField.set(null, null);
	}

	private void setField(Object target, String fieldName, Object value) throws Exception {
		Field field = target.getClass().getDeclaredField(fieldName);
		field.setAccessible(true);
		field.set(target, value);
	}

	@SuppressWarnings("unchecked")
	private <T> T getField(Object target, String fieldName) throws Exception {
		Field field = target.getClass().getDeclaredField(fieldName);
		field.setAccessible(true);
		return (T) field.get(target);
	}

	private void invokePrivateMethod(Object target, String methodName, Class<?>[] paramTypes, Object... args)
			throws Exception {
		Method method = target.getClass().getDeclaredMethod(methodName, paramTypes);
		method.setAccessible(true);
		method.invoke(target, args);
	}

	@Test
	@DisplayName("getInstance: restituisce sempre la stessa istanza Singleton")
	void testGetInstance() {
		Server first = Server.getInstance();
		Server second = Server.getInstance();

		assertNotNull(first);
		assertSame(first, second);
	}

	@Test
	@DisplayName("run: connette il DB, accetta connessioni client e arresta il server su SocketException")
	void testRun() throws Exception {
		setField(server, "clientThreadPool", mockThreadPool);

		when(mockSocket.getInetAddress()).thenReturn(InetAddress.getLoopbackAddress());
		when(mockServerSocket.accept()).thenReturn(mockSocket).thenAnswer(invocation -> {
			invokePrivateMethod(server, "stopServer", new Class<?>[] {});
			throw new SocketException("Socket closed");
		});
		when(mockServerSocket.isClosed()).thenReturn(true);

		try (MockedConstruction<MongoDBManager> dbConstruction = mockConstruction(MongoDBManager.class);
				MockedConstruction<ServerSocket> socketConstruction = mockConstruction(ServerSocket.class,
						(mock, context) -> {
							when(mock.accept()).thenAnswer(inv -> mockServerSocket.accept());
							when(mock.isClosed()).thenAnswer(inv -> mockServerSocket.isClosed());
						})) {

			server.run();

			assertEquals(1, dbConstruction.constructed().size());
			MongoDBManager constructedDb = dbConstruction.constructed().get(0);
			verify(constructedDb).dbConnect();
			verify(constructedDb).dbClose();

			verify(mockThreadPool).submit(any(Runnable.class));
			verify(mockThreadPool).shutdown();
		}
	}

	@Test
	@DisplayName("initializeClient: inizializza ClientHandler, lo registra in activeClients e lo sottomette al thread pool")
	void testInitializeClientSuccess() throws Exception {
		setField(server, "clientThreadPool", mockThreadPool);

		try (MockedConstruction<ClientHandler> handlerConstruction = mockConstruction(ClientHandler.class)) {
			invokePrivateMethod(server, "initializeClient", new Class<?>[] { Socket.class }, mockSocket);

			assertEquals(1, handlerConstruction.constructed().size());
			ClientHandler createdHandler = handlerConstruction.constructed().get(0);

			verify(createdHandler).init();
			verify(mockThreadPool).submit(createdHandler);

			ConcurrentMap<Integer, ClientHandler> activeClients = getField(server, "activeClients");
			assertEquals(1, activeClients.size());
			assertSame(createdHandler, activeClients.get(1));

			AtomicInteger idGen = getField(server, "idGenerator");
			assertEquals(2, idGen.get());
		}
	}

	@Test
	@DisplayName("removeClient: rimuove client attivo e relativa autenticazione se presente")
	void testRemoveClientAuthenticated() throws Exception {
		ConcurrentMap<Integer, ClientHandler> activeClients = getField(server, "activeClients");
		ClientHandler mockHandler = mock(ClientHandler.class);
		GameState mockGameState = mock(GameState.class);
		User mockuser = mock(User.class);

		when(mockHandler.getGameState()).thenReturn(mockGameState);
		when(mockGameState.getUser()).thenReturn(mockuser);
		when(mockuser.getNickname()).thenReturn("Herouser");

		activeClients.put(10, mockHandler);
		server.registerLoggedUser("Herouser", 10);

		assertTrue(server.isUserAuthenticated("Herouser"));

		server.removeClient(10);

		assertFalse(activeClients.containsKey(10));
		assertFalse(server.isUserAuthenticated("Herouser"));
	}

	@Test
	@DisplayName("removeClient: rimuove client non autenticato (user null) senza toccare authenticatedUsers")
	void testRemoveClientNotAuthenticated() throws Exception {
		ConcurrentMap<Integer, ClientHandler> activeClients = getField(server, "activeClients");
		ClientHandler mockHandler = mock(ClientHandler.class);
		GameState mockGameState = mock(GameState.class);

		when(mockHandler.getGameState()).thenReturn(mockGameState);
		when(mockGameState.getUser()).thenReturn(null);

		activeClients.put(20, mockHandler);
		server.registerLoggedUser("Otheruser", 99);

		server.removeClient(20);

		assertFalse(activeClients.containsKey(20));
		assertTrue(server.isUserAuthenticated("Otheruser"));
	}

	@Test
	@DisplayName("removeClient: gestisce senza errori la rimozione di un clientId inesistente")
	void testRemoveClientUnknownId() {
		assertDoesNotThrow(() -> server.removeClient(999));
	}

	@Test
	@DisplayName("stopServer: pulisce client attivi, chiude ServerSocket, arresta thread pool e chiude DB")
	void testStopServer() throws Exception {
		setField(server, "mongoDBManager", mockDbManager);
		setField(server, "serverSocket", mockServerSocket);
		setField(server, "clientThreadPool", mockThreadPool);

		ConcurrentMap<Integer, ClientHandler> activeClients = getField(server, "activeClients");
		ClientHandler handler1 = mock(ClientHandler.class);
		ClientHandler handler2 = mock(ClientHandler.class);
		activeClients.put(1, handler1);
		activeClients.put(2, handler2);

		when(mockServerSocket.isClosed()).thenReturn(false);

		invokePrivateMethod(server, "stopServer", new Class<?>[] {});

		verify(handler1).cleanUp();
		verify(handler2).cleanUp();
		assertTrue(activeClients.isEmpty());
		verify(mockServerSocket).close();
		verify(mockThreadPool).shutdown();
		verify(mockDbManager).dbClose();

		boolean running = getField(server, "running");
		assertFalse(running);
	}

	@Test
	@DisplayName("stopServer: è idempotente se chiamato quando running è già false")
	void testStopServerManyCalls() throws Exception {
		setField(server, "running", false);
		setField(server, "mongoDBManager", mockDbManager);
		setField(server, "clientThreadPool", mockThreadPool);

		invokePrivateMethod(server, "stopServer", new Class<?>[] {});

		verify(mockDbManager, never()).dbClose();
		verify(mockThreadPool, never()).shutdown();
	}

	@Test
	@DisplayName("registerLoggedUser / isUserAuthenticated / getAuthenticatedUsers: gestiscono correttamente gli utenti autenticati")
	void testAuthenticatedUsersManagement() {
		assertFalse(server.isUserAuthenticated("userOne"));

		server.registerLoggedUser("userOne", 5);

		assertTrue(server.isUserAuthenticated("userOne"));
		assertEquals(5, server.getAuthenticatedUsers().get("userOne"));
	}

	@Test
	@DisplayName("removeAuthenticatedUser: rimuove l'utente autenticato dalla mappa")
	void testRemoveAuthenticatedUser() {
		server.registerLoggedUser("userOne", 5);
		assertTrue(server.isUserAuthenticated("userOne"));

		server.removeAuthenticatedUser("userOne");

		assertFalse(server.isUserAuthenticated("userOne"));
		assertTrue(server.getAuthenticatedUsers().isEmpty());
	}

	@Test
	@DisplayName("removeAuthenticatedUser: ignora nickname null senza lanciare eccezioni né alterare la mappa")
	void testRemoveAuthenticatedUserNullNickname() {
		server.registerLoggedUser("userOne", 5);

		assertDoesNotThrow(() -> server.removeAuthenticatedUser(null));
		assertTrue(server.isUserAuthenticated("userOne"));
		assertEquals(1, server.getAuthenticatedUsers().size());
	}

}