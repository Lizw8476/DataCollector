package com.streamsets.pipeline.stage.processor.kudulookup;

import com.codahale.metrics.Meter;
import com.codahale.metrics.Timer;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.lib.kudu.Errors;
import com.streamsets.pipeline.stage.lib.kudu.KuduUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import org.apache.kudu.ColumnSchema;
import org.apache.kudu.Schema;
import org.apache.kudu.Type;
import org.apache.kudu.client.AsyncKuduClient;
import org.apache.kudu.client.AsyncKuduScanner;
import org.apache.kudu.client.KuduException;
import org.apache.kudu.client.KuduPredicate;
import org.apache.kudu.client.KuduTable;
import org.apache.kudu.client.RowResult;
import org.apache.kudu.client.RowResultIterator;
import org.apache.kudu.client.KuduPredicate.ComparisonOp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KuduLookupLoader extends CacheLoader<KuduLookupKey, Optional> {
   private static final Logger LOG = LoggerFactory.getLogger(KuduLookupLoader.class);
   private final AsyncKuduClient kuduClient;
   private final Meter selectMeter;
   private final Timer selectTimer;
   private final List keyColumns;
   private final Map columnToField;
   private final List projectColumns = new ArrayList();
   private final Map outputColumnToField = new HashMap();
   private final Map outputDefault = new HashMap();
   private final LoadingCache tableCache;
   private final KuduLookupConfig conf;

   public KuduLookupLoader(Stage.Context context, final AsyncKuduClient kuduClient, List keyColumns, Map columnToField, KuduLookupConfig conf) {
      this.selectMeter = context.createMeter("Select Queries");
      this.selectTimer = context.createTimer("Select Queries");
      this.kuduClient = kuduClient;
      this.keyColumns = keyColumns;
      this.columnToField = columnToField;
      this.conf = conf;
      Iterator var6 = conf.outputColumnMapping.iterator();

      while(var6.hasNext()) {
         KuduOutputColumnMapping columnConfig = (KuduOutputColumnMapping)var6.next();
         String columnName = conf.caseSensitive ? columnConfig.columnName : columnConfig.columnName.toLowerCase();
         this.projectColumns.add(columnName);
         this.outputColumnToField.put(columnName, columnConfig.field);
         this.outputDefault.put(columnName, columnConfig.defaultValue);
      }

      CacheBuilder cacheBuilder;
      if (conf.enableTableCache) {
         cacheBuilder = CacheBuilder.newBuilder().maximumSize(0L);
      } else {
         cacheBuilder = CacheBuilder.newBuilder().maximumSize((long)conf.cacheSize);
      }

      this.tableCache = cacheBuilder.build(new CacheLoader() {
         public KuduTable load(String tableName) throws Exception {
            return (KuduTable)kuduClient.openTable(tableName).join();
         }
      });
   }

   public Optional load(KuduLookupKey key) throws Exception {
      List lookupItems = new ArrayList();
      AsyncKuduScanner scanner = null;
      Timer.Context t = this.selectTimer.time();
      KuduTable kuduTable = null;

      try {
         kuduTable = (KuduTable)this.tableCache.get(key.tableName);
      } catch (ExecutionException var23) {
         throw new OnRecordErrorException(Errors.KUDU_03, new Object[]{var23.getMessage(), var23});
      }

      AsyncKuduScanner.AsyncKuduScannerBuilder scannerBuilder = (AsyncKuduScanner.AsyncKuduScannerBuilder)this.kuduClient.newScannerBuilder(kuduTable).setProjectedColumnNames(this.projectColumns);

      try {
         Schema schema = kuduTable.getSchema();
         Iterator var8 = this.keyColumns.iterator();

         while(var8.hasNext()) {
            String keyColumn = (String)var8.next();
            this.addPredicate((Field)key.columns.get(keyColumn), scannerBuilder, kuduTable, keyColumn);
         }

         try {
            scanner = scannerBuilder.build();
         } catch (IllegalArgumentException var22) {
            throw new StageException(Errors.KUDU_02, new Object[]{var22});
         }

         while(scanner.hasMoreRows()) {
            RowResultIterator results = (RowResultIterator)scanner.nextRows().join();

            while(results.hasNext()) {
               RowResult result = results.next();
               if (LOG.isDebugEnabled()) {
                  LOG.debug("Found row: {}", result.toStringLongFormat());
               }

               LinkedHashMap fields = new LinkedHashMap(this.outputColumnToField.size());
               Iterator var11 = this.outputColumnToField.entrySet().iterator();

               while(var11.hasNext()) {
                  Map.Entry column = (Map.Entry)var11.next();
                  Field field = null;
                  Type type = null;
                  String columnName = (String)column.getKey();
                  if (result.isNull(columnName)) {
                     if (!this.conf.ignoreMissing) {
                        throw new OnRecordErrorException(Errors.KUDU_35, new Object[]{columnName});
                     }

                     if (!((String)this.outputDefault.get(columnName)).isEmpty()) {
                        ColumnSchema columnSchema = schema.getColumn(columnName);
                        field = Field.create(KuduUtils.convertFromKuduType(columnSchema.getType()), (String)this.outputDefault.get(columnName));
                     }
                  } else {
                     type = result.getColumnType((String)column.getKey());
                     field = KuduUtils.createField(result, columnName, type);
                  }

                  if (field != null) {
                     fields.put((String)column.getValue(), field);
                  }
               }

               lookupItems.add(new LookupItem(fields, false));
            }
         }

         if (lookupItems.isEmpty() && this.conf.missingLookupBehavior == MissingValuesBehavior.PASS_RECORD_ON) {
            Map addDefaults = new HashMap();
            Iterator var29 = this.outputColumnToField.entrySet().iterator();

            while(var29.hasNext()) {
               Map.Entry output = (Map.Entry)var29.next();
               String columnName = (String)output.getKey();
               String fieldName = (String)output.getValue();
               ColumnSchema columnSchema = schema.getColumn(columnName);
               String defaultValue = (String)this.outputDefault.get(columnName);
               if (!defaultValue.isEmpty()) {
                  addDefaults.put(fieldName, Field.create(KuduUtils.convertFromKuduType(columnSchema.getType()), defaultValue));
               }
            }

            lookupItems.add(new LookupItem(addDefaults, true));
         }
      } catch (KuduException var24) {
         LOG.error(Errors.KUDU_03.getMessage(), var24.toString(), var24);
         throw new StageException(Errors.KUDU_03, new Object[]{var24.toString(), var24});
      } finally {
         if (scanner != null) {
            scanner.close();
         }

         if (t != null) {
            t.stop();
         }

         this.selectMeter.mark();
      }

      return Optional.of(lookupItems);
   }

   private void addPredicate(Field field, AsyncKuduScanner.AsyncKuduScannerBuilder scannerBuilder, KuduTable kuduTable, String keyColumn) throws StageException {
      if (field == null) {
         throw new OnRecordErrorException(Errors.KUDU_32, new Object[]{keyColumn});
      } else {
         ColumnSchema schema;
         try {
            schema = kuduTable.getSchema().getColumn(keyColumn);
         } catch (IllegalArgumentException var11) {
            throw new StageException(Errors.KUDU_03, new Object[]{Utils.format("Key column '{}' doesn't exist in Kudu table ", new Object[]{keyColumn}), var11});
         }

         Type type = schema.getType();
         String fieldName = (String)this.columnToField.get(keyColumn);

         KuduPredicate predicate;
         try {
            switch (type) {
               case STRING:
                  if (field.getValueAsString().isEmpty()) {
                     throw new OnRecordErrorException(Errors.KUDU_32, new Object[]{fieldName});
                  }

                  predicate = KuduPredicate.newComparisonPredicate(schema, ComparisonOp.EQUAL, field.getValueAsString());
                  break;
               case INT8:
               case INT16:
               case INT32:
               case INT64:
                  predicate = KuduPredicate.newComparisonPredicate(schema, ComparisonOp.EQUAL, field.getValueAsLong());
                  break;
               case BOOL:
                  predicate = KuduPredicate.newComparisonPredicate(schema, ComparisonOp.EQUAL, field.getValueAsBoolean());
                  break;
               case BINARY:
                  predicate = KuduPredicate.newComparisonPredicate(schema, ComparisonOp.EQUAL, field.getValueAsByteArray());
                  break;
               case UNIXTIME_MICROS:
                  predicate = KuduPredicate.newComparisonPredicate(schema, ComparisonOp.EQUAL, field.getValueAsDatetime().getTime() * 1000L);
                  break;
               default:
                  if (!"DECIMAL".equals(type.name())) {
                     throw new StageException(Errors.KUDU_33, new Object[]{type.getName()});
                  }

                  predicate = KuduPredicate.newComparisonPredicate(schema, ComparisonOp.EQUAL, field.getValueAsDecimal());
            }
         } catch (IllegalArgumentException var10) {
            throw new OnRecordErrorException(Errors.KUDU_09, new Object[]{fieldName, field.toString(), var10});
         }

         scannerBuilder.addPredicate(predicate);
      }
   }
}
