package com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils;

import com.google.cloud.bigquery.AvroOptions;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryException;
import com.google.cloud.bigquery.CsvOptions;
import com.google.cloud.bigquery.Dataset;
import com.google.cloud.bigquery.DatasetId;
import com.google.cloud.bigquery.DatasetInfo;
import com.google.cloud.bigquery.Field;
import com.google.cloud.bigquery.FormatOptions;
import com.google.cloud.bigquery.Job;
import com.google.cloud.bigquery.JobId;
import com.google.cloud.bigquery.JobInfo;
import com.google.cloud.bigquery.JobStatistics;
import com.google.cloud.bigquery.LegacySQLTypeName;
import com.google.cloud.bigquery.LoadJobConfiguration;
import com.google.cloud.bigquery.QueryJobConfiguration;
import com.google.cloud.bigquery.RangePartitioning;
import com.google.cloud.bigquery.Schema;
import com.google.cloud.bigquery.StandardSQLTypeName;
import com.google.cloud.bigquery.StandardTableDefinition;
import com.google.cloud.bigquery.Table;
import com.google.cloud.bigquery.TableDefinition;
import com.google.cloud.bigquery.TableId;
import com.google.cloud.bigquery.TableInfo;
import com.google.cloud.bigquery.TimePartitioning;
import com.google.cloud.bigquery.BigQuery.DatasetDeleteOption;
import com.google.cloud.bigquery.RangePartitioning.Range;
import com.google.cloud.bigquery.TimePartitioning.Type;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.BigQueryDataConfigs;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.Errors;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.ColumnDefImpl;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.TableDefImpl;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.TableDef;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class BigQueryApiHelper {
   private final BigQuery bigQueryClient;
   private final BigQueryDataConfigs dataConfigs;
   private final FormatOptions formatOptions;

   public BigQueryApiHelper(BigQuery bigQueryClient, BigQueryDataConfigs dataConfigs) {
      this.bigQueryClient = bigQueryClient;
      this.dataConfigs = dataConfigs;
      this.formatOptions = this.buildFormatOptions();
   }

   public FormatOptions buildFormatOptions() {
      switch (this.dataConfigs.getFileFormat()) {
         case CSV:
            return CsvOptions.newBuilder().setFieldDelimiter(String.valueOf(this.dataConfigs.getCsvFileFormatConfig().getColumnSeparator())).setQuote(String.valueOf(this.dataConfigs.getCsvFileFormatConfig().getQuoteChar())).setAllowQuotedNewLines(this.dataConfigs.getCsvFileFormatConfig().isAllowQuotedNewLines()).build();
         case JSON:
            return FormatOptions.json();
         case AVRO:
            return AvroOptions.newBuilder().setUseAvroLogicalTypes(true).build();
         case PARQUET:
            return FormatOptions.parquet();
         default:
            throw new UnsupportedOperationException("Unsupported file format " + this.dataConfigs.getFileFormat().name());
      }
   }

   public Job createGCSBatchLoadJob(TableDef tableDef, String stagedFilePath) {
      TableId tableId = TableId.of(tableDef.getSchema(), tableDef.getName());
      LoadJobConfiguration.Builder loadConfigBuilder = LoadJobConfiguration.newBuilder(tableId, stagedFilePath, this.formatOptions);
      if (this.dataConfigs.getFileFormat() == FileFormat.CSV) {
         loadConfigBuilder.setNullMarker(this.dataConfigs.getStringSerializableFileFormatConfig().getNullValue());
      } else if (this.dataConfigs.getFileFormat() == FileFormat.AVRO) {
         loadConfigBuilder.setUseAvroLogicalTypes(true);
      }

      if (this.dataConfigs.isGenerateSchema()) {
         loadConfigBuilder.setSchema(this.generateBigQuerySchema(tableDef.getColumns()));
      } else {
         loadConfigBuilder.setAutodetect(true);
      }

      return this.bigQueryClient.create(JobInfo.of(this.createJobId(), loadConfigBuilder.build()), new BigQuery.JobOption[0]);
   }

   public Job createQueryJob(TableDef tableDef, String query) {
      QueryJobConfiguration queryConfig = QueryJobConfiguration.newBuilder(query).setDefaultDataset(tableDef.getSchema()).build();
      return this.bigQueryClient.create(JobInfo.newBuilder(queryConfig).setJobId(this.createJobId()).build(), new BigQuery.JobOption[0]);
   }

   public JobId createJobId() {
      String jobIdString = String.format("sdc_tmp_%s", UUID.randomUUID().toString().replace("-", "_"));
      return JobId.of(jobIdString);
   }

   public Dataset getBigQueryDataset(String dataset) {
      try {
         return this.bigQueryClient.getDataset(DatasetId.of(dataset), new BigQuery.DatasetOption[0]);
      } catch (BigQueryException var3) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_49, new Object[]{dataset, var3});
      }
   }

   public void createBigQueryDataset(String dataset) {
      try {
         DatasetInfo datasetInfo = DatasetInfo.newBuilder(dataset).build();
         this.bigQueryClient.create(datasetInfo, new BigQuery.DatasetOption[0]);
      } catch (BigQueryException var3) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_51, new Object[]{dataset, var3});
      }
   }

   public boolean deleteBigQueryDataset(String dataset) {
      try {
         return this.bigQueryClient.delete(DatasetId.of(dataset), new BigQuery.DatasetDeleteOption[]{DatasetDeleteOption.deleteContents()});
      } catch (BigQueryException var3) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_52, new Object[]{dataset, var3});
      }
   }

   public void createBigQueryTable(TableDef tableDef) {
      BigQueryTablePartition bigQueryTablePartition = ((TableDefImpl)tableDef).getPartition();
      if (bigQueryTablePartition == null) {
         this.createTable(tableDef);
      } else {
         this.createPartitionedTable(tableDef, bigQueryTablePartition);
      }

   }

   public void createTable(TableDef tableDef) {
      try {
         TableId tableId = TableId.of(tableDef.getSchema(), tableDef.getName());
         TableDefinition tableDefinition = StandardTableDefinition.newBuilder().setSchema(this.generateBigQuerySchema(tableDef.getColumns())).build();
         TableInfo tableInfo = TableInfo.newBuilder(tableId, tableDefinition).build();
         this.bigQueryClient.create(tableInfo, new BigQuery.TableOption[0]);
      } catch (BigQueryException var5) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_39, new Object[]{tableDef.getName(), var5});
      }
   }

   public void createPartitionedTable(TableDef tableDef, BigQueryTablePartition partitionColumn) {
      try {
         TableId tableId = TableId.of(tableDef.getSchema(), tableDef.getName());
         StandardTableDefinition.Builder builder = StandardTableDefinition.newBuilder().setSchema(this.generateBigQuerySchema(tableDef.getColumns()));
         switch (partitionColumn.getPartitionType()) {
            case DATE:
            case DATETIME:
            case TIMESTAMP:
               builder.setTimePartitioning(this.createBigQueryTimePartition(partitionColumn.getTimePartitionType(), partitionColumn.getColumnName(), partitionColumn.getTimePartitionExpiration()));
               break;
            case INTEGER:
               builder.setRangePartitioning(this.createBigQueryRangePartition(partitionColumn.getColumnName(), partitionColumn.getIntegerPartitionStart(), partitionColumn.getIntegerPartitionStep(), partitionColumn.getIntegerPartitionEnd()));
               break;
            case INGESTION:
               builder.setTimePartitioning(this.createBigQueryTimePartition(partitionColumn.getTimePartitionType(), "", partitionColumn.getTimePartitionExpiration()));
         }

         TableDefinition tableDefinition = builder.build();
         TableInfo tableInfo = TableInfo.newBuilder(tableId, tableDefinition).build();
         this.bigQueryClient.create(tableInfo, new BigQuery.TableOption[0]);
      } catch (BigQueryException var7) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_39, new Object[]{tableDef.getName(), var7});
      }
   }

   public Table getBigQueryTable(String dataset, String table) {
      try {
         return this.bigQueryClient.getTable(TableId.of(dataset, table), new BigQuery.TableOption[0]);
      } catch (BigQueryException var4) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_50, new Object[]{table, var4});
      }
   }

   public boolean deleteBigQueryTable(String dataset, String table) {
      try {
         return this.bigQueryClient.delete(TableId.of(dataset, table));
      } catch (BigQueryException var4) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_53, new Object[]{dataset, table, var4});
      }
   }

   public TimePartitioning createBigQueryTimePartition(String timePartitionType, String columnName, long timePartitionExpiration) {
      TimePartitioning.Builder builder = TimePartitioning.newBuilder(Type.valueOf(timePartitionType));
      if (!columnName.isEmpty()) {
         builder.setField(columnName);
      }

      if (timePartitionExpiration > 0L) {
         builder.setExpirationMs(timePartitionExpiration);
      }

      return builder.build();
   }

   public RangePartitioning createBigQueryRangePartition(String columnName, long start, long interval, long end) {
      return RangePartitioning.newBuilder().setField(columnName).setRange(Range.newBuilder().setStart(start).setInterval(interval).setEnd(end).build()).build();
   }

   public void alterBigQueryTableSchema(TableDef tableDef, List updatedColumnDefs) {
      try {
         Schema newSchema = this.generateBigQuerySchema(updatedColumnDefs);
         Table table = this.getBigQueryTable(tableDef.getSchema(), tableDef.getName());
         Table updatedTable = table.toBuilder().setDefinition(StandardTableDefinition.of(newSchema)).build();
         updatedTable.update(new BigQuery.TableOption[0]);
      } catch (BigQueryException var6) {
         throw new StageException(Errors.GOOGLE_BIGQUERY_54, new Object[]{tableDef.getSchema(), tableDef.getName(), var6});
      }
   }

   private Schema generateBigQuerySchema(List columnDefs) {
      List fields = new ArrayList();
      Iterator var3 = columnDefs.iterator();

      while(var3.hasNext()) {
         ColumnDef column = (ColumnDef)var3.next();
         fields.add(this.generateField((ColumnDefImpl)column));
      }

      return Schema.of(fields);
   }

   private Field generateField(ColumnDefImpl column) {
      Field.Mode fieldMode = column.getModeAsFieldMode();
      Field[] subFields = this.generateSubFields(column);

      Field field;
      try {
         StandardSQLTypeName standardSQLTypeName = StandardSQLTypeName.valueOf(column.getTypeAsString());
         field = Field.newBuilder(column.getName(), standardSQLTypeName, subFields).setMode(fieldMode).build();
      } catch (IllegalArgumentException var8) {
         try {
            LegacySQLTypeName legacySQLTypeName = LegacySQLTypeName.valueOf(column.getTypeAsString());
            field = Field.newBuilder(column.getName(), legacySQLTypeName, subFields).setMode(fieldMode).build();
         } catch (IllegalArgumentException var7) {
            throw new StageException(Errors.GOOGLE_BIGQUERY_13, new Object[]{column.getName(), column.getTypeAsString(), var7});
         }
      }

      return field;
   }

   private Field[] generateSubFields(ColumnDefImpl columnDef) {
      List subFieldsList = new ArrayList();
      if (columnDef.getNestedFields() != null || !columnDef.getNestedFields().isEmpty()) {
         columnDef.getNestedFields().forEach((k) -> {
            subFieldsList.add(this.generateField((ColumnDefImpl)k));
         });
      }

      return (Field[])subFieldsList.toArray(new Field[0]);
   }

   public String getStagedFileGsUtilUrl(String stagedBucket, String stagedFile) {
      return stagedBucket + "/" + stagedFile;
   }

   public int getJobLoadRows(Job job) {
      JobStatistics.LoadStatistics statistics = (JobStatistics.LoadStatistics)job.getStatistics();
      return statistics.getOutputRows().intValue();
   }

   public int getJobQueryRows(Job job) {
      JobStatistics.QueryStatistics statistics = (JobStatistics.QueryStatistics)job.getStatistics();
      return statistics.getNumDmlAffectedRows().intValue();
   }

   public static String getEntityName(String name, boolean upperCase) {
      return upperCase ? name.toUpperCase() : name;
   }
}
