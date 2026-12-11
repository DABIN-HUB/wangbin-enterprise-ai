package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.chunk.RetrievalSearchRespVO;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.*;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import cn.iocoder.yudao.module.enterpriseai.service.ragflow.RagflowConfigService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.*;
import java.util.*;
import java.util.function.BooleanSupplier;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.AGENT_USE;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.KNOWLEDGE_RETRIEVE;
import static cn.iocoder.yudao.module.enterpriseai.enums.permission.AiAgentActionEnum.USE;
import static cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow.RetrievalResult.Status.*;

/** Scoped read-only retrieval. No task retries, credential-bearing projections or DB locks across remote IO. */
@Service
public class RagflowKnowledgeRetrievalService {
    public static final int MAX_CALLS = 8, MAX_DOCUMENTS = 4096, MAX_GROUP = 512, MAX_HITS = 100, MAX_CHARS = 32768;
    @Resource private AiAccessPolicyService policy;
    @Resource private RagflowConfigService configs;
    @Resource private RagflowClient client;

    /** One server-owned budget per logical retrieval or accepted round, shared by concurrent callbacks. */
    public static final class Budget {
        private int calls, documents, hits, chars;
        private final Map<Long,Integer> libraryHits = new HashMap<>(), libraryChars = new HashMap<>();
        private final Set<KnowledgeHit.Key> seen = new HashSet<>();
        private final Instant deadline = Instant.now().plusSeconds(60);
        public synchronized boolean acquire(int count) {
            if (count <= 0 || count > MAX_GROUP || calls >= MAX_CALLS || documents > MAX_DOCUMENTS-count) return false;
            calls++; documents += count; return true;
        }
        private synchronized KnowledgeHit keep(KnowledgeHit hit, RagflowRetrievalConfig cfg) {
            long id = hit.knowledgeId();
            if (hits >= MAX_HITS || libraryHits.getOrDefault(id,0) >= cfg.topK() || seen.contains(hit.key())) return null;
            int remaining = Math.min(MAX_CHARS-chars, cfg.maxEvidenceChars()-libraryChars.getOrDefault(id,0));
            if (remaining <= 0) return null;
            KnowledgeHit bounded = hit.bounded(remaining);
            if (bounded.excerpt().isBlank()) return null;
            seen.add(hit.key()); hits++; chars += bounded.excerpt().length();
            libraryHits.merge(id,1,Integer::sum); libraryChars.merge(id,bounded.excerpt().length(),Integer::sum);
            return bounded;
        }
    }
    private static final class Library {
        final Long id; final RetrievalScope.KnowledgeScope scope; final RagflowRetrievalConfig cfg;
        final List<Map.Entry<Long,RetrievalScope.DocumentScope>> docs;
        final Map<KnowledgeHit.Key,KnowledgeHit> candidates = new HashMap<>();
        int offset, successes, failures, retained; boolean limited; String errorCode;
        Library(Long id, RetrievalScope.KnowledgeScope scope, Integer topK) {
            this.id=id; this.scope=scope;
            var base=scope.retrievalConfig();
            cfg=new RagflowRetrievalConfig(topK==null ? base.topK() : Math.min(topK,base.topK()),base.similarityThreshold(),
                    base.keywordWeight(),base.candidateCount(),base.rerankModel(),base.maxEvidenceChars());
            docs=new ArrayList<>(scope.documents().entrySet()); limited=scope.moreDocuments();
        }
        RetrievalResult.Status status() {
            if (successes==0 && failures>0) return UPSTREAM_ERROR;
            if (limited || failures>0) return PARTIAL;
            if (successes==0) return EMPTY_SCOPE;
            return retained==0 ? NO_HIT : SUCCESS;
        }
    }
    public static String query(String input) {
        if (input==null || input.strip().isEmpty() || input.strip().length()>4096) throw exception(RETRIEVAL_CONFIG_INVALID);
        return input.strip();
    }
    private static Integer topK(Integer value) {
        if (value!=null && (value<1 || value>100)) throw exception(RETRIEVAL_CONFIG_INVALID);
        return value;
    }
    public RetrievalResult retrieve(AiAccessContext ctx, Long agentId, List<Long> selectedKnowledgeIds,
                                    String query, RagflowRetrievalConfig config) {
        if (config!=null && (config.similarityThreshold()!=null || config.keywordWeight()!=null || config.candidateCount()!=null
                || config.rerankModel()!=null || config.maxEvidenceChars()!=null)) throw exception(RETRIEVAL_CONFIG_INVALID);
        query=query(query);
        Budget budget=new Budget();
        return retrieveAccepted(ctx,policy.resolveRetrievalScope(ctx,agentId,selectedKnowledgeIds),null,query,
                config==null?null:config.topK(),budget,budget.deadline,()->false);
    }
    public RetrievalSearchRespVO search(Long knowledgeId,String query,Integer topK) {
        if (knowledgeId==null || knowledgeId<=0) throw exception(RETRIEVAL_SCOPE_INVALID);
        query=query(query); topK=topK(topK);
        Budget budget=new Budget(); var ctx=policy.context();
        return RetrievalSearchRespVO.from(retrieveAccepted(ctx,policy.resolveManagementRetrievalScope(ctx,knowledgeId),null,
                query,topK,budget,budget.deadline,()->false));
    }
    public List<RetrievalSearchRespVO.DirectoryItem> directory(Long agentId) {
        var ctx=policy.context();
        var scope=agentId==null?policy.resolveManagementRetrievalScope(ctx,null):policy.resolveRetrievalScope(ctx,agentId,null);
        return directoryItems(ctx, scope);
    }
    /** Employee selection: a disabled knowledge switch is an authorized empty directory, not a retrieval failure. */
    public List<RetrievalSearchRespVO.DirectoryItem> myDirectory(Long agentId) {
        if (agentId == null || agentId <= 0) throw exception(RETRIEVAL_SCOPE_INVALID);
        var login = SecurityFrameworkUtils.getLoginUser();
        if (login == null || SecurityFrameworkUtils.getAuthentication() == null
                || !SecurityFrameworkUtils.getAuthentication().isAuthenticated() || SecurityFrameworkUtils.skipPermissionCheck()
                || login.getExpiresTime() != null && !LocalDateTime.now().isBefore(login.getExpiresTime()))
            throw exception(RESOURCE_ACCESS_DENIED);
        login.setContext(null);
        var ctx = policy.context();
        policy.requireFunction(ctx, AGENT_USE);
        policy.requireFunction(ctx, KNOWLEDGE_RETRIEVE);
        var agent = policy.requireAgent(ctx, agentId, USE);
        if (!Boolean.TRUE.equals(agent.getKnowledgeEnabled())) return List.of();
        return directoryItems(ctx, policy.resolveRetrievalScope(ctx, agentId, null));
    }
    private List<RetrievalSearchRespVO.DirectoryItem> directoryItems(AiAccessContext ctx, RetrievalScope scope) {
        policy.recheckRetrievalScope(ctx,scope);
        return scope.knowledges().entrySet().stream().map(e -> new RetrievalSearchRespVO.DirectoryItem(e.getKey(),e.getValue().name(),
                e.getValue().retrievalConfig().topK(),e.getValue().hasReadyDocuments())).toList();
    }
    public RetrievalResult retrieveAccepted(AiAccessContext ctx, RetrievalScope accepted, List<Long> selectedIds,
            String input,Integer requestedTopK,Budget budget,Instant deadline,BooleanSupplier cancelled) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw exception(RETRIEVAL_SCOPE_INVALID);
        String query=query(input); Integer top=topK(requestedTopK);
        Objects.requireNonNull(budget); Objects.requireNonNull(deadline); Objects.requireNonNull(cancelled);
        Instant limit=deadline.isBefore(budget.deadline)?deadline:budget.deadline;
        RetrievalScope scope=accepted.narrow(selectedIds);
        check(ctx,accepted,cancelled);
        List<Library> libraries=scope.knowledges().entrySet().stream().map(e -> new Library(e.getKey(),e.getValue(),top)).toList();
        Deque<Library> queue=new ArrayDeque<>(libraries.stream().filter(l -> !l.docs.isEmpty()).toList());
        while (!queue.isEmpty()) {
            Library lib=queue.removeFirst();
            long remaining=Duration.between(Instant.now(),limit).toMillis();
            if (remaining<1000) { lib.limited=true; break; }
            int count=Math.min(MAX_GROUP,lib.docs.size()-lib.offset);
            if (!budget.acquire(count)) { lib.limited=true; break; }
            var group=lib.docs.subList(lib.offset,lib.offset+count); lib.offset+=count;
            Map<String,Map.Entry<Long,RetrievalScope.DocumentScope>> allowed=new LinkedHashMap<>();
            for (var doc:group) if (allowed.put(doc.getValue().remoteDocumentId(),doc)!=null) throw exception(RETRIEVAL_SCOPE_INVALID);
            check(ctx,accepted,cancelled);
            RagflowConnection connection=configs.resolve(ctx,lib.scope.configId(),lib.scope.configRevision());
            remaining=Duration.between(Instant.now(),limit).toMillis();
            if (remaining<1000) { lib.limited=true; break; }
            var bounded=new RagflowConnection(connection.tenantId(),connection.configId(),connection.revision(),connection.baseUrl(),
                    connection.apiVersion(),connection.apiKey(),(int)Math.min(connection.connectTimeoutMs(),remaining),
                    (int)Math.min(connection.readTimeoutMs(),remaining));
            List<KnowledgeHit> verified=null;
            try {
                var response=client.retrieve(bounded,new RagflowRetrievalRequest(query,lib.scope.embeddingModel(),
                        Map.of(lib.scope.remoteDatasetId(),allowed.keySet()),lib.cfg));
                verified=verify(lib,allowed,response);
            } catch (RagflowClientException ex) { lib.failures++; lib.errorCode=ex.getKind().name(); }
            check(ctx,accepted,cancelled);
            if (verified!=null && !Instant.now().isAfter(limit)) {
                lib.successes++;
                for (KnowledgeHit hit:verified) lib.candidates.merge(hit.key(),hit,(a,b)->ORDER.compare(a,b)<=0?a:b);
            } else if (verified!=null) { lib.limited=true; }
            if (lib.offset<lib.docs.size()) queue.addLast(lib);
        }
        for (Library lib:libraries) if (lib.offset<lib.docs.size()) lib.limited=true;
        check(ctx,accepted,cancelled);
        // Rank ONLY within each library. Round-robin over ranked queues preserves cross-library ordering/fairness.
        List<Deque<KnowledgeHit>> ranked=new ArrayList<>();
        for (Library lib:libraries) ranked.add(new ArrayDeque<>(lib.candidates.values().stream().sorted(ORDER).limit(lib.cfg.topK()).toList()));
        List<KnowledgeHit> hits=new ArrayList<>();
        boolean pending=true;
        while (pending) {
            pending=false;
            for (int i=0;i<libraries.size();i++) {
                var lib=libraries.get(i); var list=ranked.get(i); if (list.isEmpty()) continue;
                pending=true; var candidate=list.removeFirst();
                var kept=budget.keep(candidate.bounded(2000),lib.cfg);
                if (kept==null) { lib.limited=true; continue; }
                if (kept.truncated()) lib.limited=true;
                hits.add(kept); lib.retained++;
            }
        }
        check(ctx,accepted,cancelled);
        List<RetrievalResult.KnowledgeResult> results=libraries.stream().map(l -> new RetrievalResult.KnowledgeResult(
                l.id,l.scope.name(),l.status(),l.retained,l.errorCode)).toList();
        boolean limited=libraries.stream().anyMatch(l->l.limited || l.failures>0);
        int successes=libraries.stream().mapToInt(l->l.successes).sum(), failures=libraries.stream().mapToInt(l->l.failures).sum();
        var status=successes==0 && failures>0?UPSTREAM_ERROR:limited?PARTIAL:successes==0?EMPTY_SCOPE:hits.isEmpty()?NO_HIT:SUCCESS;
        return new RetrievalResult(query,status,hits,results,limited);
    }
    private void check(AiAccessContext ctx,RetrievalScope accepted,BooleanSupplier cancelled) {
        if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) throw exception(RETRIEVAL_SCOPE_INVALID);
        policy.recheckRetrievalScope(ctx,accepted);
    }
    private static final Comparator<KnowledgeHit> ORDER=Comparator.comparing(KnowledgeHit::score,
            Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(KnowledgeHit::documentId).thenComparing(KnowledgeHit::remoteChunkId);
    private static List<KnowledgeHit> verify(Library lib,Map<String,Map.Entry<Long,RetrievalScope.DocumentScope>> allowed,
                                             RagflowRetrievalResponse response) {
        if(response==null || response.chunks().size()>lib.cfg.topK()) throw malformed();
        Set<String> seen=new HashSet<>(); List<KnowledgeHit> hits=new ArrayList<>();
        for(var chunk:response.chunks()) {
            var doc=allowed.get(chunk.documentId());
            if(doc==null || !lib.scope.remoteDatasetId().equals(chunk.datasetId()) || chunk.id()==null
                    || !chunk.id().matches("[A-Za-z0-9_-]{1,128}") || !seen.add(chunk.id()) || chunk.content()==null) throw malformed();
            if(Boolean.FALSE.equals(chunk.available()) || chunk.content().isBlank()) { lib.limited=true; continue; }
            hits.add(new KnowledgeHit(lib.id,lib.scope.name(),doc.getKey(),doc.getValue().name(),doc.getValue().version(),
                    doc.getValue().revision(),lib.scope.configId(),chunk.documentId(),chunk.id(),chunk.content(),chunk.similarity(),false));
        }
        return hits;
    }
    private static RagflowClientException malformed() { return new RagflowClientException(RagflowClientException.Kind.MALFORMED_RESPONSE,false); }
}
