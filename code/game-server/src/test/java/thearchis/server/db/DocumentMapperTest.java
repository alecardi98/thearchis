package thearchis.server.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;

class DocumentMapperTest {

	private DocumentMapper documentMapper;

	private HeroName getFirstPlayableHero() {
		for (HeroName hero : HeroName.values()) {
			if (hero.isPlayable()) {
				return hero;
			}
		}
		throw new IllegalStateException("Nessun HeroName giocabile trovato");
	}

	@BeforeEach
	void setUp() {
		documentMapper = new DocumentMapper();
	}

	@Test
	@DisplayName("fromDocToUser: restituisce null per documento null o corrotto")
	void testFromDocToUserCorruptedDocument() {
		assertNull(documentMapper.fromDocToUser(null));

		Document validCollection = new Document().append("dust", 10).append("cards", new Document());
		List<Document> validDeckList = List.of();

		Document missingNicknameDoc = new Document().append("collection", validCollection).append("deckList",
				validDeckList);

		Document blankNicknameDoc = new Document().append("nickname", "   ").append("collection", validCollection)
				.append("deckList", validDeckList);

		Document missingCollectionDoc = new Document().append("nickname", "userOne").append("deckList", validDeckList);

		Document corruptedCollectionDoc = new Document().append("nickname", "userOne")
				.append("collection", new Document().append("dust", 10)).append("deckList", validDeckList);

		Document missingDeckListDoc = new Document().append("nickname", "userOne").append("collection",
				validCollection);

		Document wrongDeckListTypeDoc = new Document().append("nickname", "userOne")
				.append("collection", validCollection).append("deckList", "notAList");

		Document wrongCoinsTypeDoc = new Document().append("nickname", "userOne").append("coins", "nonUnNumero")
				.append("collection", validCollection).append("deckList", validDeckList);

		assertNull(documentMapper.fromDocToUser(missingNicknameDoc));
		assertNull(documentMapper.fromDocToUser(blankNicknameDoc));
		assertNull(documentMapper.fromDocToUser(missingCollectionDoc));
		assertNull(documentMapper.fromDocToUser(corruptedCollectionDoc));
		assertNull(documentMapper.fromDocToUser(missingDeckListDoc));
		assertNull(documentMapper.fromDocToUser(wrongDeckListTypeDoc));
		assertNull(documentMapper.fromDocToUser(wrongCoinsTypeDoc));
	}

	@Test
	@DisplayName("fromDocToUser: esegue il parsing completo dell'utente e usa default 0 per campi opzionali")
	void testFromDocToUserSuccess() {
		HeroName playableHero = getFirstPlayableHero();
		Document collectionDoc = new Document().append("dust", 50).append("cards", new Document().append("101", 2));
		Document deckDoc = new Document().append("hero", playableHero.name()).append("battleDeck", true).append("cards",
				new Document().append("101", 2));

		Document userDoc = new Document().append("nickname", "ExistingUser").append("password", "SecretHash")
				.append("coins", 150).append("wins", 5).append("losses", 2).append("collection", collectionDoc)
				.append("deckList", List.of(deckDoc));

		User user = documentMapper.fromDocToUser(userDoc);

		assertNotNull(user);
		assertEquals("ExistingUser", user.getNickname());
		assertEquals(150, user.getCoins());
		assertEquals(5, user.getWins());
		assertEquals(2, user.getLosses());
		assertEquals(50, user.getCollection().getDust());
		assertEquals(2, user.getCollection().getCardQuantity(101));
		assertEquals(HeroName.getNumberOfPlayableHeroes(), user.getDeckList().getDecks().size());
		assertTrue(user.getDeckList().getDeckByHero(playableHero).isBattleDeck());

		Document minimalUserDoc = new Document().append("nickname", "MinimalUser")
				.append("collection", new Document().append("dust", 0).append("cards", new Document()))
				.append("deckList", List.of());
		User minimalUser = documentMapper.fromDocToUser(minimalUserDoc);
		assertNotNull(minimalUser);
		assertEquals(0, minimalUser.getCoins());
		assertEquals(0, minimalUser.getWins());
		assertEquals(0, minimalUser.getLosses());
	}

	@Test
	@DisplayName("fromDocToCollection: restituisce null per documento null o corrotto")
	void testFromDocToCollectionCorruptedDocument() {
		assertNull(documentMapper.fromDocToCollection(null));
		assertNull(documentMapper.fromDocToCollection(new Document().append("dust", 50)));
		assertNull(documentMapper.fromDocToCollection(new Document().append("dust", 50).append("cards", "invalid")));
		assertNull(documentMapper
				.fromDocToCollection(new Document().append("dust", "nonUnNumero").append("cards", new Document())));
	}

	@Test
	@DisplayName("fromDocToCollection: recupera collezione e gestisce voci cards non valide")
	void testFromDocToCollectionSuccessAndWarnings() {
		Document cardsDoc = new Document().append("101", 2).append("102", 1).append("notAnId", 3).append("103",
				"notAnInt");
		Document collectionDoc = new Document().append("dust", 75).append("cards", cardsDoc);

		Collection collection = documentMapper.fromDocToCollection(collectionDoc);

		assertNotNull(collection);
		assertEquals(75, collection.getDust());
		assertEquals(2, collection.getCardQuantity(101));
		assertEquals(1, collection.getCardQuantity(102));
		assertEquals(0, collection.getCardQuantity(103));
	}

