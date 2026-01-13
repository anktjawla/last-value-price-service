package com.example.price.api;

import com.example.price.api.exceptions.*;

import java.util.List;

public interface ProducerClient {
    BatchId startBatch(String producer);

    void addChunk(BatchId batchId, List<PriceRecord> chunk)
        throws BatchNotFoundException, InvalidBatchStateException, ValidationException;

    void completeBatch(BatchId batchId)
        throws BatchNotFoundException, InvalidBatchStateException;

    void cancelBatch(BatchId batchId)
        throws BatchNotFoundException, InvalidBatchStateException;
}
