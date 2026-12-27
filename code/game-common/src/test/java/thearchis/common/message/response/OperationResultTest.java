package thearchis.common.message.response;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OperationResultTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente status e data")
	void testConstructor() {
		OperationResult<Void> operationResult = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
		assertNotNull(operationResult);
		assertEquals(OperationStatus.BAD_REQUEST, operationResult.getStatus());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se status è null")
	void testConstructorInvalidFields() {
		assertThrows(IllegalArgumentException.class, () -> new OperationResult<>(null, null));
	}

	@Test
	@DisplayName("getData: ritorna i valori corretti")
	void testGetData() {
		OperationResult<Integer> result = new OperationResult<>(OperationStatus.BUY_OK, 1);

		assertEquals(result.getData(), 1);
	}

}
