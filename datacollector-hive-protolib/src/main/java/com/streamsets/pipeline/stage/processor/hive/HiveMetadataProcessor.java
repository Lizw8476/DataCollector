package com.streamsets.pipeline.stage.processor.hive;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.RecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.lib.hive.HiveConfigBean;
import com.streamsets.pipeline.stage.lib.hive.HiveMetastoreUtil;
import com.streamsets.pipeline.stage.lib.hive.HiveQueryExecutor;
import com.streamsets.pipeline.stage.lib.hive.cache.AvroSchemaInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.cache.HMSCache;
import com.streamsets.pipeline.stage.lib.hive.cache.HMSCacheType;
import com.streamsets.pipeline.stage.lib.hive.cache.PartitionInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.cache.TBLPropertiesInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.cache.TypeInfoCacheSupport;
import com.streamsets.pipeline.stage.lib.hive.exceptions.HiveStageCheckedException;
import com.streamsets.pipeline.stage.lib.hive.typesupport.HiveTypeInfo;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HiveMetadataProcessor extends RecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(HiveMetadataProcessor.class.getCanonicalName());
   private static final String HIVE_DB_NAME = "dbNameEL";
   private static final String HIVE_TABLE_NAME = "tableNameEL";
   private static final String HIVE_PARTITION_CONFIG_VALUE_EL = "valueEL";
   private static final String TABLE_PATH_TEMPLATE = "tablePathTemplate";
   private static final String PARTITION_PATH_TEMPLATE = "partitionPathTemplate";
   private static final String TIME_DRIVER = "timeDriver";
   private static final String SCALE_EXPRESSION = "scaleExpression";
   private static final String PRECISION_EXPRESSION = "precisionExpression";
   private static final String COMMENT_EXPRESSION = "commentExpression";
   private static final String TEMP_AVRO_DIR_NAME = "/.avro";
   private static final String ATTRIBUTE_EXPRESSION = "metadataHeaderAttributeConfigs";
   private static final String KEY_HMS_CACHE = "hms-cache";
   protected static final String HDFS_HEADER_ROLL = "roll";
   protected static final String HDFS_HEADER_AVROSCHEMA = "avroSchema";
   protected static final String HDFS_HEADER_TARGET_DIRECTORY = "targetDirectory";
   public static final String DEFAULT_DB = "default";
   private final String databaseEL;
   private final String tableEL;
   private final boolean externalTable;
   private final String timeDriver;
   private final DecimalDefaultsConfig decimalDefaultsConfig;
   private final TimeZone timeZone;
   private final boolean convertTimesToString;
   private final HMPDataFormat dataFormat;
   private final String commentExpression;
   private final Map metadataHeaderAttributeConfigs;
   private boolean metadataHeadersToAddExist;
   private HiveConfigBean hiveConfigBean;
   private boolean partitioned;
   private List partitionConfigList;
   private LinkedHashMap partitionTypeInfo;
   private String tablePathTemplate;
   private String partitionPathTemplate;
   private String hdfsLane;
   private String hmsLane;
   private LoadingCache databaseCache;
   private HMSCache cache;
   private ErrorRecordHandler errorRecordHandler;
   private HiveMetadataProcessorELEvals elEvals = new HiveMetadataProcessorELEvals();
   private HiveQueryExecutor queryExecutor;

   public HiveMetadataProcessor(String databaseEL, String tableEL, List partition_list, boolean externalTable, String tablePathTemplate, String partitionPathTemplate, HiveConfigBean hiveConfig, String timeDriver, DecimalDefaultsConfig decimalDefaultsConfig, TimeZone timezone, boolean convertTimesToString, HMPDataFormat dataFormat, String commentExpression, Map metadataHeaderAttributeConfigs) {
      this.databaseEL = databaseEL;
      this.tableEL = tableEL;
      this.externalTable = externalTable;
      this.partitionConfigList = partition_list;
      this.hiveConfigBean = hiveConfig;
      if (externalTable) {
         this.tablePathTemplate = tablePathTemplate;
         this.partitionPathTemplate = partitionPathTemplate;
      }

      this.timeDriver = timeDriver;
      this.decimalDefaultsConfig = decimalDefaultsConfig;
      this.partitionTypeInfo = new LinkedHashMap();
      this.timeZone = timezone;
      this.convertTimesToString = convertTimesToString;
      this.dataFormat = dataFormat;
      this.commentExpression = commentExpression;
      this.metadataHeaderAttributeConfigs = metadataHeaderAttributeConfigs;
   }

   protected List init() {
      List issues = super.init();
      this.hiveConfigBean.init(this.getContext(), "hiveConfigBean", issues);
      this.partitioned = !this.partitionConfigList.isEmpty();
      if (this.partitioned) {
         PartitionColumnTypeChooserValues supportedPartitionTypes = new PartitionColumnTypeChooserValues();

         PartitionConfig partition;
         for(Iterator var3 = this.partitionConfigList.iterator(); var3.hasNext(); this.partitionTypeInfo.put(partition.name.toLowerCase(), partition.valueType.getSupport().createTypeInfo(partition.valueType, ""))) {
            partition = (PartitionConfig)var3.next();
            if (!HiveMetastoreUtil.validateObjectName(partition.name)) {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "partitionList", Errors.HIVE_METADATA_03, new Object[]{"Partition Configuration", partition.name}));
            }

            if (!supportedPartitionTypes.getValues().contains(partition.valueType.name())) {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "partitionList", Errors.HIVE_METADATA_09, new Object[]{partition.valueType}));
            }

            if (partition.valueEL.isEmpty()) {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "partitionList", Errors.HIVE_METADATA_01, new Object[]{"Partition Configuration", partition.name}));
            }
         }
      }

      if (this.externalTable) {
         this.validateTemplate(this.tablePathTemplate, "Table Path Template", Errors.HIVE_METADATA_06, issues);
         if (this.partitioned) {
            this.validateTemplate(this.partitionPathTemplate, "Partition Path Template", Errors.HIVE_METADATA_06, issues);
         }
      }

      if (issues.isEmpty()) {
         this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
         this.elEvals.init(this.getContext());

         try {
            this.elEvals.timeDriverElEval.eval(((Processor.Context)this.getContext()).createELVars(), this.timeDriver, Date.class);
         } catch (ELEvalException var8) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.ADVANCED.name(), "conf.timeDriver", Errors.HIVE_METADATA_04, new Object[]{var8.toString(), var8}));
         }

         this.hdfsLane = (String)((Processor.Context)this.getContext()).getOutputLanes().get(0);
         this.hmsLane = (String)((Processor.Context)this.getContext()).getOutputLanes().get(1);

         try {
            this.queryExecutor = new HiveQueryExecutor(this.hiveConfigBean, this.getContext());
            Map runnerSharedMap = ((Processor.Context)this.getContext()).getStageRunnerSharedMap();
            synchronized(runnerSharedMap) {
               if (runnerSharedMap.containsKey("hms-cache")) {
                  this.cache = (HMSCache)runnerSharedMap.get("hms-cache");
               } else {
                  this.cache = HMSCache.newCacheBuilder().maxCacheSize(this.hiveConfigBean.maxCacheSize).addCacheTypeSupport((Collection)ImmutableList.of(HMSCacheType.TBLPROPERTIES_INFO, HMSCacheType.TYPE_INFO, HMSCacheType.PARTITION_VALUE_INFO, HMSCacheType.AVRO_SCHEMA_INFO)).build();
                  runnerSharedMap.put("hms-cache", this.cache);
               }
            }

            this.databaseCache = CacheBuilder.newBuilder().maximumSize(50L).build(new CacheLoader() {
               public String load(String dbName) throws Exception {
                  return HiveMetadataProcessor.this.queryExecutor.executeDescribeDatabase(dbName);
               }
            });
         } catch (StageException var7) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), "hiveConfigBean.connection.hiveJDBCUrl", com.streamsets.pipeline.stage.lib.hive.Errors.HIVE_01, new Object[]{var7.getMessage()}));
         }

         if (!this.metadataHeaderAttributeConfigs.isEmpty()) {
            this.metadataHeadersToAddExist = true;
            Iterator var10 = this.metadataHeaderAttributeConfigs.entrySet().iterator();

            while(var10.hasNext()) {
               Map.Entry entry = (Map.Entry)var10.next();
               String attributeNameExpression = (String)entry.getKey();
               String attributeValueExpression = (String)entry.getValue();
               ELUtils.validateExpression(attributeNameExpression, this.getContext(), "metadataHeaderAttributeConfigs", "headerAttributeConfigs", Errors.HIVE_METADATA_12, issues);
               ELUtils.validateExpression(attributeValueExpression, this.getContext(), "metadataHeaderAttributeConfigs", "headerAttributeConfigs", Errors.HIVE_METADATA_12, issues);
            }
         } else {
            this.metadataHeadersToAddExist = false;
         }
      }

      return issues;
   }

   public void destroy() {
      this.hiveConfigBean.destroy();
      super.destroy();
   }

   private void validateTemplate(String template, String configName, ErrorCode errorCode, List issues) {
      if (template == null || template.isEmpty()) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.HIVE.name(), template, errorCode, new Object[]{configName}));
      }

   }

   private void changeRecordFieldToLowerCase(Record record) {
      Field field = record.get();
      Map newFieldMap = new LinkedHashMap();
      Iterator var4 = field.getValueAsMap().entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry fieldEntry = (Map.Entry)var4.next();
         newFieldMap.put(((String)fieldEntry.getKey()).toLowerCase(), (Field)fieldEntry.getValue());
      }

      record.set(Field.create(newFieldMap));
   }

   protected void process(Record record, BatchMaker batchMaker) throws StageException {
      ELVars variables = ((Processor.Context)this.getContext()).createELVars();
      RecordEL.setRecordInContext(variables, record);
      TimeEL.setCalendarInContext(variables, Calendar.getInstance());
      TimeNowEL.setTimeNowInContext(variables, new Date());
      Date timeBasis = (Date)this.elEvals.timeDriverElEval.eval(variables, this.timeDriver, Date.class);
      Calendar calendar = Calendar.getInstance(this.timeZone);
      calendar.setTime(timeBasis);
      TimeEL.setCalendarInContext(variables, calendar);
      String dbName = HiveMetastoreUtil.resolveEL(this.elEvals.dbNameELEval, variables, this.databaseEL);
      String tableName = HiveMetastoreUtil.resolveEL(this.elEvals.tableNameELEval, variables, this.tableEL);
      String partitionStr = "";
      if (dbName.isEmpty()) {
         dbName = "default";
      }

      try {
         if (!HiveMetastoreUtil.validateObjectName(dbName)) {
            throw new HiveStageCheckedException(Errors.HIVE_METADATA_03, new Object[]{"database name", dbName});
         }

         if (!HiveMetastoreUtil.validateObjectName(tableName)) {
            throw new HiveStageCheckedException(Errors.HIVE_METADATA_03, new Object[]{"table name", tableName});
         }

         LinkedHashMap partitionValMap = this.getPartitionValuesFromRecord(variables);
         if (this.partitioned) {
            partitionStr = this.externalTable ? HiveMetastoreUtil.resolveEL(this.elEvals.partitionPathTemplateELEval, variables, this.partitionPathTemplate) : HiveMetastoreUtil.generatePartitionPath(partitionValMap);
            if (!partitionStr.startsWith("/")) {
               partitionStr = "/" + partitionStr;
            }
         }

         this.validateNames(dbName, tableName);
         String qualifiedName = HiveMetastoreUtil.getQualifiedTableName(dbName, tableName);
         LOG.trace("Generated table {} for record {}", qualifiedName, record.getHeader().getSourceId());
         String targetPath;
         if (this.externalTable) {
            targetPath = HiveMetastoreUtil.resolveEL(this.elEvals.tablePathTemplateELEval, variables, this.tablePathTemplate);
         } else {
            String databaseLocation;
            try {
               databaseLocation = (String)this.databaseCache.get(dbName);
            } catch (ExecutionException var23) {
               throw new HiveStageCheckedException(com.streamsets.pipeline.stage.lib.hive.Errors.HIVE_23, new Object[]{var23.getMessage()});
            }

            targetPath = String.format("%s/%s", databaseLocation, tableName);
         }

         if (targetPath.isEmpty()) {
            throw new HiveStageCheckedException(Errors.HIVE_METADATA_02, new Object[]{targetPath});
         }

         LinkedHashMap recordStructure = HiveMetastoreUtil.convertRecordToHMSType(record, this.elEvals.scaleEL, this.elEvals.precisionEL, this.elEvals.commentEL, this.decimalDefaultsConfig.scaleExpression, this.decimalDefaultsConfig.precisionExpression, this.commentExpression, variables, this.convertTimesToString, (TimeZone)this.timeZone.clone());
         if (recordStructure.isEmpty()) {
            return;
         }

         TBLPropertiesInfoCacheSupport.TBLPropertiesInfo tblPropertiesInfo = (TBLPropertiesInfoCacheSupport.TBLPropertiesInfo)HiveMetastoreUtil.getCacheInfo(this.cache, HMSCacheType.TBLPROPERTIES_INFO, qualifiedName, this.queryExecutor);
         if (tblPropertiesInfo != null) {
            HiveMetastoreUtil.validateTblPropertiesInfo(this.dataFormat, tblPropertiesInfo, tableName);
            if (tblPropertiesInfo.isExternal() != this.externalTable) {
               throw new HiveStageCheckedException(com.streamsets.pipeline.stage.lib.hive.Errors.HIVE_23, new Object[]{"EXTERNAL", this.externalTable, tblPropertiesInfo.isExternal()});
            }
         }

         TypeInfoCacheSupport.TypeInfo tableCache = (TypeInfoCacheSupport.TypeInfo)HiveMetastoreUtil.getCacheInfo(this.cache, HMSCacheType.TYPE_INFO, qualifiedName, this.queryExecutor);
         if (tableCache != null) {
            HiveMetastoreUtil.validatePartitionInformation(tableCache, partitionValMap, qualifiedName);
            Map cachedPartitionTypeInfoMap = tableCache.getPartitionTypeInfo();
            Iterator var17 = cachedPartitionTypeInfoMap.entrySet().iterator();

            while(var17.hasNext()) {
               Map.Entry cachedPartitionTypeInfo = (Map.Entry)var17.next();
               String partitionName = (String)cachedPartitionTypeInfo.getKey();
               HiveTypeInfo expectedTypeInfo = (HiveTypeInfo)cachedPartitionTypeInfo.getValue();
               HiveTypeInfo actualTypeInfo = (HiveTypeInfo)this.partitionTypeInfo.get(partitionName);
               if (!expectedTypeInfo.equals(actualTypeInfo)) {
                  throw new HiveStageCheckedException(com.streamsets.pipeline.stage.lib.hive.Errors.HIVE_28, new Object[]{partitionName, qualifiedName, expectedTypeInfo.toString(), actualTypeInfo.toString()});
               }
            }

            var17 = recordStructure.keySet().iterator();

            while(var17.hasNext()) {
               String columnName = (String)var17.next();
               if (cachedPartitionTypeInfoMap.containsKey(columnName)) {
                  throw new HiveStageCheckedException(com.streamsets.pipeline.stage.lib.hive.Errors.HIVE_40, new Object[]{columnName});
               }
            }
         }

         AvroSchemaInfoCacheSupport.AvroSchemaInfo schemaCache = (AvroSchemaInfoCacheSupport.AvroSchemaInfo)HiveMetastoreUtil.getCacheInfo(this.cache, HMSCacheType.AVRO_SCHEMA_INFO, qualifiedName, this.queryExecutor);
         boolean schemaDrift = false;
         LinkedHashMap finalStructure;
         if (tableCache != null) {
            finalStructure = new LinkedHashMap();
            finalStructure.putAll(tableCache.getColumnTypeInfo());
            LinkedHashMap columnDiff = tableCache.getDiff(recordStructure);
            if (!columnDiff.isEmpty()) {
               LOG.trace("Detected drift for table {} - new columns: {}", qualifiedName, StringUtils.join(columnDiff.keySet(), ","));
               schemaDrift = true;
               finalStructure.putAll(columnDiff);
            }
         } else {
            LOG.trace("{} is a new table", qualifiedName);
            schemaDrift = true;
            finalStructure = recordStructure;
         }

         String avroSchema;
         if (schemaDrift) {
            avroSchema = HiveMetastoreUtil.generateAvroSchema(finalStructure, qualifiedName);
            LOG.trace("Schema Drift. Generated new Avro schema for table {}: {}", qualifiedName, avroSchema);
            Map metadataHeaderAttributeMap = new LinkedHashMap();
            if (this.metadataHeadersToAddExist) {
               metadataHeaderAttributeMap = this.generateResolvedHeaderAttributeMap(this.metadataHeaderAttributeConfigs, variables);
            }

            this.handleSchemaChange(dbName, tableName, recordStructure, targetPath, avroSchema, batchMaker, qualifiedName, tableCache, schemaCache, (Map)metadataHeaderAttributeMap);
         } else if (schemaCache == null) {
            avroSchema = HiveMetastoreUtil.generateAvroSchema(finalStructure, qualifiedName);
            LOG.trace("Cold Start. Generated new Avro schema for table {}: {}", qualifiedName, avroSchema);
            this.updateAvroCache(schemaCache, avroSchema, qualifiedName);
         } else {
            avroSchema = schemaCache.getSchema();
         }

         if (this.partitioned) {
            PartitionInfoCacheSupport.PartitionInfo pCache = (PartitionInfoCacheSupport.PartitionInfo)HiveMetastoreUtil.getCacheInfo(this.cache, HMSCacheType.PARTITION_VALUE_INFO, qualifiedName, this.queryExecutor);
            PartitionInfoCacheSupport.PartitionValues partitionValues = new PartitionInfoCacheSupport.PartitionValues(partitionValMap);
            if (pCache != null) {
               if (schemaDrift) {
                  pCache.setAllPartitionsToBeRolled();
               }

               if (pCache.shouldRoll(partitionValues)) {
                  schemaDrift = true;
               }
            }

            targetPath = targetPath + partitionStr;
            Map diff = this.detectNewPartition(partitionValues, pCache, targetPath);
            if (diff != null) {
               Map partitionMetadataHeaderAttributeMap = new LinkedHashMap();
               if (this.metadataHeadersToAddExist) {
                  partitionMetadataHeaderAttributeMap = this.generateResolvedHeaderAttributeMap(this.metadataHeaderAttributeConfigs, variables);
               }

               this.handleNewPartition(partitionValMap, pCache, dbName, tableName, targetPath, this.externalTable, batchMaker, qualifiedName, diff, (Map)partitionMetadataHeaderAttributeMap);
            }
         }

         if (this.dataFormat == HMPDataFormat.PARQUET) {
            targetPath = targetPath + "/.avro";
         }

         this.changeRecordFieldToLowerCase(record);
         updateRecordForHDFS(record, schemaDrift, avroSchema, targetPath);
         batchMaker.addRecord(record, new String[]{this.hdfsLane});
      } catch (HiveStageCheckedException var24) {
         LOG.error("Error happened when processing record", var24);
         LOG.trace("Record that caused the error: {}", record.toString());
         this.errorRecordHandler.onError(new OnRecordErrorException(record, var24.getErrorCode(), var24.getParams()));
      }

   }

   private void validateNames(String dbName, String tableName) throws HiveStageCheckedException {
      if (!HiveMetastoreUtil.validateObjectName(dbName)) {
         throw new HiveStageCheckedException(Errors.HIVE_METADATA_03, new Object[]{"dbNameEL", dbName});
      } else if (tableName.isEmpty()) {
         throw new HiveStageCheckedException(Errors.HIVE_METADATA_02, new Object[]{this.tableEL});
      } else if (!HiveMetastoreUtil.validateObjectName(tableName)) {
         throw new HiveStageCheckedException(Errors.HIVE_METADATA_03, new Object[]{"tableNameEL", tableName});
      }
   }

   @VisibleForTesting
   Record generateSchemaChangeRecord(String database, String tableName, LinkedHashMap columnList, LinkedHashMap partitionTypeList, String location, String avroSchema, Map metadataHeaderAttributes) throws HiveStageCheckedException {
      Record metadataRecord = ((Processor.Context)this.getContext()).createRecord("Table Metadata Record" + UUID.randomUUID().toString());
      Field metadataField = HiveMetastoreUtil.newSchemaMetadataFieldBuilder(database, tableName, columnList, partitionTypeList, !this.externalTable, location, avroSchema, this.dataFormat);
      metadataRecord.set(metadataField);
      Iterator var10 = metadataHeaderAttributes.entrySet().iterator();

      while(var10.hasNext()) {
         Map.Entry entry = (Map.Entry)var10.next();
         metadataRecord.getHeader().setAttribute((String)entry.getKey(), (String)entry.getValue());
      }

      return metadataRecord;
   }

   private void handleSchemaChange(String dbName, String tableName, LinkedHashMap recordStructure, String targetDir, String avroSchema, BatchMaker batchMaker, String qualifiedName, TypeInfoCacheSupport.TypeInfo tableCache, AvroSchemaInfoCacheSupport.AvroSchemaInfo schemaCache, Map metadataHeaderAttributes) throws StageException {
      Record r = this.generateSchemaChangeRecord(dbName, tableName, recordStructure, this.partitionTypeInfo, targetDir, avroSchema, metadataHeaderAttributes);
      batchMaker.addRecord(r, new String[]{this.hmsLane});
      if (tableCache != null) {
         tableCache.updateState(recordStructure);
      } else {
         this.cache.put(HMSCacheType.TYPE_INFO, qualifiedName, new TypeInfoCacheSupport.TypeInfo(recordStructure, this.partitionTypeInfo));
      }

      this.updateAvroCache(schemaCache, avroSchema, qualifiedName);
   }

   private Map detectNewPartition(PartitionInfoCacheSupport.PartitionValues partitionValues, PartitionInfoCacheSupport.PartitionInfo pCache, String location) throws StageException {
      Map partitionInfoDiff = new HashMap();
      partitionInfoDiff.put(partitionValues, location);
      Map partitionInfoDiff = pCache != null ? pCache.getDiff((Map)partitionInfoDiff) : partitionInfoDiff;
      return (Map)(pCache != null && ((Map)partitionInfoDiff).isEmpty() ? null : partitionInfoDiff);
   }

   @VisibleForTesting
   LinkedHashMap getPartitionValuesFromRecord(ELVars variables) throws StageException {
      LinkedHashMap values = new LinkedHashMap();
      Iterator var3 = this.partitionConfigList.iterator();

      while(var3.hasNext()) {
         PartitionConfig pName = (PartitionConfig)var3.next();
         String ret = HiveMetastoreUtil.resolveEL(this.elEvals.partitionValueELEval, variables, pName.valueEL);
         if (ret == null || ret.isEmpty()) {
            throw new HiveStageCheckedException(Errors.HIVE_METADATA_02, new Object[]{pName.valueEL});
         }

         if (HiveMetastoreUtil.hasUnsupportedChar(ret)) {
            throw new HiveStageCheckedException(Errors.HIVE_METADATA_10, new Object[]{pName.valueEL, ret});
         }

         values.put(pName.name.toLowerCase(), ret);
      }

      return values;
   }

   @VisibleForTesting
   Record generateNewPartitionRecord(String database, String tableName, LinkedHashMap partitionList, String location, boolean customLocation, Map metadataHeaderAttributes) throws StageException {
      Record metadataRecord = ((Processor.Context)this.getContext()).createRecord("Partition Metadata Record" + UUID.randomUUID().toString());
      Field metadataField = HiveMetastoreUtil.newPartitionMetadataFieldBuilder(database, tableName, partitionList, location, customLocation, this.dataFormat);
      metadataRecord.set(metadataField);
      Iterator var9 = metadataHeaderAttributes.entrySet().iterator();

      while(var9.hasNext()) {
         Map.Entry entry = (Map.Entry)var9.next();
         metadataRecord.getHeader().setAttribute((String)entry.getKey(), (String)entry.getValue());
      }

      return metadataRecord;
   }

   private void handleNewPartition(LinkedHashMap partitionValMap, PartitionInfoCacheSupport.PartitionInfo pCache, String database, String tableName, String location, boolean customLocation, BatchMaker batchMaker, String qualifiedName, Map diff, Map metadataHeaderAttributes) throws StageException {
      Record r = this.generateNewPartitionRecord(database, tableName, partitionValMap, location, customLocation, metadataHeaderAttributes);
      batchMaker.addRecord(r, new String[]{this.hmsLane});
      if (pCache != null) {
         pCache.updateState(diff);
      } else {
         this.cache.put(HMSCacheType.PARTITION_VALUE_INFO, qualifiedName, new PartitionInfoCacheSupport.PartitionInfo(diff, this.queryExecutor, qualifiedName));
      }

   }

   private void updateAvroCache(AvroSchemaInfoCacheSupport.AvroSchemaInfo avroCache, String newState, String qualifiedName) throws StageException {
      if (avroCache != null) {
         avroCache.updateState(newState);
      } else {
         this.cache.put(HMSCacheType.AVRO_SCHEMA_INFO, qualifiedName, new AvroSchemaInfoCacheSupport.AvroSchemaInfo(newState));
      }

   }

   @VisibleForTesting
   static void updateRecordForHDFS(Record record, boolean roll, String avroSchema, String location) {
      if (roll) {
         record.getHeader().setAttribute("roll", "true");
      }

      record.getHeader().setAttribute("avroSchema", avroSchema);
      record.getHeader().setAttribute("targetDirectory", location);
      LOG.trace("Record {} will be stored in {} path: roll({}), avro schema: {}", new Object[]{record.getHeader().getSourceId(), location, roll, avroSchema});
   }

   private Map generateResolvedHeaderAttributeMap(Map metadataHeaderAttributeConfigs, ELVars variables) throws ELEvalException {
      Map resultMap = new LinkedHashMap();
      Iterator var4 = metadataHeaderAttributeConfigs.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry entry = (Map.Entry)var4.next();
         String attributeNameExpression = (String)entry.getKey();
         String nameResult = HiveMetastoreUtil.resolveEL(this.elEvals.metadataHeaderAttributeEL, variables, attributeNameExpression);
         if (!nameResult.isEmpty()) {
            String attributeValueExpression = (String)entry.getValue();
            String valueResult = HiveMetastoreUtil.resolveEL(this.elEvals.metadataHeaderAttributeEL, variables, attributeValueExpression);
            resultMap.put(nameResult, valueResult);
         }
      }

      return resultMap;
   }

   private static class HiveMetadataProcessorELEvals {
      private ELEval dbNameELEval;
      private ELEval tableNameELEval;
      private ELEval partitionValueELEval;
      private ELEval tablePathTemplateELEval;
      private ELEval timeDriverElEval;
      private ELEval partitionPathTemplateELEval;
      private ELEval scaleEL;
      private ELEval precisionEL;
      private ELEval commentEL;
      private ELEval metadataHeaderAttributeEL;

      private HiveMetadataProcessorELEvals() {
      }

      public void init(Stage.Context context) {
         this.dbNameELEval = context.createELEval("dbNameEL");
         this.tableNameELEval = context.createELEval("tableNameEL");
         this.partitionValueELEval = context.createELEval("valueEL");
         this.tablePathTemplateELEval = context.createELEval("tablePathTemplate");
         this.partitionPathTemplateELEval = context.createELEval("partitionPathTemplate");
         this.timeDriverElEval = context.createELEval("timeDriver");
         this.scaleEL = context.createELEval("scaleExpression");
         this.precisionEL = context.createELEval("precisionExpression");
         this.commentEL = context.createELEval("commentExpression");
         this.metadataHeaderAttributeEL = context.createELEval("metadataHeaderAttributeConfigs");
      }

      // $FF: synthetic method
      HiveMetadataProcessorELEvals(Object x0) {
         this();
      }
   }
}
