package com.streamsets.pipeline.stage.bigquery.destination;

import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryError;
import com.google.cloud.bigquery.BigQueryException;
import com.google.cloud.bigquery.InsertAllRequest;
import com.google.cloud.bigquery.InsertAllResponse;
import com.google.cloud.bigquery.TableId;
import com.google.common.base.Joiner;
import com.google.common.base.Throwables;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.util.concurrent.UncheckedExecutionException;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.stage.bigquery.lib.BigQueryDelegate;
import com.streamsets.pipeline.stage.bigquery.lib.BigQueryUtils;
import com.streamsets.pipeline.stage.bigquery.lib.Errors;
import com.streamsets.pipeline.stage.bigquery.lib.Groups;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BigQueryTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(BigQueryTarget.class);
   private static final Joiner COMMA_JOINER = Joiner.on(",");
   static final String YYYY_MM_DD = "yyyy-MM-dd";
   static final String HH_MM_SS_SSSSSS = "HH:mm:ss.SSSSSS";
   static final String YYYY_MM_DD_T_HH_MM_SS_SSSSSS = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS";
   private final SimpleDateFormat dateFormat;
   private final SimpleDateFormat timeFormat;
   private final SimpleDateFormat dateTimeFormat;
   private final BigQueryTargetConfig conf;
   private BigQuery bigQuery;
   private ELEval dataSetEval;
   private ELEval tableNameELEval;
   private ELEval rowIdELEval;
   private LoadingCache tableIdExistsCache;
   private ErrorRecordHandler errorRecordHandler;

   BigQueryTarget(BigQueryTargetConfig conf) {
      this.conf = conf;
      this.dateFormat = createSimpleDateFormat("yyyy-MM-dd");
      this.timeFormat = createSimpleDateFormat("HH:mm:ss.SSSSSS");
      this.dateTimeFormat = createSimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSSSS");
   }

   static SimpleDateFormat createSimpleDateFormat(String pattern) {
      SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
      simpleDateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
      return simpleDateFormat;
   }

   public List init() {
      List issues = super.init();
      this.conf.credentials.getCredentialsProvider(this.getContext(), issues).ifPresent((provider) -> {
         if (issues.isEmpty()) {
            try {
               Optional.ofNullable(provider.getCredentials()).ifPresent((credentials) -> {
                  this.bigQuery = BigQueryDelegate.getBigquery(credentials, this.conf.credentials.getProjectId());
               });
            } catch (IOException var4) {
               LOG.error(Errors.BIGQUERY_05.getMessage(), var4);
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.BIGQUERY_05, new Object[0]));
            }
         }

      });
      this.dataSetEval = ((Target.Context)this.getContext()).createELEval("datasetEL");
      this.tableNameELEval = ((Target.Context)this.getContext()).createELEval("tableNameEL");
      this.rowIdELEval = ((Target.Context)this.getContext()).createELEval("rowIdExpression");
      CacheBuilder tableIdExistsCacheBuilder = CacheBuilder.newBuilder();
      if (this.conf.maxCacheSize != -1) {
         tableIdExistsCacheBuilder.maximumSize((long)this.conf.maxCacheSize);
      }

      this.tableIdExistsCache = tableIdExistsCacheBuilder.build(new CacheLoader() {
         public Boolean load(TableId key) throws Exception {
            return BigQueryTarget.this.bigQuery.getTable(key, new BigQuery.TableOption[0]) != null;
         }
      });
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      if (issues.isEmpty()) {
         Map props = new HashMap();
         props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.DATABASE.getLabel());
         props.put(LineageEventKeyType.LEVEL_1.getLabel(), this.conf.datasetEL);
         props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
         props.put(LineageEventKeyType.LEVEL_3.getLabel(), this.conf.tableNameEL);
         BigQueryUtils.publishLineageEvent(LineageEventType.ENTITY_WRITTEN, this.getContext(), props, this.conf.credentials.getProjectId());
      }

      return issues;
   }

   public void write(Batch batch) throws StageException {
      Map tableIdToRecords = new LinkedHashMap();
      Map requestIndexToRecords = new LinkedHashMap();
      if (batch.getRecords().hasNext()) {
         ELVars elVars = ((Target.Context)this.getContext()).createELVars();
         batch.getRecords().forEachRemaining((record) -> {
            RecordEL.setRecordInContext(elVars, record);

            try {
               String datasetName = (String)this.dataSetEval.eval(elVars, this.conf.datasetEL, String.class);
               String tableName = (String)this.tableNameELEval.eval(elVars, this.conf.tableNameEL, String.class);
               TableId tableId = TableId.of(datasetName, tableName);
               if (!(Boolean)this.tableIdExistsCache.get(tableId)) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.BIGQUERY_17, new Object[]{datasetName, tableName, this.conf.credentials.getProjectId()}));
               } else {
                  List tableIdRecords = (List)tableIdToRecords.computeIfAbsent(tableId, (t) -> {
                     return new ArrayList();
                  });
                  tableIdRecords.add(record);
               }
            } catch (ELEvalException var8) {
               LOG.error("Error evaluating DataSet/TableName EL", var8);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.BIGQUERY_10, new Object[]{var8}));
            } catch (ExecutionException var9) {
               LOG.error("Error when checking exists for tableId, Reason : {}", var9.getMessage(), var9);
               Throwable rootCause = Throwables.getRootCause(var9);
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.BIGQUERY_13, new Object[]{rootCause}));
            } catch (BigQueryException | UncheckedExecutionException | IllegalArgumentException var10) {
               this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.BIGQUERY_18, new Object[]{var10.getMessage()}));
            }

         });
         tableIdToRecords.forEach((tableId, records) -> {
            AtomicLong index = new AtomicLong(0L);
            AtomicBoolean areThereRecordsToWrite = new AtomicBoolean(false);
            InsertAllRequest.Builder insertAllRequestBuilder = InsertAllRequest.newBuilder(tableId);
            records.forEach((recordx) -> {
               try {
                  String insertId = this.getInsertIdForRecord(elVars, recordx);
                  Map rowContent = this.convertToRowObjectFromRecord(recordx);
                  if (rowContent.isEmpty()) {
                     throw new OnRecordErrorException(recordx, Errors.BIGQUERY_14, new Object[0]);
                  }

                  insertAllRequestBuilder.addRow(insertId, rowContent);
                  areThereRecordsToWrite.set(true);
                  requestIndexToRecords.put(index.getAndIncrement(), recordx);
               } catch (OnRecordErrorException var9) {
                  LOG.error("Error when converting record {} to row, Reason : {} ", recordx.getHeader().getSourceId(), var9.getMessage());
                  this.errorRecordHandler.onError(var9);
               }

            });
            if (areThereRecordsToWrite.get()) {
               insertAllRequestBuilder.setIgnoreUnknownValues(this.conf.ignoreInvalidColumn);
               insertAllRequestBuilder.setSkipInvalidRows(false);
               InsertAllRequest request = insertAllRequestBuilder.build();
               if (!request.getRows().isEmpty()) {
                  try {
                     InsertAllResponse response = this.bigQuery.insertAll(request);
                     if (response.hasErrors()) {
                        response.getInsertErrors().forEach((requestIdx, errors) -> {
                           Record record = (Record)requestIndexToRecords.get(requestIdx);
                           String messages = COMMA_JOINER.join((Iterable)errors.stream().map(BigQueryError::getMessage).collect(Collectors.toList()));
                           String reasons = COMMA_JOINER.join((Iterable)errors.stream().map(BigQueryError::getReason).collect(Collectors.toList()));
                           LOG.error("Error when inserting record {}, Reasons : {}, Messages : {}", new Object[]{record.getHeader().getSourceId(), reasons, messages});
                           this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.BIGQUERY_11, new Object[]{reasons, messages}));
                        });
                     }
                  } catch (BigQueryException var13) {
                     BigQueryException e = var13;
                     LOG.error(Errors.BIGQUERY_13.getMessage(), var13);

                     for(long i = 0L; i < (long)request.getRows().size(); ++i) {
                        Record record = (Record)requestIndexToRecords.get(i);
                        this.errorRecordHandler.onError(new OnRecordErrorException(record, Errors.BIGQUERY_13, new Object[]{e}));
                     }
                  }
               }
            }

         });
      }

   }

   private String getInsertIdForRecord(ELVars elVars, Record record) throws OnRecordErrorException {
      String recordId = null;
      RecordEL.setRecordInContext(elVars, record);

      try {
         if (!StringUtils.isEmpty(this.conf.rowIdExpression)) {
            recordId = (String)this.rowIdELEval.eval(elVars, this.conf.rowIdExpression, String.class);
            if (StringUtils.isEmpty(recordId)) {
               throw new OnRecordErrorException(record, Errors.BIGQUERY_15, new Object[0]);
            }
         }

         return recordId;
      } catch (ELEvalException var5) {
         LOG.error("Error evaluating Row Expression EL", var5);
         throw new OnRecordErrorException(record, Errors.BIGQUERY_10, new Object[]{var5});
      }
   }

   private Map convertToRowObjectFromRecord(Record record) throws OnRecordErrorException {
      Field rootField = record.get();
      Map rowObject = new LinkedHashMap();
      if (rootField.getType().isOneOf(new Field.Type[]{Type.MAP, Type.LIST_MAP})) {
         Map fieldMap = rootField.getValueAsMap();
         Iterator var5 = fieldMap.entrySet().iterator();

         while(var5.hasNext()) {
            Map.Entry fieldEntry = (Map.Entry)var5.next();
            Field field = (Field)fieldEntry.getValue();
            if (field.getValue() != null) {
               try {
                  rowObject.put((String)fieldEntry.getKey(), this.getValueFromField("/" + (String)fieldEntry.getKey(), field));
               } catch (IllegalArgumentException var9) {
                  throw new OnRecordErrorException(record, Errors.BIGQUERY_13, new Object[]{var9.getMessage()});
               }
            }
         }

         return rowObject;
      } else {
         throw new OnRecordErrorException(record, Errors.BIGQUERY_16, new Object[0]);
      }
   }

   private Object getValueFromField(String fieldPath, Field field) {
      LOG.trace("Visiting Field Path '{}' of type '{}'", fieldPath, field.getType());
      switch (field.getType()) {
         case LIST:
            List listField = field.getValueAsList();
            Stream var10000 = IntStream.range(0, listField.size()).boxed();
            Function var10001 = Function.identity();
            Objects.requireNonNull(listField);
            Map fields = (Map)var10000.collect(Collectors.toMap(var10001, listField::get));
            fields = (Map)fields.entrySet().stream().filter((e) -> {
               return ((Field)e.getValue()).getValue() != null;
            }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            return fields.entrySet().stream().map((e) -> {
               return this.getValueFromField(fieldPath + "[" + e.getKey() + "]", (Field)e.getValue());
            }).collect(Collectors.toList());
         case MAP:
         case LIST_MAP:
            return field.getValueAsMap().entrySet().stream().filter((me) -> {
               return ((Field)me.getValue()).getValue() != null;
            }).collect(Collectors.toMap(Map.Entry::getKey, (e) -> {
               return this.getValueFromField(fieldPath + "/" + (String)e.getKey(), (Field)e.getValue());
            }));
         case DATE:
            return this.dateFormat.format(field.getValueAsDate());
         case TIME:
            return this.timeFormat.format(field.getValueAsTime());
         case DATETIME:
            return this.dateTimeFormat.format(field.getValueAsDatetime());
         case BYTE_ARRAY:
            return Base64.getEncoder().encodeToString(field.getValueAsByteArray());
         case BYTE:
         case CHAR:
         case FILE_REF:
            throw new IllegalArgumentException(Utils.format(Errors.BIGQUERY_12.getMessage(), new Object[]{fieldPath, field.getType()}));
         default:
            return field.getValue();
      }
   }
}
