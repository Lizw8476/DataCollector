package com.streamsets.pipeline.stage.processor.lookup;

import com.google.common.base.Strings;
import com.google.common.base.Throwables;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.LinkedListMultimap;
import com.google.common.collect.ListMultimap;
import com.sforce.async.AsyncApiException;
import com.sforce.async.BulkConnection;
import com.sforce.soap.partner.PartnerConnection;
import com.sforce.soap.partner.fault.ApiFault;
import com.sforce.soap.partner.fault.InvalidFieldFault;
import com.sforce.soap.partner.fault.InvalidIdFault;
import com.sforce.soap.partner.sobject.SObject;
import com.sforce.ws.ConnectionException;
import com.sforce.ws.ConnectorConfig;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.salesforce.BulkRecordCreator;
import com.streamsets.pipeline.lib.salesforce.DataType;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceConfigBean;
import com.streamsets.pipeline.lib.salesforce.ForceLookupConfigBean;
import com.streamsets.pipeline.lib.salesforce.ForceRecordCreator;
import com.streamsets.pipeline.lib.salesforce.ForceSDCFieldMapping;
import com.streamsets.pipeline.lib.salesforce.ForceSessionConsumer;
import com.streamsets.pipeline.lib.salesforce.ForceSessionRenewer;
import com.streamsets.pipeline.lib.salesforce.ForceStage;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import com.streamsets.pipeline.lib.salesforce.LookupMode;
import com.streamsets.pipeline.lib.salesforce.SoapRecordCreator;
import com.streamsets.pipeline.lib.salesforce.SobjectRecordCreator;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.processor.kv.EvictionPolicyType;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForceLookupProcessor extends SingleLaneRecordProcessor implements ForceStage, ForceSessionConsumer {
   private static final int MAX_OBJECT_IDS = 2000;
   private static final Logger LOG = LoggerFactory.getLogger(ForceLookupProcessor.class);
   private final ForceLookupConfigBean conf;
   private static final String CONF_PREFIX = "conf";
   private Map columnsToFields = new HashMap();
   private Map columnsToDefaults = new HashMap();
   Map columnsToTypes = new HashMap();
   private Cache cache;
   private AtomicBoolean destroyed = new AtomicBoolean(false);
   PartnerConnection partnerConnection;
   private BulkConnection bulkConnection;
   private ErrorRecordHandler errorRecordHandler;
   private ELEval queryEval;
   private CacheCleaner cacheCleaner;
   private SobjectRecordCreator recordCreator;

   public ForceLookupProcessor(ForceLookupConfigBean conf) {
      this.conf = conf;
   }

   public BulkConnection getBulkConnection() {
      return this.bulkConnection;
   }

   public ForceRecordCreator getRecordCreator() {
      return this.recordCreator;
   }

   public ForceLookupConfigBean getConfig() {
      return this.conf;
   }

   protected List init() {
      List issues = super.init();
      Optional var10000 = Optional.ofNullable(this.conf.init(this.getContext(), "conf"));
      Objects.requireNonNull(issues);
      var10000.ifPresent(issues::addAll);
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.queryEval = ((Processor.Context)this.getContext()).createELEval("soqlQuery");
      String var6 = this.conf.connection.apiVersion;
      Objects.requireNonNull(this.conf.connection);
      if (!var6.matches("\\d+\\.?\\d+\\.?\\d+")) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.stage.origin.salesforce.Groups.FORCE.name(), "forceConfig.apiVersion", Errors.FORCE_51, new Object[0]));
      }

      if (issues.isEmpty()) {
         try {
            ConnectorConfig partnerConfig = ForceUtils.createPartnerConfig(this.conf, new ForceSessionRenewer(this));
            this.partnerConnection = new PartnerConnection(partnerConfig);
            if (this.conf.connection.mutualAuth.useMutualAuth) {
               ForceUtils.setupMutualAuth(partnerConfig, this.conf.connection.mutualAuth);
            }

            if (this.conf.useBulkAPI) {
               this.bulkConnection = ForceUtils.getBulkConnection(partnerConfig, this.conf);
            }
         } catch (StageException | URISyntaxException | AsyncApiException | ConnectionException var4) {
            LOG.error("Error connecting: ", var4);
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.stage.origin.salesforce.Groups.FORCE.name(), "connectorConfig", Errors.FORCE_00, new Object[]{ForceUtils.getExceptionCode(var4) + ", " + ForceUtils.getExceptionMessage(var4)}));
         }
      }

      Iterator var5 = this.conf.fieldMappings.iterator();

      while(var5.hasNext()) {
         ForceSDCFieldMapping mapping = (ForceSDCFieldMapping)var5.next();
         LOG.debug("Mapping Salesforce field {} to SDC field {}", mapping.salesforceField, mapping.sdcField);
         this.columnsToFields.put(mapping.salesforceField.toLowerCase(), mapping.sdcField);
         if (!StringUtils.isEmpty(mapping.defaultValue) && mapping.dataType == DataType.USE_SALESFORCE_TYPE) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(com.streamsets.pipeline.stage.origin.salesforce.Groups.FORCE.name(), "fieldMappings", Errors.FORCE_18, new Object[]{mapping.salesforceField}));
         }

         this.columnsToDefaults.put(mapping.salesforceField.toLowerCase(), mapping.defaultValue);
         this.columnsToTypes.put(mapping.salesforceField.toLowerCase(), mapping.dataType);
      }

      if (issues.isEmpty()) {
         this.cache = this.buildCache();
         this.cacheCleaner = new CacheCleaner(this.cache, "ForceLookupProcessor", 600000L);
         if (this.conf.lookupMode == LookupMode.RETRIEVE) {
            this.recordCreator = new SoapRecordCreator(this.getContext(), this.conf, this.conf.sObjectType.toLowerCase());
         }
      }

      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      long start = System.currentTimeMillis();
      if (this.conf.lookupMode == LookupMode.QUERY) {
         this.processQuery(batch, batchMaker);
      } else {
         this.processRetrieve(batch, batchMaker);
      }

      LOG.debug("Salesforce lookup batch took {} milliseconds in {} mode", System.currentTimeMillis() - start, this.conf.lookupMode.getLabel());
   }

   private void processRetrieve(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Iterator it = batch.getRecords();
      if (!it.hasNext()) {
         this.emptyBatch(batchMaker);
      } else {
         this.recordCreator.buildMetadataCacheFromFieldList(this.partnerConnection, this.conf.retrieveFields);
         ListMultimap recordsToRetrieve = LinkedListMultimap.create();

         while(it.hasNext()) {
            Record record = (Record)it.next();
            Field idField = record.get(this.conf.idField);
            String id = idField != null ? idField.getValueAsString() : null;
            if (Strings.isNullOrEmpty(id)) {
               switch (this.conf.missingValuesBehavior) {
                  case SEND_TO_ERROR:
                     LOG.error(Errors.FORCE_35.getMessage());
                     this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.FORCE_35, new Object[0]));
                     break;
                  case PASS_RECORD_ON:
                     ForceUtils.setFieldsInRecordFromPath(record, this.getDefaultFields(), this.columnsToFields);
                     break;
                  default:
                     throw new IllegalStateException("Unknown missing value behavior: " + this.conf.missingValuesBehavior);
               }
            } else {
               Optional entry = (Optional)this.cache.getIfPresent(id);
               if (entry != null && entry.isPresent()) {
                  ForceUtils.setFieldsInRecordFromPath(record, (Map)((List)entry.get()).get(0), this.columnsToFields);
               } else {
                  recordsToRetrieve.put(id, record);
               }
            }
         }

         Set badRecords = new HashSet();
         if (!recordsToRetrieve.isEmpty()) {
            String fieldList = "*".equals(this.conf.retrieveFields.trim()) ? this.recordCreator.expandWildcard() : this.conf.retrieveFields;
            String[] idArray = (String[])recordsToRetrieve.keySet().toArray(new String[0]);

            int end;
            for(int start = 0; start < idArray.length; start = end) {
               end = start + Math.min(2000, idArray.length - start);
               String[] ids = (String[])Arrays.copyOfRange(idArray, start, end);

               try {
                  SObject[] sObjects = this.partnerConnection.retrieve(fieldList, this.conf.sObjectType, ids);

                  label125:
                  for(int i = 0; i < sObjects.length; ++i) {
                     SObject sObject = sObjects[i];
                     if (sObject == null) {
                        Iterator var15;
                        Record record;
                        switch (this.conf.missingValuesBehavior) {
                           case SEND_TO_ERROR:
                              LOG.error(Errors.FORCE_45.getMessage(), ids[i]);
                              List errorRecords = recordsToRetrieve.get(ids[i]);
                              var15 = errorRecords.iterator();

                              while(var15.hasNext()) {
                                 record = (Record)var15.next();
                                 this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.FORCE_45, new Object[]{ids[i]}));
                              }

                              badRecords.addAll(errorRecords);
                              break;
                           case PASS_RECORD_ON:
                              var15 = recordsToRetrieve.get(ids[i]).iterator();

                              while(true) {
                                 if (!var15.hasNext()) {
                                    continue label125;
                                 }

                                 record = (Record)var15.next();
                                 ForceUtils.setFieldsInRecordFromPath(record, this.getDefaultFields(), this.columnsToFields);
                              }
                           default:
                              throw new IllegalStateException("Unknown missing value behavior: " + this.conf.missingValuesBehavior);
                        }
                     } else {
                        String id = sObject.getId();
                        Map fieldMap = ((SoapRecordCreator)this.recordCreator).addFields(sObject, this.columnsToTypes);
                        Iterator var30 = recordsToRetrieve.get(id).iterator();

                        while(var30.hasNext()) {
                           Record record = (Record)var30.next();
                           ForceUtils.setFieldsInRecordFromPath(record, fieldMap, this.columnsToFields);
                        }

                        this.cache.put(id, Optional.of(ImmutableList.of(fieldMap)));
                     }
                  }
               } catch (InvalidIdFault var18) {
                  String badId = var18.getExceptionMessage().split(" ")[2];
                  LOG.error("Bad Salesforce ID: {}", badId);
                  switch (((Processor.Context)this.getContext()).getOnErrorRecord()) {
                     case DISCARD:
                        this.addRecordsToSet(ids, recordsToRetrieve, badRecords);
                        break;
                     case TO_ERROR:
                        sendChunkToError(ids, recordsToRetrieve, (ToErrorContext)this.getContext(), var18);
                        this.addRecordsToSet(ids, recordsToRetrieve, badRecords);
                        break;
                     case STOP_PIPELINE:
                        Record badRecord = (Record)recordsToRetrieve.get(badId).get(0);
                        throw new OnRecordErrorException(badRecord, Errors.FORCE_29, new Object[]{badId, var18});
                     default:
                        throw new IllegalStateException(Utils.format("It should never happen. OnError '{}'", new Object[]{((Processor.Context)this.getContext()).getOnErrorRecord(), var18}));
                  }
               } catch (InvalidFieldFault var19) {
                  switch (((Processor.Context)this.getContext()).getOnErrorRecord()) {
                     case DISCARD:
                        this.addRecordsToSet(ids, recordsToRetrieve, badRecords);
                        break;
                     case TO_ERROR:
                        sendChunkToError(ids, recordsToRetrieve, (ToErrorContext)this.getContext(), var19);
                        this.addRecordsToSet(ids, recordsToRetrieve, badRecords);
                        break;
                     case STOP_PIPELINE:
                        throw new StageException(Errors.FORCE_30, new Object[]{var19.getExceptionMessage(), var19});
                     default:
                        throw new IllegalStateException(Utils.format("It should never happen. OnError '{}'", new Object[]{((Processor.Context)this.getContext()).getOnErrorRecord(), var19}));
                  }
               } catch (ConnectionException var20) {
                  throw new StageException(Errors.FORCE_28, new Object[]{ForceUtils.getExceptionMessage(var20), var20});
               }
            }
         }

         it = batch.getRecords();

         while(it.hasNext()) {
            Record record = (Record)it.next();
            if (!badRecords.contains(record)) {
               batchMaker.addRecord(record);
            }
         }

      }
   }

   private void addRecordsToSet(String[] ids, ListMultimap recordMultimap, Set recordSet) {
      String[] var4 = ids;
      int var5 = ids.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String id = var4[var6];
         recordSet.addAll(recordMultimap.get(id));
      }

   }

   private static void sendChunkToError(String[] ids, ListMultimap recordsToRetrieve, ToErrorContext context, ApiFault e) {
      String[] var4 = ids;
      int var5 = ids.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String id = var4[var6];
         Iterator var8 = recordsToRetrieve.get(id).iterator();

         while(var8.hasNext()) {
            Record record = (Record)var8.next();
            context.toError(record, e);
         }
      }

   }

   Map getDefaultFields() throws OnRecordErrorException {
      Map fieldMap = new HashMap();
      Iterator var2 = this.columnsToFields.keySet().iterator();

      while(var2.hasNext()) {
         String key = (String)var2.next();
         String val = (String)this.columnsToDefaults.get(key);

         try {
            if (this.columnsToTypes.get(key) != DataType.USE_SALESFORCE_TYPE) {
               Field field = Field.create(Type.valueOf(((DataType)this.columnsToTypes.get(key)).getLabel()), val);
               fieldMap.put(key, field);
            }
         } catch (IllegalArgumentException var6) {
            throw new OnRecordErrorException(Errors.FORCE_20, new Object[]{key, val, var6});
         }
      }

      return fieldMap;
   }

   private void processQuery(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      if (batch.getRecords().hasNext()) {
         if (this.recordCreator != null) {
            this.recordCreator.clearMetadataCache();
         }
      } else {
         this.cacheCleaner.periodicCleanUp();
      }

      super.process(batch, batchMaker);
   }

   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      try {
         ELVars elVars = ((Processor.Context)this.getContext()).createELVars();
         RecordEL.setRecordInContext(elVars, record);
         TimeNowEL.setTimeNowInContext(elVars, new Date());
         String preparedQuery = this.prepareQuery((String)this.queryEval.eval(elVars, this.conf.soqlQuery, String.class));
         LOG.debug("Prepared query is {}", preparedQuery);
         Optional entry = (Optional)((LoadingCache)this.cache).get(preparedQuery);
         LOG.debug("entry {}", entry.isPresent() ? entry.get() : null);
         if (!entry.isPresent()) {
            switch (this.conf.missingValuesBehavior) {
               case SEND_TO_ERROR:
                  LOG.error(Errors.FORCE_15.getMessage(), preparedQuery);
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.FORCE_15, new Object[]{preparedQuery}));
                  break;
               case PASS_RECORD_ON:
                  batchMaker.addRecord(record);
                  break;
               default:
                  throw new IllegalStateException("Unknown missing value behavior: " + this.conf.missingValuesBehavior);
            }
         } else {
            List values = (List)entry.get();
            switch (this.conf.multipleValuesBehavior) {
               case FIRST_ONLY:
                  ForceUtils.setFieldsInRecordFromPath(record, (Map)values.get(0), this.columnsToFields);
                  batchMaker.addRecord(record);
                  break;
               case SPLIT_INTO_MULTIPLE_RECORDS:
                  int i = 0;
                  Iterator var14 = values.iterator();

                  while(var14.hasNext()) {
                     Map lookupItem = (Map)var14.next();
                     Record newRecord = ((Processor.Context)this.getContext()).cloneRecord(record, String.valueOf(i++));
                     ForceUtils.setFieldsInRecordFromPath(newRecord, lookupItem, this.columnsToFields);
                     batchMaker.addRecord(newRecord);
                  }

                  return;
               case ALL_AS_LIST:
                  Map valuesMap = new HashMap();
                  Iterator var9 = values.iterator();

                  while(var9.hasNext()) {
                     Map lookupItem = (Map)var9.next();
                     lookupItem.forEach((k, v) -> {
                        if (valuesMap.get(k) == null) {
                           List lookupValue = new ArrayList();
                           valuesMap.put(k, lookupValue);
                        }

                        ((List)valuesMap.get(k)).add(v);
                     });
                  }

                  Map valueMap = new HashMap();
                  valuesMap.forEach((k, v) -> {
                     valueMap.put(k, Field.create(v));
                  });
                  ForceUtils.setFieldsInRecordFromPath(record, valueMap, this.columnsToFields);
                  batchMaker.addRecord(record);
                  break;
               default:
                  throw new IllegalStateException("Unknown multiple value behavior: " + this.conf.multipleValuesBehavior);
            }
         }
      } catch (ELEvalException var11) {
         LOG.error(Errors.FORCE_16.getMessage(), this.conf.soqlQuery, var11);
         throw new OnRecordErrorException(record, Errors.FORCE_16, new Object[]{this.conf.soqlQuery});
      } catch (ExecutionException var12) {
         Throwables.propagateIfPossible(var12.getCause(), StageException.class);
         throw new IllegalStateException(var12);
      } catch (OnRecordErrorException var13) {
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var13.getErrorCode(), var13.getParams()));
      }

   }

   private SobjectRecordCreator buildRecordCreator(String sobjectType) {
      return (SobjectRecordCreator)(this.conf.useBulkAPI ? new BulkRecordCreator(this.getContext(), this.conf, sobjectType) : new SoapRecordCreator(this.getContext(), this.conf, sobjectType));
   }

   private String prepareQuery(String preparedQuery) throws StageException {
      String sobjectType = ForceUtils.getSobjectTypeFromQuery(preparedQuery);
      if (this.recordCreator == null || !sobjectType.equals(this.recordCreator.getSobjectType())) {
         this.recordCreator = this.buildRecordCreator(sobjectType);
      }

      if (this.recordCreator.queryHasWildcard(preparedQuery)) {
         if (!this.recordCreator.metadataCacheExists()) {
            this.recordCreator.buildMetadataCache(this.partnerConnection);
         }

         preparedQuery = this.recordCreator.expandWildcard(preparedQuery);
      } else if (!this.recordCreator.metadataCacheExists()) {
         this.recordCreator.buildMetadataCacheFromQuery(this.partnerConnection, preparedQuery);
      }

      return preparedQuery;
   }

   private Cache buildCache() {
      CacheBuilder cacheBuilder = CacheBuilder.newBuilder();
      if (!this.conf.cacheConfig.enabled) {
         return (Cache)(this.conf.lookupMode == LookupMode.QUERY ? cacheBuilder.build((CacheLoader)(this.conf.useBulkAPI ? new ForceLookupBulkLoader(this) : new ForceLookupSoapLoader(this))) : cacheBuilder.maximumSize(0L).build());
      } else {
         if (this.conf.cacheConfig.maxSize == -1L) {
            this.conf.cacheConfig.maxSize = Long.MAX_VALUE;
         }

         if (LOG.isDebugEnabled()) {
            cacheBuilder.recordStats();
         }

         if (this.conf.cacheConfig.evictionPolicyType == EvictionPolicyType.EXPIRE_AFTER_ACCESS) {
            cacheBuilder.maximumSize(this.conf.cacheConfig.maxSize).expireAfterAccess(this.conf.cacheConfig.expirationTime, this.conf.cacheConfig.timeUnit);
         } else {
            if (this.conf.cacheConfig.evictionPolicyType != EvictionPolicyType.EXPIRE_AFTER_WRITE) {
               throw new IllegalArgumentException(Utils.format("Unrecognized EvictionPolicyType: '{}'", new Object[]{this.conf.cacheConfig.evictionPolicyType}));
            }

            cacheBuilder.maximumSize(this.conf.cacheConfig.maxSize).expireAfterWrite(this.conf.cacheConfig.expirationTime, this.conf.cacheConfig.timeUnit);
         }

         return (Cache)(this.conf.lookupMode == LookupMode.QUERY ? cacheBuilder.build((CacheLoader)(this.conf.useBulkAPI ? new ForceLookupBulkLoader(this) : new ForceLookupSoapLoader(this))) : cacheBuilder.build());
      }
   }

   public boolean isDestroyed() {
      return this.destroyed.get();
   }

   public void destroy() {
      this.destroyed.set(true);
      super.destroy();
   }

   public void setPartnerConnection(PartnerConnection partnerConnection) {
      this.partnerConnection = partnerConnection;
   }

   public ForceConfigBean getForceConfig() {
      return this.conf;
   }
}
