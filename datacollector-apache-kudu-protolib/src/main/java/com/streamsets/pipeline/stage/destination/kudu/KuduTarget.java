package com.streamsets.pipeline.stage.destination.kudu;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Multimap;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.cache.CacheCleaner;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.operation.ChangeLogFormat;
import com.streamsets.pipeline.lib.operation.FieldPathConverter;
import com.streamsets.pipeline.lib.operation.MongoDBOpLogFieldConverter;
import com.streamsets.pipeline.lib.operation.MySQLBinLogFieldConverter;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.kudu.Errors;
import com.streamsets.pipeline.stage.lib.kudu.KuduAccessor;
import com.streamsets.pipeline.stage.lib.kudu.KuduFieldMappingConfig;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.kudu.ColumnSchema;
import org.apache.kudu.Schema;
import org.apache.kudu.Type;
import org.apache.kudu.client.KuduClient;
import org.apache.kudu.client.KuduException;
import org.apache.kudu.client.KuduSession;
import org.apache.kudu.client.KuduTable;
import org.apache.kudu.client.Operation;
import org.apache.kudu.client.OperationResponse;
import org.apache.kudu.client.PartialRow;
import org.apache.kudu.client.RowError;
import org.apache.kudu.client.SessionConfiguration.FlushMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KuduTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(KuduTarget.class);
   private static final Map TYPE_MAP;
   private static final String EL_PREFIX = "${";
   private static final String KUDU_MASTER = "kuduMaster";
   private static final String KUDU_SESSION = "kuduSession";
   private static final String CONSISTENCY_MODE = "consistencyMode";
   private static final String TABLE_NAME_TEMPLATE = "tableNameTemplate";
   private static final String FIELD_MAPPING_CONFIGS = "fieldMappingConfigs";
   @VisibleForTesting
   protected KuduAccessor accessor;
   private final String tableNameTemplate;
   private final KuduConfigBean configBean;
   private final List fieldMappingConfigs;
   private final int tableCacheSize = 500;
   private final LoadingCache kuduTables;
   private final LoadingCache recordConverters;
   private final CacheCleaner cacheCleaner;
   private final CacheCleaner recordBuilderCacheCleaner;
   private ErrorRecordHandler errorRecordHandler;
   private ELVars tableNameVars;
   private ELEval tableNameEval;
   private KuduClient kuduClient;
   private KuduSession kuduSession;
   private KuduOperationType defaultOperation;
   private Set accessedTables;
   private long CACHE_EXPIRATION_PERIOD = 60L;

   public KuduTarget(KuduConfigBean configBean) {
      this.configBean = configBean;
      this.accessor = new KuduAccessor(configBean.connection);
      this.tableNameTemplate = Strings.nullToEmpty(configBean.tableNameTemplate).trim();
      this.fieldMappingConfigs = configBean.fieldMappingConfigs == null ? Collections.emptyList() : configBean.fieldMappingConfigs;
      this.defaultOperation = configBean.defaultOperation;
      CacheBuilder cacheBuilder = CacheBuilder.newBuilder().maximumSize(500L).expireAfterAccess(this.CACHE_EXPIRATION_PERIOD, TimeUnit.MINUTES);
      if (LOG.isDebugEnabled()) {
         try {
            Method m = CacheBuilder.class.getMethod("recordStats");
            if (m != null) {
               m.invoke(cacheBuilder);
            }
         } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException var4) {
         }
      }

      this.kuduTables = cacheBuilder.build(new CacheLoader() {
         public KuduTable load(String tableName) throws KuduException {
            return KuduTarget.this.kuduClient.openTable(tableName);
         }
      });
      this.cacheCleaner = new CacheCleaner(this.kuduTables, "KuduTarget", 600000L);
      this.recordConverters = cacheBuilder.build(new CacheLoader() {
         public KuduRecordConverter load(KuduTable table) throws KuduException {
            return KuduTarget.this.createKuduRecordConverter(table);
         }
      });
      this.recordBuilderCacheCleaner = new CacheCleaner(this.recordConverters, "KuduTarget KuduRecordConverter", 600000L);
   }

   protected List init() {
      List issues = super.init();
      this.tableNameVars = ((Target.Context)this.getContext()).createELVars();
      this.tableNameEval = ((Target.Context)this.getContext()).createELEval("tableNameTemplate");
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.validateServerSideConfig(issues);
      this.accessedTables = new HashSet();
      return issues;
   }

   private void validateServerSideConfig(List issues) {
      if (this.tableNameTemplate.isEmpty()) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KUDU.name(), "kuduConfigBean.tableNameTemplate", Errors.KUDU_02, new Object[0]));
      }

      issues.addAll(this.accessor.verify(this.getContext()));
      if (issues.isEmpty()) {
         this.kuduClient = this.accessor.getKuduClient();
         this.kuduSession = this.accessor.newSession();
         this.kuduSession.setMutationBufferSpace(this.configBean.mutationBufferSpace);
         this.kuduSession.setFlushMode(FlushMode.MANUAL_FLUSH);
      }

      if (this.tableNameTemplate.contains("${")) {
         ELUtils.validateExpression(this.tableNameTemplate, this.getContext(), Groups.KUDU.getLabel(), "tableNameTemplate", Errors.KUDU_12, issues);
      } else {
         KuduTable table = null;
         if (issues.isEmpty()) {
            try {
               if (!this.kuduClient.tableExists(this.tableNameTemplate)) {
                  issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KUDU.name(), "kuduConfigBean.tableNameTemplate", Errors.KUDU_01, new Object[]{this.tableNameTemplate}));
               } else {
                  table = (KuduTable)this.kuduTables.get(this.tableNameTemplate);
               }
            } catch (KuduException | ExecutionException var4) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KUDU.name(), "kuduConfigBean.kuduMaster", Errors.KUDU_00, new Object[]{this.configBean.connection.kuduMaster}));
            }
         }

         if (issues.isEmpty()) {
            this.createKuduRecordConverter(issues, table);
         }
      }

   }

   private KuduRecordConverter createKuduRecordConverter(KuduTable table) {
      return this.createKuduRecordConverter(null, table);
   }

   private KuduRecordConverter createKuduRecordConverter(List issues, KuduTable table) {
      Map columnsToFieldTypes = new HashMap();
      Map fieldsToColumns = new HashMap();
      Schema schema = table.getSchema();
      Iterator var6 = schema.getColumns().iterator();

      Field.Type type;
      while(var6.hasNext()) {
         ColumnSchema columnSchema = (ColumnSchema)var6.next();
         type = (Field.Type)TYPE_MAP.get(columnSchema.getType());
         if (type == null) {
            LOG.warn(Errors.KUDU_10.getMessage(), columnSchema.getName(), columnSchema.getType());
         } else {
            columnsToFieldTypes.put(columnSchema.getName(), type);
            fieldsToColumns.put("/" + columnSchema.getName(), columnSchema.getName());
         }
      }

      var6 = this.fieldMappingConfigs.iterator();

      while(var6.hasNext()) {
         KuduFieldMappingConfig fieldMappingConfig = (KuduFieldMappingConfig)var6.next();
         type = (Field.Type)columnsToFieldTypes.get(fieldMappingConfig.columnName);
         if (type == null) {
            LOG.error(Errors.KUDU_05.getMessage(), fieldMappingConfig.columnName);
            if (issues != null) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.KUDU.name(), "kuduConfigBean.fieldMappingConfigs", Errors.KUDU_05, new Object[]{fieldMappingConfig.columnName}));
            }
         } else {
            fieldsToColumns.remove("/" + fieldMappingConfig.columnName);
            fieldsToColumns.put(fieldMappingConfig.field, fieldMappingConfig.columnName);
         }
      }

      FieldPathConverter converter = null;
      if (this.configBean.changeLogFormat == ChangeLogFormat.MongoDBOpLog) {
         converter = new MongoDBOpLogFieldConverter();
      } else if (this.configBean.changeLogFormat == ChangeLogFormat.MySQLBinLog) {
         converter = new MySQLBinLogFieldConverter();
      }

      return new KuduRecordConverter(columnsToFieldTypes, fieldsToColumns, schema, (FieldPathConverter)converter);
   }

   public void write(Batch batch) throws StageException {
      try {
         if (!batch.getRecords().hasNext()) {
            this.cacheCleaner.periodicCleanUp();
            this.recordBuilderCacheCleaner.periodicCleanUp();
         }

         this.writeBatch(batch);
      } catch (Exception var3) {
         throw throwStageException(var3);
      }
   }

   private static StageException throwStageException(Exception e) {
      if (e instanceof RuntimeException) {
         Throwable cause = e.getCause();
         if (cause != null) {
            return new StageException(Errors.KUDU_03, new Object[]{cause, cause});
         }
      } else if (e instanceof StageException) {
         return (StageException)e;
      }

      return new StageException(Errors.KUDU_03, new Object[]{e, e});
   }

   private void writeBatch(Batch batch) throws StageException {
      Multimap partitions = ELUtils.partitionBatchByExpression(this.tableNameEval, this.tableNameVars, this.tableNameTemplate, batch);
      KuduSession session = (KuduSession)Preconditions.checkNotNull(this.kuduSession, "kuduSession");
      Iterator var4 = partitions.keySet().iterator();

      while(true) {
         String tableName;
         HashMap keyToRecordMap;
         Iterator it;
         KuduTable table;
         KuduRecordConverter recordConverter;
         ExecutionException record;
         while(true) {
            if (!var4.hasNext()) {
               return;
            }

            tableName = (String)var4.next();
            if (tableName != null && !tableName.isEmpty() && !this.accessedTables.contains(tableName)) {
               this.accessedTables.add(tableName);
               this.sendLineageEvent(tableName);
            }

            keyToRecordMap = new HashMap();
            it = partitions.get(tableName).iterator();

            try {
               table = (KuduTable)this.kuduTables.get(tableName);
               recordConverter = (KuduRecordConverter)this.recordConverters.get(table);
               break;
            } catch (ExecutionException var19) {
               record = var19;

               while(it.hasNext()) {
                  this.errorRecordHandler.onError(new OnRecordErrorException((Record)it.next(), Errors.KUDU_03, new Object[]{record.getMessage(), record}));
               }
            }
         }

         while(it.hasNext()) {
            record = null;

            try {
               Record record = (Record)it.next();
               Operation operation = null;
               int opCode = -1;
               String op = record.getHeader().getAttribute("sdc.operation.type");
               if (op != null && !op.isEmpty()) {
                  try {
                     opCode = KuduOperationType.convertToIntCode(op);
                     operation = this.getOperation(table, opCode);
                  } catch (UnsupportedOperationException | NumberFormatException var18) {
                     switch (this.configBean.unsupportedAction) {
                        case DISCARD:
                           LOG.debug("Discarding record with unsupported operation {}", op);
                           break;
                        case SEND_TO_ERROR:
                           this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KUDU_13, new Object[]{var18.getMessage()}));
                           break;
                        case USE_DEFAULT:
                           opCode = this.defaultOperation.code;
                           operation = this.getOperation(table, opCode);
                           break;
                        default:
                           this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KUDU_14, new Object[]{var18.getMessage(), var18}));
                     }
                  }
               } else {
                  opCode = this.defaultOperation.code;
                  operation = this.getOperation(table, opCode);
               }

               if (operation != null) {
                  PartialRow row = operation.getRow();
                  recordConverter.convert(record, row, opCode);
                  LOG.trace("Parameters in query: OpCode:{}, {}", opCode, operation.getRow().toString());

                  try {
                     keyToRecordMap.put(operation.getRow().stringifyRowKey(), record);
                     session.apply(operation);
                  } catch (IllegalStateException var17) {
                     LOG.error(Errors.KUDU_03.getMessage(), var17.toString(), var17);
                     this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KUDU_03, new Object[]{var17.getMessage(), var17}));
                  }
               }
            } catch (OnRecordErrorException var20) {
               this.errorRecordHandler.onError(var20);
            } catch (KuduException var21) {
               LOG.error(Errors.KUDU_03.getMessage(), var21.toString(), var21);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.KUDU_03, new Object[]{var21.getMessage(), var21}));
            }
         }

         try {
            List rowErrors = Collections.emptyList();
            List responses = session.flush();
            if (responses != null) {
               rowErrors = OperationResponse.collectErrors(responses);
            }

            Iterator var27 = rowErrors.iterator();

            RowError error;
            while(var27.hasNext()) {
               error = (RowError)var27.next();
               LOG.warn(Errors.KUDU_03.getMessage(), error.toString());
            }

            var27 = rowErrors.iterator();

            while(var27.hasNext()) {
               error = (RowError)var27.next();
               Operation operation = error.getOperation();
               String rowKey = operation.getRow().stringifyRowKey();
               Record errorRecord = (Record)keyToRecordMap.get(rowKey);
               if (error.getErrorStatus().isAlreadyPresent()) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(errorRecord, Errors.KUDU_08, new Object[]{rowKey}));
               } else {
                  if (!error.getErrorStatus().isNotFound()) {
                     throw new StageException(Errors.KUDU_03, new Object[]{error.toString()});
                  }

                  this.errorRecordHandler.onError(new OnRecordErrorException(errorRecord, Errors.KUDU_15, new Object[]{rowKey, tableName}));
               }
            }
         } catch (KuduException var22) {
            LOG.error(Errors.KUDU_03.getMessage(), var22.toString(), var22);
            throw new StageException(Errors.KUDU_03, new Object[]{var22.getMessage(), var22});
         }
      }
   }

   protected Operation getOperation(KuduTable table, int op) throws UnsupportedOperationException {
      Operation operation = null;
      switch (op) {
         case 1:
            operation = table.newInsert();
            break;
         case 2:
            operation = table.newDelete();
            break;
         case 3:
            operation = table.newUpdate();
            break;
         case 4:
            operation = table.newUpsert();
            break;
         default:
            LOG.error("Operation {} not supported", op);
            throw new UnsupportedOperationException(String.format("Unsupported Operation: %s", op));
      }

      return (Operation)operation;
   }

   public void destroy() {
      this.close();
      this.kuduTables.invalidateAll();
      super.destroy();
   }

   public void close() {
      this.accessor.close();
      if (this.kuduSession != null && !this.kuduSession.isClosed()) {
         try {
            this.kuduSession.flush();
            this.kuduSession.close();
         } catch (KuduException var7) {
            LOG.error("Unexpected exception closing Kudu session", var7);
         }
      }

      if (this.kuduClient != null) {
         try {
            this.kuduClient.close();
         } catch (IllegalStateException var8) {
            LOG.warn("Kudu client was already closed", var8);
         } catch (Exception var9) {
            if (var9.getCause() == null || !(var9.getCause() instanceof IllegalStateException)) {
               LOG.error("Unexpected exception closing Kudu client", var9);
               throw new RuntimeException("Unexpected exception closing Kudu client", var9);
            }

            LOG.warn("Unexpected exception closing Kudu client", var9);
            LOG.warn("Kudu client was already closed", var9.getCause());
         } finally {
            this.kuduClient = null;
         }
      }

      super.destroy();
   }

   private void sendLineageEvent(String tableName) {
      LineageEvent event = ((Target.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_WRITTEN);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.KUDU.name());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, tableName);
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.configBean.connection.kuduMaster);
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.TABLE.getLabel());
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), "kudu");
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), "kudu");
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), this.tableNameTemplate);
      event.setProperties(props);
      ((Target.Context)this.getContext()).publishLineageEvent(event);
   }

   static {
      ImmutableMap.Builder builder = ImmutableMap.builder().put(Type.INT8, com.streamsets.pipeline.api.Field.Type.BYTE).put(Type.INT16, com.streamsets.pipeline.api.Field.Type.SHORT).put(Type.INT32, com.streamsets.pipeline.api.Field.Type.INTEGER).put(Type.INT64, com.streamsets.pipeline.api.Field.Type.LONG).put(Type.FLOAT, com.streamsets.pipeline.api.Field.Type.FLOAT).put(Type.DOUBLE, com.streamsets.pipeline.api.Field.Type.DOUBLE).put(Type.BINARY, com.streamsets.pipeline.api.Field.Type.BYTE_ARRAY).put(Type.STRING, com.streamsets.pipeline.api.Field.Type.STRING).put(Type.BOOL, com.streamsets.pipeline.api.Field.Type.BOOLEAN).put(Type.UNIXTIME_MICROS, com.streamsets.pipeline.api.Field.Type.LONG);

      try {
         builder.put(Type.valueOf("DECIMAL"), com.streamsets.pipeline.api.Field.Type.DECIMAL);
      } catch (IllegalArgumentException var2) {
      }

      TYPE_MAP = builder.build();
   }
}
