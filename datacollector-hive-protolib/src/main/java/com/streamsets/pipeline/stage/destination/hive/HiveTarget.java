package com.streamsets.pipeline.stage.destination.hive;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.cache.RemovalListener;
import com.google.common.cache.RemovalNotification;
import com.streamsets.datacollector.security.HadoopSecurityUtil;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactoryBuilder;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.hive.Errors;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.UndeclaredThrowableException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.security.PrivilegedExceptionAction;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.hive.conf.HiveConf;
import org.apache.hadoop.hive.metastore.HiveMetaStoreClient;
import org.apache.hadoop.hive.metastore.api.FieldSchema;
import org.apache.hadoop.hive.metastore.api.MetaException;
import org.apache.hadoop.hive.metastore.api.Table;
import org.apache.hadoop.hive.metastore.api.UnknownDBException;
import org.apache.hadoop.hive.metastore.api.UnknownTableException;
import org.apache.hadoop.security.UserGroupInformation;
import org.apache.hadoop.util.StringUtils;
import org.apache.hive.hcatalog.streaming.HiveEndPoint;
import org.apache.hive.hcatalog.streaming.RecordWriter;
import org.apache.hive.hcatalog.streaming.StreamingConnection;
import org.apache.hive.hcatalog.streaming.StreamingException;
import org.apache.hive.hcatalog.streaming.StrictJsonWriter;
import org.apache.hive.hcatalog.streaming.TransactionBatch;
import org.apache.thrift.TException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HiveTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(HiveTarget.class);
   private static final String SDC_FIELD_SEP = "/";
   private static final String HIVE_METASTORE_URI = "hive.metastore.uris";
   private final String hiveThriftUrl;
   private final String schema;
   private final String tableName;
   private final String hiveConfDir;
   private final boolean autoCreatePartitions;
   private final int txnBatchSize;
   private final int bufferLimit;
   private final List columnMappings;
   private final Map additionalHiveProperties;
   private Map columnsToFields;
   private Map partitionsToFields;
   private HiveConf hiveConf;
   private UserGroupInformation loginUgi;
   private ErrorRecordHandler errorRecordHandler;
   private DataGeneratorFactory dataGeneratorFactory;
   private LoadingCache hiveConnectionPool;
   private LoadingCache recordWriterPool;
   private CacheCleaner hiveConnectionCacheCleaner;
   private CacheCleaner recordWriterCacheCleaner;

   public HiveTarget(String hiveThriftUrl, String schema, String tableName, String hiveConfDir, List columnMappings, boolean autoCreatePartitions, int txnBatchSize, int bufferLimitKb, Map additionalHiveProperties) {
      this.hiveThriftUrl = hiveThriftUrl;
      this.schema = schema;
      this.tableName = tableName;
      this.hiveConfDir = hiveConfDir;
      this.columnMappings = columnMappings;
      this.autoCreatePartitions = autoCreatePartitions;
      this.txnBatchSize = txnBatchSize;
      this.additionalHiveProperties = additionalHiveProperties;
      this.bufferLimit = 1000 * bufferLimitKb;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.partitionsToFields = new HashMap();
      this.columnsToFields = new HashMap();
      this.hiveConf = new HiveConf();
      if (null != this.hiveConfDir && !this.hiveConfDir.isEmpty()) {
         this.initHiveConfDir(issues);
      } else if (this.hiveThriftUrl == null || this.hiveThriftUrl.isEmpty()) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveThriftUrl", Errors.HIVE_13, new Object[0]));
      }

      if (this.hiveThriftUrl != null && !this.hiveThriftUrl.isEmpty()) {
         this.hiveConf.set("hive.metastore.uris", this.hiveThriftUrl);
      }

      if (!this.validateHiveThriftUrl(issues)) {
         return issues;
      } else {
         Iterator var2 = this.additionalHiveProperties.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry entry = (Map.Entry)var2.next();
            this.hiveConf.set((String)entry.getKey(), (String)entry.getValue());
         }

         this.captureLoginUGI(issues);
         this.initHiveMetaStoreClient(issues);
         this.applyCustomMappings(issues);
         this.dataGeneratorFactory = this.createDataGeneratorFactory();
         this.hiveConnectionPool = CacheBuilder.newBuilder().maximumSize(10L).expireAfterAccess(10L, TimeUnit.MINUTES).removalListener(new HiveConnectionRemovalListener()).build(new HiveConnectionLoader());
         this.hiveConnectionCacheCleaner = new CacheCleaner(this.hiveConnectionPool, "HiveTarget connection pool", 600000L);
         this.recordWriterPool = CacheBuilder.newBuilder().maximumSize(10L).expireAfterAccess(10L, TimeUnit.MINUTES).build(new HiveRecordWriterLoader());
         this.recordWriterCacheCleaner = new CacheCleaner(this.recordWriterPool, "HiveTarget record writer pool", 600000L);
         LineageEvent event = ((Target.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_WRITTEN);
         if (this.hiveThriftUrl != null && !this.hiveThriftUrl.isEmpty()) {
            event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.hiveThriftUrl);
         } else {
            event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.hiveConfDir);
         }

         event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.HIVE.name());
         event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.schema + " " + this.tableName);
         ((Target.Context)this.getContext()).publishLineageEvent(event);
         LOG.debug("Total issues: {}", issues.size());
         return issues;
      }
   }

   private void applyCustomMappings(List issues) {
      if (this.validColumnMappings(issues)) {
         Iterator var2 = this.columnMappings.iterator();

         while(var2.hasNext()) {
            FieldMappingConfig mapping = (FieldMappingConfig)var2.next();
            LOG.debug("Custom mapping field {} to column {}", mapping.field, mapping.columnName);
            if (this.columnsToFields.containsKey(mapping.columnName)) {
               LOG.debug("Mapping field {} to column {}", mapping.field, mapping.columnName);
               this.columnsToFields.put(mapping.columnName, mapping.field);
            } else if (this.partitionsToFields.containsKey(mapping.columnName)) {
               LOG.debug("Mapping field {} to partition {}", mapping.field, mapping.columnName);
               this.partitionsToFields.put(mapping.columnName, mapping.field);
            }
         }
      }

   }

   private void captureLoginUGI(List issues) {
      try {
         this.loginUgi = HadoopSecurityUtil.getLoginUser(this.hiveConf);
      } catch (Exception var3) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), null, Errors.HIVE_11, new Object[]{var3.getMessage()}));
      }

   }

   private void initHiveMetaStoreClient(List issues) {
      try {
         issues.addAll((Collection)this.loginUgi.doAs(new PrivilegedExceptionAction() {
            public List run() {
               List issues = new ArrayList();
               HiveMetaStoreClient client = null;

               try {
                  client = new HiveMetaStoreClient(HiveTarget.this.hiveConf);
                  List columnNames = client.getFields(HiveTarget.this.schema, HiveTarget.this.tableName);
                  Iterator var4 = columnNames.iterator();

                  while(var4.hasNext()) {
                     FieldSchema field = (FieldSchema)var4.next();
                     HiveTarget.this.columnsToFields.put(field.getName(), "/" + field.getName());
                  }

                  Table table = client.getTable(HiveTarget.this.schema, HiveTarget.this.tableName);
                  List partitionKeys = table.getPartitionKeys();
                  Iterator var6 = partitionKeys.iterator();

                  while(var6.hasNext()) {
                     FieldSchema fieldx = (FieldSchema)var6.next();
                     HiveTarget.this.partitionsToFields.put(fieldx.getName(), "/" + fieldx.getName());
                  }
               } catch (UnknownDBException var14) {
                  issues.add(((Target.Context)HiveTarget.this.getContext()).createConfigIssue(Groups.HIVE.name(), "schema", Errors.HIVE_02, new Object[]{HiveTarget.this.schema}));
               } catch (UnknownTableException var15) {
                  issues.add(((Target.Context)HiveTarget.this.getContext()).createConfigIssue(Groups.HIVE.name(), "table", Errors.HIVE_03, new Object[]{HiveTarget.this.schema, HiveTarget.this.tableName}));
               } catch (MetaException var16) {
                  issues.add(((Target.Context)HiveTarget.this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveUrl", Errors.HIVE_05, new Object[]{var16.getMessage()}));
               } catch (TException var17) {
                  issues.add(((Target.Context)HiveTarget.this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveUrl", Errors.HIVE_04, new Object[]{var17.getMessage()}));
               } finally {
                  if (null != client) {
                     client.close();
                  }

               }

               return issues;
            }
         }));
      } catch (IOException | InterruptedException | Error var3) {
         LOG.error("Received unknown error in validation: {}", var3.toString(), var3);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "", Errors.HIVE_01, new Object[]{var3.toString()}));
      } catch (UndeclaredThrowableException var4) {
         LOG.error("Received unknown error in validation: {}", var4.toString(), var4);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "", Errors.HIVE_01, new Object[]{var4.getUndeclaredThrowable().toString()}));
      }

   }

   private void initHiveConfDir(List issues) {
      File hiveConfDir = new File(this.hiveConfDir);
      if (!hiveConfDir.isAbsolute()) {
         hiveConfDir = (new File(((Target.Context)this.getContext()).getResourcesDirectory(), this.hiveConfDir)).getAbsoluteFile();
      }

      if (hiveConfDir.exists()) {
         File coreSite = new File(hiveConfDir.getAbsolutePath(), "core-site.xml");
         File hiveSite = new File(hiveConfDir.getAbsolutePath(), "hive-site.xml");
         File hdfsSite = new File(hiveConfDir.getAbsolutePath(), "hdfs-site.xml");
         if (!coreSite.exists()) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveConfDir", Errors.HIVE_06, new Object[]{coreSite.getName(), this.hiveConfDir}));
         } else {
            this.hiveConf.addResource(new Path(coreSite.getAbsolutePath()));
         }

         if (!hdfsSite.exists()) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveConfDir", Errors.HIVE_06, new Object[]{hdfsSite.getName(), this.hiveConfDir}));
         } else {
            this.hiveConf.addResource(new Path(hdfsSite.getAbsolutePath()));
         }

         if (!hiveSite.exists()) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveConfDir", Errors.HIVE_06, new Object[]{hiveSite.getName(), this.hiveConfDir}));
         } else {
            this.hiveConf.addResource(new Path(hiveSite.getAbsolutePath()));
         }
      } else {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveConfDir", Errors.HIVE_07, new Object[]{this.hiveConfDir}));
      }

   }

   private boolean validateHiveThriftUrl(List issues) {
      String[] uriStrings = this.hiveConf.get("hive.metastore.uris").split(",");
      String[] var3 = uriStrings;
      int var4 = uriStrings.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         String uriString = var3[var5];

         try {
            URI uri = new URI(uriString);
            if (uri.getHost() == null || uri.getPort() == -1) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveUrl", Errors.HIVE_14, new Object[]{uriString}));
               return false;
            }
         } catch (URISyntaxException var8) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveUrl", Errors.HIVE_14, new Object[]{uriString}));
            return false;
         }
      }

      return true;
   }

   private boolean validColumnMappings(List issues) {
      boolean isValid = true;
      Set columns = new HashSet(issues.size());
      Iterator var4 = this.columnMappings.iterator();

      while(var4.hasNext()) {
         FieldMappingConfig mapping = (FieldMappingConfig)var4.next();
         if (!columns.add(mapping.columnName)) {
            isValid = false;
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "columnMappings", Errors.HIVE_00, new Object[]{mapping.columnName}));
         }
      }

      return isValid;
   }

   public void destroy() {
      if (this.hiveConnectionPool != null) {
         Iterator var1 = this.hiveConnectionPool.asMap().entrySet().iterator();

         while(var1.hasNext()) {
            Map.Entry entry = (Map.Entry)var1.next();
            ((StreamingConnection)entry.getValue()).close();
         }
      }

      super.destroy();
   }

   private TransactionBatch getBatch(int batchSize, HiveEndPoint endPoint) throws InterruptedException, StreamingException, ExecutionException {
      return ((StreamingConnection)this.hiveConnectionPool.get(endPoint)).fetchTransactionBatch(batchSize, (RecordWriter)this.recordWriterPool.get(endPoint));
   }

   private DataGeneratorFactory createDataGeneratorFactory() {
      DataGeneratorFactoryBuilder builder = new DataGeneratorFactoryBuilder(this.getContext(), DataFormat.JSON.getGeneratorFormat());
      return (DataGeneratorFactory)((DataGeneratorFactoryBuilder)((DataGeneratorFactoryBuilder)builder.setCharset(StandardCharsets.UTF_8)).setMode(Mode.MULTIPLE_OBJECTS)).build();
   }

   public void write(Batch batch) throws StageException {
      Map transactionBatches = new HashMap();
      Iterator it = batch.getRecords();
      if (!it.hasNext()) {
         this.hiveConnectionCacheCleaner.periodicCleanUp();
         this.recordWriterCacheCleaner.periodicCleanUp();
      }

      while(true) {
         while(it.hasNext()) {
            Record record = (Record)it.next();
            List missingPartitions = this.getMissingRequiredFields(record, this.partitionsToFields);
            if (missingPartitions.size() == 0) {
               try {
                  HiveEndPoint endPoint = this.getEndPointForRecord(record);
                  TransactionBatch hiveBatch = (TransactionBatch)transactionBatches.get(endPoint);
                  if (null == hiveBatch || 0 == hiveBatch.remainingTransactions()) {
                     hiveBatch = this.getBatch(this.txnBatchSize, endPoint);
                     transactionBatches.put(endPoint, hiveBatch);
                  }

                  hiveBatch.beginNextTransaction();
                  ByteArrayOutputStream bytes = new ByteArrayOutputStream(this.bufferLimit);
                  DataGenerator generator = this.dataGeneratorFactory.getGenerator(bytes);
                  this.applyCustomMappings(record);
                  Iterator var10 = this.partitionsToFields.values().iterator();

                  while(var10.hasNext()) {
                     String fieldPath = (String)var10.next();
                     record.delete(fieldPath);
                  }

                  generator.write(record);
                  generator.close();
                  hiveBatch.write(bytes.toByteArray());
                  hiveBatch.commit();
               } catch (StreamingException | IOException | InterruptedException var13) {
                  LOG.error("Error processing batch: {}", var13.toString(), var13);
                  throw new StageException(Errors.HIVE_01, new Object[]{var13.toString(), var13});
               } catch (ExecutionException var14) {
                  LOG.error("Error processing batch: {}", var14.getCause().toString(), var14);
                  throw new StageException(Errors.HIVE_01, new Object[]{var14.getCause().toString(), var14});
               } catch (OnRecordErrorException var15) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, var15.getErrorCode(), var15.getParams()));
               }
            } else if (missingPartitions.size() != 0) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.HIVE_08, new Object[]{StringUtils.join(",", missingPartitions)}));
            }
         }

         Iterator var16 = transactionBatches.values().iterator();

         while(var16.hasNext()) {
            TransactionBatch transactionBatch = (TransactionBatch)var16.next();

            try {
               transactionBatch.close();
            } catch (StreamingException | InterruptedException var12) {
               LOG.error("Failed to close transaction batch: {}", var12.toString(), var12);
            }
         }

         return;
      }
   }

   private void applyCustomMappings(Record record) {
      Iterator var2 = this.columnsToFields.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry entry = (Map.Entry)var2.next();
         if (!((String)entry.getValue()).equals("/" + (String)entry.getKey()) && record.has((String)entry.getValue())) {
            record.set("/" + (String)entry.getKey(), record.get((String)entry.getValue()));
            record.delete((String)entry.getValue());
         }
      }

   }

   private List getMissingRequiredFields(Record record, Map mappings) {
      List missingFields = new ArrayList(mappings.size());
      Iterator var4 = mappings.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry mapping = (Map.Entry)var4.next();
         if (!record.has((String)mapping.getValue())) {
            missingFields.add((String)mapping.getValue());
         }
      }

      return missingFields;
   }

   private HiveEndPoint getEndPointForRecord(Record record) throws OnRecordErrorException {
      List partitions = new ArrayList(this.partitionsToFields.size());
      Iterator var3 = this.partitionsToFields.values().iterator();

      while(var3.hasNext()) {
         String partitionField = (String)var3.next();
         if (record.has(partitionField)) {
            partitions.add(record.get(partitionField).getValueAsString());
         }
      }

      try {
         HiveEndPoint endPoint = new HiveEndPoint(this.hiveThriftUrl, this.schema, this.tableName, partitions);
         return endPoint;
      } catch (IllegalArgumentException var5) {
         throw new OnRecordErrorException(Errors.HIVE_12, new Object[]{var5.toString(), var5});
      }
   }

   static class HiveConnectionRemovalListener implements RemovalListener {
      public void onRemoval(RemovalNotification notification) {
         HiveTarget.LOG.debug("Evicting StreamingConnection from pool: {}", notification);
         StreamingConnection connection = (StreamingConnection)notification.getValue();
         if (null != connection) {
            connection.close();
         }

      }
   }

   class HiveConnectionLoader extends CacheLoader<HiveEndPoint, StreamingConnection> {
      public StreamingConnection load(HiveEndPoint endPoint) throws StageException {
         try {
            StreamingConnection connection = endPoint.newConnection(HiveTarget.this.autoCreatePartitions, HiveTarget.this.hiveConf, HiveTarget.this.loginUgi);
            return connection;
         } catch (InterruptedException | StreamingException var4) {
            throw new StageException(Errors.HIVE_09, new Object[]{var4.toString(), var4});
         }
      }
   }

   class HiveRecordWriterLoader extends CacheLoader<HiveEndPoint, RecordWriter> {
      public RecordWriter load(HiveEndPoint endPoint) throws Exception {
         return new StrictJsonWriter(endPoint, HiveTarget.this.hiveConf);
      }
   }
}