	@Test
	@DisplayName("fromDocToDeckList: restituisce null per null e DeckList vuota per lista vuota")
	void testFromDocToDeckListNullOrEmpty() {
		assertNull(documentMapper.fromDocToDeckList(null));

		DeckList emptyResult = documentMapper.fromDocToDeckList(List.of());
		assertNotNull(emptyResult);
		assertEquals(HeroName.getNumberOfPlayableHeroes(), emptyResult.getDecks().size());
	}

	@Test
	@DisplayName("fromDocToDeckList: ignora elementi corrotti e applica battleDeck e cards validi")
	void testFromDocToDeckListHandlesInvalidEntries() {
		HeroName playableHero = getFirstPlayableHero();

		Document validDeck = new Document().append("hero", playableHero.name()).append("battleDeck", "notABoolean")
				.append("cards", new Document().append("101", 2).append("badId", 1).append("102", "badQty"));

		Document missingHeroDeck = new Document().append("cards", new Document());
		Document blankHeroDeck = new Document().append("hero", "  ").append("cards", new Document());
		Document invalidHeroDeck = new Document().append("hero", "UNKNOWN_HERO").append("cards", new Document());
		Document missingCardsDeck = new Document().append("hero", playableHero.name());

		List<Document> input = java.util.Arrays.asList(null, missingHeroDeck, blankHeroDeck, invalidHeroDeck,
				missingCardsDeck, validDeck);

		DeckList result = documentMapper.fromDocToDeckList(input);

		assertNotNull(result);
		Deck parsedDeck = result.getDeckByHero(playableHero);
		assertNotNull(parsedDeck);
		assertFalse(parsedDeck.isBattleDeck());
		assertEquals(2, parsedDeck.getCards().get(101));
	}

	@Test
	@DisplayName("fromUserToDoc: gestisce null e serializza con o senza password")
	void testFromUserToDoc() {
		assertNull(documentMapper.fromUserToDoc(null));
		assertNull(documentMapper.fromUserToDoc(null, "secret"));

		User user = new User("player1", 100, new Collection(25), new DeckList(), 3, 1);

		Document withPassword = documentMapper.fromUserToDoc(user, "secret");
		assertNotNull(withPassword);
		assertEquals("player1", withPassword.getString("nickname"));
		assertEquals("secret", withPassword.getString("password"));
		assertEquals(100, withPassword.getInteger("coins"));
		assertEquals(3, withPassword.getInteger("wins"));
		assertEquals(1, withPassword.getInteger("losses"));
		assertNotNull(withPassword.get("collection", Document.class));
		assertNotNull(withPassword.getList("deckList", Document.class));

		Document withoutPassword = documentMapper.fromUserToDoc(user);
		assertNotNull(withoutPassword);
		assertEquals("player1", withoutPassword.getString("nickname"));
		assertFalse(withoutPassword.containsKey("password"));
	}

	@Test
	@DisplayName("fromCollectionToDoc: restituisce null per collection null e serializza dust e cards")
	void testFromCollectionToDoc() {
		assertNull(documentMapper.fromCollectionToDoc(null));

		Collection collection = new Collection(0);
		collection.addCard(101);
		collection.addCard(101);
		collection.addCard(205);

		Document doc = documentMapper.fromCollectionToDoc(collection);

		assertNotNull(doc);
		assertEquals(collection.getDust(), doc.getInteger("dust"));
		Document cardsDoc = doc.get("cards", Document.class);
		assertNotNull(cardsDoc);
		assertEquals(2, cardsDoc.getInteger("101"));
		assertEquals(1, cardsDoc.getInteger("205"));
	}

	@Test
	@DisplayName("fromDeckListToDoc: restituisce null per null e gestisce decks null")
	void testFromDeckListToDoc() {
		assertNull(documentMapper.fromDeckListToDoc(null));

		DeckList realDeckList = new DeckList();
		List<Document> docs = documentMapper.fromDeckListToDoc(realDeckList);
		assertNotNull(docs);
		assertEquals(HeroName.getNumberOfPlayableHeroes(), docs.size());

		DeckList mockDeckList = mock(DeckList.class);
		when(mockDeckList.getDecks()).thenReturn(null);
		List<Document> emptyDocs = documentMapper.fromDeckListToDoc(mockDeckList);
		assertNotNull(emptyDocs);
		assertTrue(emptyDocs.isEmpty());
	}

	@Test
	@DisplayName("fromDeckToDocument: restituisce null per deck null e serializza hero, battleDeck e cards")
	void testFromDeckToDocument() {
		assertNull(documentMapper.fromDeckToDocument(null));

		HeroName playableHero = getFirstPlayableHero();
		Deck deck = new Deck(playableHero);
		deck.setBattleDeck(true);
		deck.addCard(101);

		Document doc = documentMapper.fromDeckToDocument(deck);

		assertNotNull(doc);
		assertEquals(playableHero.name(), doc.getString("hero"));
		assertEquals(Boolean.TRUE, doc.getBoolean("battleDeck"));
		Document cardsDoc = doc.get("cards", Document.class);
		assertNotNull(cardsDoc);
		assertEquals(1, cardsDoc.getInteger("101"));
	}

}