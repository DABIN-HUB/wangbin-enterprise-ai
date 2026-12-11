package cn.iocoder.yudao.module.enterpriseai.service.ragflow;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.enterpriseai.controller.admin.ragflow.vo.*;
import cn.iocoder.yudao.module.enterpriseai.dal.dataobject.knowledge.AiRagflowConfigDO;
import cn.iocoder.yudao.module.enterpriseai.dal.mysql.knowledge.AiRagflowConfigMapper;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.*;
import cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.dto.RagflowDatasetDTO;
import cn.iocoder.yudao.module.enterpriseai.service.permission.*;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.*;
import org.springframework.boot.logging.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.validation.annotation.Validated;
import java.util.*;
import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.AiPermissionConstants.RAGFLOW_CONFIG;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowSettings.*;
import static cn.iocoder.yudao.module.enterpriseai.framework.ai.core.ragflow.RagflowApiVersion.VERSION;

@Service("enterpriseAiRagflowConfigService")
@Validated
public class RagflowConfigServiceImpl implements RagflowConfigService {
    @Resource private AiAccessPolicyService accessPolicy;
    @Resource private AiRagflowConfigMapper mapper;
    @Resource private RagflowSettings settings;
    @Resource private RagflowClient client;
    @Resource private PlatformTransactionManager transactionManager;
    @PostConstruct void disableCredentialSqlLogging() {
        LoggingSystem.get(getClass().getClassLoader()).setLogLevel(AiRagflowConfigMapper.class.getName(), LogLevel.OFF);
    }
    private Long authorize() {
        AiAccessContext ctx=accessPolicy.context(); accessPolicy.requireFunction(ctx,RAGFLOW_CONFIG); return ctx.getTenantId();
    }
    private Long tenant(AiAccessContext ctx) {
        if(ctx==null) throw exception(RESOURCE_ACCESS_DENIED);
        AiAccessContext fresh=accessPolicy.context(ctx.getUserId());
        if(!Objects.equals(fresh.getTenantId(),ctx.getTenantId())) throw exception(RESOURCE_ACCESS_DENIED);
        return fresh.getTenantId();
    }
    private record References(boolean locked, boolean pending, String datasetId, String owner) {
        boolean replaceAllowed() { return !pending && (!locked || datasetId!=null && owner!=null && !owner.isBlank()); }
    }
    private References refs(Long tenant,AiRagflowConfigDO row) {
        if(row==null) return new References(false,false,null,null);
        boolean pending=mapper.unresolvedTask(tenant,row.getId())!=null || mapper.pinnedDocumentTask(tenant,row.getId(),false)!=null;
        boolean referenced=mapper.reference(tenant,row.getId())!=null;
        return new References(referenced||pending,pending,referenced?mapper.anchorDataset(tenant,row.getId()):null,row.getRemoteOwnerId());
    }
    @Override public AiRagflowConfigRespVO get() {
        Long tenant=authorize();
        AiRagflowConfigDO row=mapper.summary(tenant);
        if(row==null) return new AiRagflowConfigRespVO(null,false,"","",VERSION,"",10000,120000,1,null,false,null,false,true,true,null);
        References refs=refs(tenant,row); boolean hasKey=Boolean.TRUE.equals(row.getHasKey());
        return new AiRagflowConfigRespVO(row.getId(),true,row.getName(),row.getBaseUrl(),row.getApiVersion(),row.getWorkspaceLabel(),
                row.getConnectTimeoutMs(),row.getReadTimeoutMs(),row.getStatus(),row.getRevision(),hasKey,hasKey?MASK:null,
                refs.locked(),refs.replaceAllowed(),!refs.pending(),row.getUpdateTime());
    }
    @Override public AiRagflowCapabilitiesRespVO capabilities() { authorize(); return AiRagflowCapabilitiesRespVO.supported(); }
    private static void validate(AiRagflowConfigSaveReqVO req) {
        if(req==null || req.getName()==null || req.getName().isBlank() || req.getName().length()>100
                || req.getWorkspaceLabel()!=null && req.getWorkspaceLabel().length()>128 || !VERSION.equals(req.getApiVersion())
                || req.getStatus()==null || !Set.of(0,1).contains(req.getStatus()) || req.getKeyAction()==null
                || req.getRevision()!=null && req.getRevision()<0) throw exception(RAGFLOW_CONFIG_INVALID);
        validateTimeouts(req.getConnectTimeoutMs(),req.getReadTimeoutMs());
        if(req.getKeyAction()==AiRagflowConfigSaveReqVO.KeyAction.REPLACE) validateKey(req.getApiKey());
        else if(req.getApiKey()!=null&&!req.getApiKey().isEmpty()) throw exception(RAGFLOW_CONFIG_INVALID);
        if(req.getKeyAction()==AiRagflowConfigSaveReqVO.KeyAction.CLEAR&&req.getStatus()==0) throw exception(RAGFLOW_CONFIG_INVALID);
    }
    private record Plan(Long id, Long revision, String base, References references, boolean proof) {}
    private Plan plan(Long tenant,AiRagflowConfigSaveReqVO req,String url) {
        AiRagflowConfigDO row=mapper.lockConfig(tenant);
        if(row==null ? req.getRevision()!=null : !Objects.equals(row.getRevision(),req.getRevision()) || row.getRevision()==Long.MAX_VALUE) {
            throw exception(RAGFLOW_CONFIG_CONFLICT);
        }
        // A config revision advance would strand the durable document continuation or parse observation.
        if (row != null && mapper.pinnedDocumentTask(tenant,row.getId(),true) != null) throw exception(RAGFLOW_CONFIG_LOCKED);
        References refs=refs(tenant,row);
        boolean changed=row!=null && (!Objects.equals(row.getBaseUrl(),url)||!VERSION.equals(row.getApiVersion()));
        if(changed && refs.locked()) throw exception(RAGFLOW_CONFIG_LOCKED);
        if(changed && req.getKeyAction()==AiRagflowConfigSaveReqVO.KeyAction.KEEP && Boolean.TRUE.equals(row.getHasKey())) throw exception(RAGFLOW_CONFIG_INVALID);
        boolean proof=false;
        switch(req.getKeyAction()) {
            case REPLACE -> { if(!refs.replaceAllowed()) throw exception(RAGFLOW_CONFIG_LOCKED); proof=refs.locked(); }
            case CLEAR -> { if(refs.pending()) throw exception(RAGFLOW_CONFIG_LOCKED); }
            case KEEP -> { }
        }
        if(req.getStatus()==0) {
            settings.requireAllowedUrl(url);
            if(req.getKeyAction()==AiRagflowConfigSaveReqVO.KeyAction.KEEP) {
                if(row==null || !Boolean.TRUE.equals(row.getHasKey())) throw exception(RAGFLOW_CONFIG_INVALID);
                AiRagflowConfigDO runtime=mapper.runtime(tenant,row.getId());
                if(runtime==null || !Objects.equals(runtime.getRevision(), row.getRevision())) throw exception(RAGFLOW_CONFIG_CONFLICT);
                validateKey(runtime.getEncryptedApiKey());
            }
        }
        return new Plan(row==null?null:row.getId(),req.getRevision(),url,refs,proof);
    }
    private TransactionTemplate transaction() {
        TransactionTemplate tx=new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx;
    }
    @Override public void save(AiRagflowConfigSaveReqVO req) {
        // Do not let an ambient transaction keep locks across the ownership verification request.
        if(TransactionSynchronizationManager.isActualTransactionActive()) throw exception(RAGFLOW_CONFIG_CONFLICT);
        Long tenant=authorize(); validate(req); String url=normalizeUrl(req.getBaseUrl());
        try {
            Plan initial=transaction().execute(s->plan(tenant,req,url));
            if(initial==null) throw exception(RAGFLOW_CONFIG_CONFLICT);
            if(initial.proof()) {
                try {
                    RagflowConnection proposed=new RagflowConnection(tenant,initial.id(),initial.revision(),settings.requireAllowedUrl(url),VERSION,req.getApiKey(),req.getConnectTimeoutMs(),req.getReadTimeoutMs());
                    var matches=client.listDatasets(proposed,initial.references().datasetId(),1,1);
                    if(matches.rows().size()!=1) throw exception(RAGFLOW_OWNER_UNVERIFIED);
                    requireOwner(initial.references().owner(),initial.references().datasetId(),matches.rows().getFirst());
                } catch(RuntimeException ex) { throw exception(RAGFLOW_OWNER_UNVERIFIED); }
            }
            if(!Objects.equals(tenant,authorize())) throw exception(RESOURCE_ACCESS_DENIED);
            transaction().executeWithoutResult(s->{
                Plan current=plan(tenant,req,url);
                if(!initial.equals(current)) throw exception(RAGFLOW_CONFIG_CONFLICT);
                AiRagflowConfigDO values=new AiRagflowConfigDO(); values.setTenantId(tenant); values.setName(req.getName().strip());
                values.setBaseUrl(url); values.setApiVersion(VERSION); values.setWorkspaceLabel(req.getWorkspaceLabel());
                values.setConnectTimeoutMs(req.getConnectTimeoutMs()); values.setReadTimeoutMs(req.getReadTimeoutMs()); values.setStatus(req.getStatus());
                if(req.getKeyAction()==AiRagflowConfigSaveReqVO.KeyAction.REPLACE) values.setEncryptedApiKey(req.getApiKey());
                if(current.id()==null) {
                    values.setRevision(0L); if(mapper.insert(values)!=1) throw exception(RAGFLOW_CONFIG_CONFLICT);
                } else {
                    values.setRevision(current.revision()+1);
                    UpdateWrapper<AiRagflowConfigDO> update=new UpdateWrapper<AiRagflowConfigDO>().eq("tenant_id",tenant).eq("id",current.id()).eq("revision",current.revision());
                    if(req.getKeyAction()==AiRagflowConfigSaveReqVO.KeyAction.CLEAR) update.set("encrypted_api_key",null);
                    if(!current.references().locked()) update.set("remote_owner_id",null);
                    if(mapper.update(values,update)!=1) throw exception(RAGFLOW_CONFIG_CONFLICT);
                }
            });
        } catch(ServiceException ex) { throw ex; }
        catch(org.springframework.dao.DuplicateKeyException | org.springframework.dao.ConcurrencyFailureException ex) { throw exception(RAGFLOW_CONFIG_CONFLICT); }
        catch(RuntimeException ex) { throw exception(RAGFLOW_CONFIG_INVALID); }
    }
    private static void requireOwner(String owner,String expected,RagflowDatasetDTO dataset) {
        if(dataset==null || expected==null || !expected.matches("[A-Za-z0-9_-]{1,128}") || !expected.equals(dataset.id())
                || !"me".equals(dataset.permission()) || dataset.tenantId()==null || !dataset.tenantId().matches("[A-Za-z0-9_-]{1,128}")
                || owner!=null && !owner.equals(dataset.tenantId())) throw exception(RAGFLOW_OWNER_UNVERIFIED);
    }
    private static void requireRuntime(AiRagflowConfigDO row,Long tenant,Long id,Long revision) {
        if(row==null || id==null || revision==null || !Objects.equals(row.getId(),id)||!Objects.equals(row.getTenantId(),tenant)
                || !Objects.equals(row.getRevision(),revision)||!Objects.equals(row.getStatus(),0)||!VERSION.equals(row.getApiVersion())) throw exception(CONFIG_NOT_EXISTS);
    }
    @Override public RagflowConnection resolve(AiAccessContext ctx,Long configId,Long revision) {
        Long tenant=tenant(ctx);
        try {
            if(configId==null || revision==null) throw exception(CONFIG_NOT_EXISTS);
            AiRagflowConfigDO row=mapper.runtime(tenant,configId); requireRuntime(row,tenant,configId,revision);
            validateKey(row.getEncryptedApiKey()); validateTimeouts(row.getConnectTimeoutMs(),row.getReadTimeoutMs());
            return new RagflowConnection(tenant,configId,revision,settings.requireAllowedUrl(row.getBaseUrl()),VERSION,row.getEncryptedApiKey(),row.getConnectTimeoutMs(),row.getReadTimeoutMs());
        } catch(RuntimeException ex) { throw exception(CONFIG_NOT_EXISTS); }
    }
    private AiRagflowConfigDO lock(AiAccessContext ctx,Long configId,Long revision) {
        if(!TransactionSynchronizationManager.isActualTransactionActive()) throw exception(RAGFLOW_CONFIG_CONFLICT);
        Long tenant=tenant(ctx); AiRagflowConfigDO row=mapper.lockConfig(tenant); requireRuntime(row,tenant,configId,revision);
        if(!Boolean.TRUE.equals(row.getHasKey())) throw exception(CONFIG_NOT_EXISTS);
        settings.requireAllowedUrl(row.getBaseUrl()); return row;
    }
    @Override public void lockForReference(AiAccessContext ctx,Long configId,Long revision) { lock(ctx,configId,revision); }
    @Override public void bindOwner(AiAccessContext ctx,Long configId,Long revision,String expectedDatasetId,RagflowDatasetDTO dataset) {
        AiRagflowConfigDO row=lock(ctx,configId,revision); requireOwner(row.getRemoteOwnerId(),expectedDatasetId,dataset);
        if(row.getRemoteOwnerId()==null) {
            if(mapper.update(null,new UpdateWrapper<AiRagflowConfigDO>().eq("tenant_id",row.getTenantId()).eq("id",configId).eq("revision",revision)
                    .isNull("remote_owner_id").set("remote_owner_id",dataset.tenantId()))!=1) throw exception(RAGFLOW_CONFIG_CONFLICT);
        }
    }
}
