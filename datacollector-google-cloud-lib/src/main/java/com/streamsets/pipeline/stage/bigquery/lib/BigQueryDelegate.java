package com.streamsets.pipeline.stage.bigquery.lib;

import com.google.auth.Credentials;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryError;
import com.google.cloud.bigquery.BigQueryOptions;
import com.google.cloud.bigquery.FieldValue;
import com.google.cloud.bigquery.Job;
import com.google.cloud.bigquery.JobId;
import com.google.cloud.bigquery.JobInfo;
import com.google.cloud.bigquery.LegacySQLTypeName;
import com.google.cloud.bigquery.QueryJobConfiguration;
import com.google.cloud.bigquery.StandardSQLTypeName;
import com.google.cloud.bigquery.TableResult;
import com.google.cloud.bigquery.BigQuery.QueryResultsOption;
import com.google.cloud.bigquery.FieldValue.Attribute;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Clock;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BigQueryDelegate {
   private static final Logger LOG = LoggerFactory.getLogger(BigQueryDelegate.class);
   private static final Set TEMPORAL_TYPES;
   private static final Map STANDARD_SQL_TYPES;
   private static final Map LEGACY_SQL_TYPES;
   private final Map StandardSQLTypeDateFormatter;
   private final Map LegacySQLTypeDateFormatter;
   private static final Pattern stripMicrosec;
   private final Map<FieldValue.Attribute, BiFunction<com.google.cloud.bigquery.Field, FieldValue, Field>> transforms;
   private final BigQuery bigquery;
   private final Clock clock;
   private Function<com.google.cloud.bigquery.Field, Field.Type> asRecordFieldTypeFunction;
   private Function<com.google.cloud.bigquery.Field, SimpleDateFormat> dateTimeFormatter;

   BigQueryDelegate(BigQuery bigquery, boolean useLegacySql, Clock clock) {
      this.StandardSQLTypeDateFormatter = ImmutableMap.of(StandardSQLTypeName.DATE, new SimpleDateFormat("yyy-MM-dd"), StandardSQLTypeName.DATETIME, new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS"), StandardSQLTypeName.TIMESTAMP, new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS"), StandardSQLTypeName.TIME, new SimpleDateFormat("HH:mm:ss.SSS"));
      this.LegacySQLTypeDateFormatter = ImmutableMap.of(LegacySQLTypeName.DATE, new SimpleDateFormat("yyy-MM-dd"), LegacySQLTypeName.DATETIME, new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS"), LegacySQLTypeName.TIMESTAMP, new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS"), LegacySQLTypeName.TIME, new SimpleDateFormat("HH:mm:ss.SSS"));
      this.transforms = ImmutableMap.of(Attribute.PRIMITIVE, this::fromPrimitiveField, Attribute.RECORD, (s, v) -> {
         return Field.create(this.fieldsToMap(s.getSubFields(), v.getRecordValue()));
      }, Attribute.REPEATED, (s, v) -> {
         return Field.create(this.fromRepeatedField(s, v.getRepeatedValue()));
      });
      this.bigquery = bigquery;
      this.clock = clock;
      if (useLegacySql) {
         this.asRecordFieldTypeFunction = (field) -> {
            return (Field.Type)LEGACY_SQL_TYPES.get(field.getType());
         };
         this.dateTimeFormatter = (field) -> {
            return (SimpleDateFormat)this.LegacySQLTypeDateFormatter.get(field.getType());
         };
      } else {
         this.asRecordFieldTypeFunction = (field) -> {
            return (Field.Type)STANDARD_SQL_TYPES.get(field.getType().getStandardType());
         };
         this.dateTimeFormatter = (field) -> {
            return (SimpleDateFormat)this.StandardSQLTypeDateFormatter.get(field.getType().getStandardType());
         };
      }

   }

   public BigQueryDelegate(BigQuery bigquery, boolean useLegacySql) {
      this(bigquery, useLegacySql, Clock.systemDefaultZone());
   }

   public TableResult runQuery(QueryJobConfiguration queryConfig, long timeout, long pageSize) throws StageException {
      Preconditions.checkArgument(timeout >= 1000L, "Timeout must be at least one second.");
      Instant maxTime = Instant.now().plusMillis(timeout);
      JobId jobId = JobId.of(UUID.randomUUID().toString());
      JobInfo jobInfo = JobInfo.newBuilder(queryConfig).setJobId(jobId).build();
      Job queryJob = this.bigquery.create(jobInfo, new BigQuery.JobOption[0]);
      if (queryJob == null) {
         LOG.error("Job no longer exists: {}", jobInfo);
         throw new RuntimeException("Job no longer exists: " + jobInfo);
      } else if (queryJob.getStatus().getError() != null) {
         BigQueryError error = queryJob.getStatus().getError();
         LOG.error("Query Job execution error: {}", error);
         throw new StageException(Errors.BIGQUERY_02, new Object[]{error});
      } else {
         do {
            if (queryJob.isDone()) {
               if (queryJob.getStatus().getError() != null) {
                  String errorMsg = queryJob.getStatus().getError().toString();
                  throw new StageException(Errors.BIGQUERY_02, new Object[]{errorMsg});
               }

               TableResult result = null;

               try {
                  result = queryJob.getQueryResults(new BigQuery.QueryResultsOption[]{QueryResultsOption.pageSize(pageSize)});
                  return result;
               } catch (InterruptedException var13) {
                  String errorMsg = var13.getMessage();
                  throw new StageException(Errors.BIGQUERY_02, new Object[]{errorMsg});
               }
            }
         } while(!Instant.now(this.clock).isAfter(maxTime) && ThreadUtil.sleep(100L));

         if (this.bigquery.cancel(queryJob.getJobId())) {
            LOG.info("Job {} cancelled successfully.", queryJob.getJobId());
         } else {
            LOG.warn("Job {} not found", queryJob.getJobId());
         }

         throw new StageException(Errors.BIGQUERY_00, new Object[0]);
      }
   }

   public Field.Type asRecordFieldType(com.google.cloud.bigquery.Field field) {
      Field.Type type = (Field.Type)this.asRecordFieldTypeFunction.apply(field);
      return (Field.Type)Preconditions.checkNotNull(type, Utils.format("Unsupported type '{}'", new Object[]{field.getType()}));
   }

   public LinkedHashMap fieldsToMap(List schema, List values) {
      Preconditions.checkState(schema.size() == values.size(), "Schema '{}' and Values '{}' sizes do not match.", schema.size(), values.size());
      LinkedHashMap root = new LinkedHashMap();

      for(int i = 0; i < values.size(); ++i) {
         FieldValue value = (FieldValue)values.get(i);
         com.google.cloud.bigquery.Field field = (com.google.cloud.bigquery.Field)schema.get(i);
         if (value.getAttribute().equals(Attribute.PRIMITIVE)) {
            root.put(field.getName(), this.fromPrimitiveField(field, value));
         } else if (value.getAttribute().equals(Attribute.RECORD)) {
            root.put(field.getName(), Field.create(this.fieldsToMap(field.getSubFields(), value.getRecordValue())));
         } else if (value.getAttribute().equals(Attribute.REPEATED)) {
            root.put(field.getName(), Field.create(this.fromRepeatedField(field, value.getRepeatedValue())));
         }
      }

      return root;
   }

   public List fromRepeatedField(com.google.cloud.bigquery.Field schema, List repeatedValue) {
      if (repeatedValue.isEmpty()) {
         return Collections.emptyList();
      } else {
         FieldValue.Attribute repeatedFieldType = ((FieldValue)repeatedValue.get(0)).getAttribute();
         BiFunction transform = (BiFunction)this.transforms.get(repeatedFieldType);
         return (List)repeatedValue.stream().map((v) -> {
            return (Field)transform.apply(schema, v);
         }).collect(Collectors.toList());
      }
   }

   public Field fromPrimitiveField(com.google.cloud.bigquery.Field field, FieldValue value) {
      Field.Type type = this.asRecordFieldType(field);
      Field f;
      if (value.isNull()) {
         f = Field.create(type, null);
      } else if (TEMPORAL_TYPES.contains(type)) {
         if (field.getType().getStandardType() == StandardSQLTypeName.TIMESTAMP) {
            f = Field.create(type, value.getTimestampValue() / 1000L);
         } else {
            try {
               String dval = value.getStringValue();
               if (dval != null) {
                  dval = stripMicrosec.matcher(dval).replaceAll("$1");
               }

               f = Field.create(type, ((SimpleDateFormat)this.dateTimeFormatter.apply(field)).parse(dval));
            } catch (ParseException var6) {
               LOG.error(String.format("Unable to convert BigQuery field type %s to field type %s", field.getType().toString(), type.toString()), var6);
               f = Field.create(Type.STRING, value.getStringValue());
               f.setAttribute("bq.parseException", String.format("%s using format %s", var6.getMessage(), ((SimpleDateFormat)this.dateTimeFormatter.apply(field)).toPattern()));
            }
         }

         if (f != null) {
            f.setAttribute("bq.fullValue", value.getStringValue());
         }
      } else if (type == Type.BYTE_ARRAY) {
         f = Field.create(type, value.getBytesValue());
      } else {
         f = Field.create(type, value.getValue());
      }

      return f;
   }

   public static BigQuery getBigquery(Credentials credentials, String projectId) {
      BigQueryOptions options = ((BigQueryOptions.Builder)((BigQueryOptions.Builder)BigQueryOptions.newBuilder().setCredentials(credentials)).setProjectId(projectId)).build();
      return (BigQuery)options.getService();
   }

   static {
      TEMPORAL_TYPES = ImmutableSet.of(Type.DATETIME, Type.DATE, Type.TIME);
      STANDARD_SQL_TYPES = ImmutableMap.builder().put(StandardSQLTypeName.STRING, Type.STRING).put(StandardSQLTypeName.BYTES, Type.BYTE_ARRAY).put(StandardSQLTypeName.INT64, Type.LONG).put(StandardSQLTypeName.FLOAT64, Type.DOUBLE).put(StandardSQLTypeName.NUMERIC, Type.DECIMAL).put(StandardSQLTypeName.BOOL, Type.BOOLEAN).put(StandardSQLTypeName.TIMESTAMP, Type.DATETIME).put(StandardSQLTypeName.TIME, Type.TIME).put(StandardSQLTypeName.DATETIME, Type.DATETIME).put(StandardSQLTypeName.DATE, Type.DATE).put(StandardSQLTypeName.STRUCT, Type.LIST_MAP).put(StandardSQLTypeName.ARRAY, Type.LIST).build();
      LEGACY_SQL_TYPES = ImmutableMap.builder().put(LegacySQLTypeName.STRING, Type.STRING).put(LegacySQLTypeName.BYTES, Type.BYTE_ARRAY).put(LegacySQLTypeName.INTEGER, Type.LONG).put(LegacySQLTypeName.FLOAT, Type.DOUBLE).put(LegacySQLTypeName.NUMERIC, Type.DECIMAL).put(LegacySQLTypeName.BOOLEAN, Type.BOOLEAN).put(LegacySQLTypeName.TIMESTAMP, Type.DATETIME).put(LegacySQLTypeName.TIME, Type.TIME).put(LegacySQLTypeName.DATETIME, Type.DATETIME).put(LegacySQLTypeName.DATE, Type.DATE).put(LegacySQLTypeName.RECORD, Type.LIST_MAP).build();
      stripMicrosec = Pattern.compile("(\\.\\d{3})(\\d+)");
   }
}
