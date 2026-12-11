package cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow;

import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.*;
import java.io.*;
import java.util.*;

/** Internal only; callers first authorize the local resource and resolve its persisted remote IDs. */
public interface RagflowClient {
    RagflowDatasetDTO createDataset(RagflowConnection c, String name, String embeddingModel, String parserId, Map<String, Object> parserConfig);
    void updateDataset(RagflowConnection c, String datasetId, String name, String description, String parserId, Map<String, Object> parserConfig);
    /** Only the durable empty-library update path may supply an embedding change. */
    default void updateDataset(RagflowConnection c, String datasetId, String name, String description,
                               String parserId, Map<String, Object> parserConfig, String embeddingModel) {
        if (embeddingModel != null) throw new RagflowClientException(RagflowClientException.Kind.INVALID_REQUEST, false);
        updateDataset(c, datasetId, name, description, parserId, parserConfig);
    }
    void deleteDataset(RagflowConnection c, String datasetId);
    RagflowResponse<RagflowDatasetDTO> listDatasets(RagflowConnection c, String datasetId, int page, int size);
    RagflowDocumentDTO uploadDocument(RagflowConnection c, String datasetId, String filename, long length, InputStream file);
    RagflowResponse<RagflowDocumentDTO> listDocuments(RagflowConnection c, String datasetId, String documentId, int page, int size);
    RagflowDocumentDTO updateDocument(RagflowConnection c, String datasetId, String documentId, String name, Map<String,Object> metaFields,
                                     String parserId, Map<String,Object> parserConfig, Boolean enabled);
    void downloadDocument(RagflowConnection c, String datasetId, String documentId, OutputStream destination);
    void deleteDocument(RagflowConnection c, String datasetId, String documentId);
    void startParse(RagflowConnection c, String datasetId, List<String> documentIds);
    void stopParse(RagflowConnection c, String datasetId, List<String> documentIds);
    RagflowResponse<RagflowChunkDTO> listChunks(RagflowConnection c, String datasetId, String documentId, int page, int size);
    RagflowChunkDTO addChunk(RagflowConnection c, String datasetId, String documentId, String content, List<String> keywords);
    void updateChunk(RagflowConnection c, String datasetId, String documentId, String chunkId, String content, List<String> keywords);
    void deleteChunk(RagflowConnection c, String datasetId, String documentId, String chunkId);
    void setChunkAvailability(RagflowConnection c, String datasetId, String documentId, List<String> chunkIds, boolean available);
    RagflowRetrievalResponse retrieve(RagflowConnection c, RagflowRetrievalRequest request);
}
