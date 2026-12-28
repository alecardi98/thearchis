package thearchis.client.handler;

import thearchis.common.message.response.OperationResult;

public interface ClientObserver {

	void onServerResponse(OperationResult<?> result);

}