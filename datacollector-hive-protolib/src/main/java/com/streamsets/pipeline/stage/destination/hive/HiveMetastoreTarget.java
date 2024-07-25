package com.streamsets.pipeline.stage.destination.hive;

import com.google.common.base.Joiner;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import com.streamsets.pipeline.stage.lib.hive.HiveMetastoreUtil;
import com.streamsets.pipeline.stage.lib.hive.HiveQueryExecutor;
import com.streamsets.pipeline.stage.lib.hive.cache.HMSCache;
import com.streamsets.pipeline.stage.lib.hive.cache.HMSCacheType;
import com.streamsets.pipeline.stage.lib.hive.cache.PartitionInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.cache.TBLPropertiesInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.cache.TypeInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import com.streamsets.pipeline.stage.processor.hive.HMPDataFormat;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HiveMetastoreTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(HiveMetastoreTarget.class.getCanonicalName());
   private static final String CONF = "conf";
   private static final String STORED_AS_AVRO = "storedAsAvro";
   private static final String EXTERNAL = "External";
   private static final Joiner JOINER = Joiner.on(".");
   private static final String KEY_LOCKS = "table-locks";
   private final HMSTargetConfigBean conf;
   private HiveQueryExecutor queryExecutor;
   private ErrorRecordHandler defaultErrorRecordHandler;
   private HMSCache hmsCache;
   private LoadingCache tableLocks;

   public HiveMetastoreTarget(HMSTargetConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.defaultErrorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.conf.init(this.getContext(), "conf", issues);
      if (issues.isEmpty()) {
         try {
            this.queryExecutor = new HiveQueryExecutor(this.conf.hiveConfigBean, this.getContext());
            this.hmsCache = HMSCache.newCacheBuilder().addCacheTypeSupport((Collection)Arrays.asList(HMSCacheType.TBLPROPERTIES_INFO, HMSCacheType.TYPE_INFO, HMSCacheType.PARTITION_VALUE_INFO)).maxCacheSize(this.conf.hiveConfigBean.maxCacheSize).build();
         } catch (StageException var6) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), JOINER.join("conf", "hiveConfigBean.connection.hiveJDBCUrl", new Object[0]), Errors.HIVE_01, new Object[]{var6.getMessage()}));
         }

         Map runnerSharedMap = ((Target.Context)this.getContext()).getStageRunnerSharedMap();
         synchronized(runnerSharedMap) {
            this.tableLocks = (LoadingCache)runnerSharedMap.computeIfAbsent("table-locks", (key) -> {
               return CacheBuilder.newBuilder().expireAfterAccess(15L, TimeUnit.MINUTES).build(new CacheLoader() {
                  public Lock load(String key) throws Exception {
                     return new ReentrantLock();
                  }
               });
            });
         }
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Iterator recordIterator = batch.getRecords();

      while(recordIterator.hasNext()) {
         Record metadataRecord = (Record)recordIterator.next();
         Lock tableLock = null;

         try {
            HiveMetastoreUtil.validateMetadataRecordForRecordTypeAndVersion(metadataRecord);
            String tableName = HiveMetastoreUtil.getTableName(metadataRecord);
            String databaseName = HiveMetastoreUtil.getDatabaseName(metadataRecord);
            String qualifiedTableName = HiveMetastoreUtil.getQualifiedTableName(databaseName, tableName);
            String location = HiveMetastoreUtil.getLocation(metadataRecord);
            Map resolvedHeaders = new LinkedHashMap();
            if (!this.conf.isHeadersEmpty()) {
               resolvedHeaders = this.conf.getResolvedHeaders(this.getContext(), metadataRecord);
            }

            tableLock = (Lock)this.tableLocks.get(qualifiedTableName);
            tableLock.lock();
            TBLPropertiesInfoCacheSupport.TBLPropertiesInfo tblPropertiesInfo = (TBLPropertiesInfoCacheSupport.TBLPropertiesInfo)HiveMetastoreUtil.getCacheInfo(this.hmsCache, HMSCacheType.TBLPROPERTIES_INFO, qualifiedTableName, this.queryExecutor);
            String dataFormat = HiveMetastoreUtil.getDataFormat(metadataRecord);
            HMPDataFormat hmpDataFormat = null;

            try {
               hmpDataFormat = HMPDataFormat.valueOf(dataFormat);
            } catch (Exception var19) {
               throw new HiveStageCheckedException(Errors.HIVE_37, new Object[]{dataFormat});
            }

            if (tblPropertiesInfo != null) {
               HiveMetastoreUtil.validateTblPropertiesInfo(hmpDataFormat, tblPropertiesInfo, qualifiedTableName);
               if (hmpDataFormat == HMPDataFormat.AVRO && tblPropertiesInfo.isStoredAsAvro() != this.conf.storedAsAvro) {
                  LOG.warn(Utils.format(Errors.HIVE_23.getMessage(), new Object[]{"storedAsAvro", this.conf.storedAsAvro, tblPropertiesInfo.isStoredAsAvro()}));
               }
            }

            if (HiveMetastoreUtil.isSchemaChangeRecord(metadataRecord)) {
               this.handleSchemaChange(metadataRecord, location, databaseName, tableName, this.queryExecutor, tblPropertiesInfo, hmpDataFormat, (Map)resolvedHeaders);
            } else {
               boolean customLocation = HiveMetastoreUtil.getCustomLocation(metadataRecord);
               this.handlePartitionAddition(metadataRecord, qualifiedTableName, location, customLocation, this.queryExecutor, (Map)resolvedHeaders);
            }
         } catch (HiveStageCheckedException var20) {
            LOG.error("Error processing record: ", var20);
            this.defaultErrorRecordHandler.onError(new OnRecordErrorException(metadataRecord, var20.getErrorCode(), var20.getParams()));
         } catch (ExecutionException var21) {
            LOG.error("Can't retrieve lock for table: ", var21);
            this.defaultErrorRecordHandler.onError(new OnRecordErrorException(metadataRecord, Errors.HIVE_01, new Object[]{var21.toString()}));
         } finally {
            if (tableLock != null) {
               tableLock.unlock();
            }

         }
      }

   }

   public void destroy() {
      this.conf.destroy();
      super.destroy();
   }

   private void handleSchemaChange(Record metadataRecord, String location, String databaseName, String tableName, HiveQueryExecutor hiveQueryExecutor, TBLPropertiesInfoCacheSupport.TBLPropertiesInfo tblPropertiesInfo, HMPDataFormat dataFormat, Map headers) throws StageException {
      String qualifiedTableName = HiveMetastoreUtil.getQualifiedTableName(databaseName, tableName);
      HMSCacheType cacheType = HMSCacheType.TYPE_INFO;
      TypeInfoCacheSupport.TypeInfo cachedColumnTypeInfo = (TypeInfoCacheSupport.TypeInfo)HiveMetastoreUtil.getCacheInfo(this.hmsCache, cacheType, qualifiedTableName, hiveQueryExecutor);
      LinkedHashMap newColumnTypeInfo = HiveMetastoreUtil.getColumnNameType(metadataRecord);
      LinkedHashMap partitionTypeInfo = HiveMetastoreUtil.getPartitionNameType(metadataRecord);
      boolean isInternal = HiveMetastoreUtil.getInternalField(metadataRecord);
      String schemaPath = null;
      if (tblPropertiesInfo != null && tblPropertiesInfo.isExternal() == isInternal) {
         throw new HiveStageCheckedException(Errors.HIVE_23, new Object[]{"External", !isInternal, tblPropertiesInfo.isExternal()});
      } else {
         if (cachedColumnTypeInfo == null) {
            if (!this.conf.storedAsAvro) {
               schemaPath = this.storeSchemaOnHDFS(metadataRecord, HiveMetastoreUtil.getAvroSchema(metadataRecord), location, databaseName, tableName, qualifiedTableName, headers);
            }

            hiveQueryExecutor.executeCreateTableQuery(qualifiedTableName, location, newColumnTypeInfo, partitionTypeInfo, this.conf.storedAsAvro, schemaPath, isInternal, dataFormat);
            this.hmsCache.put(cacheType, qualifiedTableName, new TypeInfoCacheSupport.TypeInfo(newColumnTypeInfo, partitionTypeInfo));
            EventRecord event = HiveMetastoreEvents.NEW_TABLE.create((Target.Context)this.getContext()).with("table", qualifiedTableName).withStringMap("columns", Collections.unmodifiableMap(newColumnTypeInfo)).withStringMap("partitions", Collections.unmodifiableMap(partitionTypeInfo)).create();
            if (!this.conf.isHeadersEmpty()) {
               Iterator var17 = headers.entrySet().iterator();

               while(var17.hasNext()) {
                  Map.Entry entry = (Map.Entry)var17.next();
                  event.getHeader().setAttribute((String)entry.getKey(), (String)entry.getValue());
               }
            }

            ((Target.Context)this.getContext()).toEvent(event);
         } else {
            LinkedHashMap columnDiff = cachedColumnTypeInfo.getDiff(newColumnTypeInfo);
            if (!columnDiff.isEmpty()) {
               if (!this.conf.storedAsAvro) {
                  Map mergedTypeInfo = new LinkedHashMap(cachedColumnTypeInfo.getColumnTypeInfo());
                  mergedTypeInfo.putAll(columnDiff);
                  schemaPath = this.storeSchemaOnHDFS(metadataRecord, HiveMetastoreUtil.generateAvroSchema(mergedTypeInfo, qualifiedTableName), location, databaseName, tableName, qualifiedTableName, headers);
                  hiveQueryExecutor.executeAlterTableSetTblPropertiesQuery(qualifiedTableName, schemaPath);
               } else {
                  hiveQueryExecutor.executeAlterTableAddColumnsQuery(qualifiedTableName, columnDiff);
               }

               cachedColumnTypeInfo.updateState(columnDiff);
               EventRecord event = HiveMetastoreEvents.NEW_COLUMNS.create((Target.Context)this.getContext()).with("table", qualifiedTableName).withStringMap("columns", Collections.unmodifiableMap(columnDiff)).create();
               if (!this.conf.isHeadersEmpty()) {
                  Iterator var23 = headers.entrySet().iterator();

                  while(var23.hasNext()) {
                     Map.Entry entry = (Map.Entry)var23.next();
                     event.getHeader().setAttribute((String)entry.getKey(), (String)entry.getValue());
                  }
               }

               ((Target.Context)this.getContext()).toEvent(event);
            }
         }

      }
   }

   private String storeSchemaOnHDFS(Record metadataRecord, String avroSchema, String location, String databaseName, String tableName, String qualifiedTableName, Map headers) throws StageException {
      String schemaPath = HiveMetastoreUtil.serializeSchemaToHDFS(this.conf.getHDFSUgi(), this.conf.getFileSystem(), location, this.conf.getSchemaFolderLocation(this.getContext(), metadataRecord), databaseName, tableName, avroSchema);
      EventRecord event = HiveMetastoreEvents.AVRO_SCHEMA_STORED.create((Target.Context)this.getContext()).with("table", qualifiedTableName).with("avro_schema", avroSchema).with("schema_location", schemaPath).create();
      if (!this.conf.isHeadersEmpty()) {
         Iterator var10 = headers.entrySet().iterator();

         while(var10.hasNext()) {
            Map.Entry entry = (Map.Entry)var10.next();
            event.getHeader().setAttribute((String)entry.getKey(), (String)entry.getValue());
         }
      }

      ((Target.Context)this.getContext()).toEvent(event);
      return schemaPath;
   }

   private void handlePartitionAddition(Record metadataRecord, String qualifiedTableName, String location, boolean customLocation, HiveQueryExecutor hiveQueryExecutor, Map headers) throws StageException {
      TypeInfoCacheSupport.TypeInfo cachedTypeInfo = (TypeInfoCacheSupport.TypeInfo)this.hmsCache.getOrLoad(HMSCacheType.TYPE_INFO, qualifiedTableName, hiveQueryExecutor);
      if (cachedTypeInfo == null) {
         throw new StageException(Errors.HIVE_25, new Object[]{qualifiedTableName});
      } else if (cachedTypeInfo.getPartitionTypeInfo().isEmpty()) {
         throw new HiveStageCheckedException(Errors.HIVE_27, new Object[]{qualifiedTableName});
      } else {
         HMSCacheType hmsCacheType = HMSCacheType.PARTITION_VALUE_INFO;
         PartitionInfoCacheSupport.PartitionInfo cachedPartitionInfo = (PartitionInfoCacheSupport.PartitionInfo)HiveMetastoreUtil.getCacheInfo(this.hmsCache, hmsCacheType, qualifiedTableName, hiveQueryExecutor);
         LinkedHashMap partitionValMap = HiveMetastoreUtil.getPartitionNameValue(metadataRecord);
         PartitionInfoCacheSupport.PartitionValues partitionValues = new PartitionInfoCacheSupport.PartitionValues(partitionValMap);
         HiveMetastoreUtil.validatePartitionInformation(cachedTypeInfo, partitionValMap, qualifiedTableName);
         Map partitionInfoDiff = new HashMap();
         partitionInfoDiff.put(partitionValues, location);
         Map partitionInfoDiff = cachedPartitionInfo != null ? cachedPartitionInfo.getDiff((Map)partitionInfoDiff) : partitionInfoDiff;
         if (!((Map)partitionInfoDiff).isEmpty()) {
            hiveQueryExecutor.executeAlterTableAddPartitionQuery(qualifiedTableName, partitionValMap, cachedTypeInfo.getPartitionTypeInfo(), customLocation ? location : null);
            if (cachedPartitionInfo != null) {
               cachedPartitionInfo.updateState((Map)partitionInfoDiff);
            } else {
               this.hmsCache.put(hmsCacheType, qualifiedTableName, new PartitionInfoCacheSupport.PartitionInfo((Map)partitionInfoDiff, this.queryExecutor, qualifiedTableName));
            }

            EventRecord event = HiveMetastoreEvents.NEW_PARTITION.create((Target.Context)this.getContext()).with("table", qualifiedTableName).withStringMap("partition", Collections.unmodifiableMap(partitionValMap)).create();
            if (!this.conf.isHeadersEmpty()) {
               Iterator var14 = headers.entrySet().iterator();

               while(var14.hasNext()) {
                  Map.Entry entry = (Map.Entry)var14.next();
                  event.getHeader().setAttribute((String)entry.getKey(), (String)entry.getValue());
               }
            }

            ((Target.Context)this.getContext()).toEvent(event);
         }

      }
   }
}
