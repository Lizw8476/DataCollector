package com.streamsets.pipeline.hbase.api.impl;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.hbase.api.HBaseConnectionHelper;
import com.streamsets.pipeline.hbase.api.HBaseProducer;
import com.streamsets.pipeline.hbase.api.common.Errors;
import com.streamsets.pipeline.hbase.api.common.FieldConversionException;
import com.streamsets.pipeline.hbase.api.common.producer.ColumnInfo;
import com.streamsets.pipeline.hbase.api.common.producer.Groups;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseColumn;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.hbase.api.common.producer.StorageType;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.util.JsonUtil;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.hadoop.hbase.client.Put;
import org.apache.hadoop.hbase.util.Bytes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractHBaseProducer implements HBaseProducer {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractHBaseProducer.class);
   protected Stage.Context context;
   protected HBaseConnectionHelper hbaseConnectionHelper;
   protected final HBaseConnectionConfig hBaseConnectionConfig;
   protected ErrorRecordHandler errorRecordHandler;
   protected Date batchTime;

   public AbstractHBaseProducer(Stage.Context context, AbstractHBaseConnectionHelper hbaseConnectionHelper, HBaseConnectionConfig hBaseConnectionConfig, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.hbaseConnectionHelper = hbaseConnectionHelper;
      this.hBaseConnectionConfig = hBaseConnectionConfig;
      this.errorRecordHandler = errorRecordHandler;
   }

   public abstract void writeRecordsInHBase(Batch var1, StorageType var2, String var3, String var4, Map var5, boolean var6, boolean var7, boolean var8) throws StageException;

   public abstract void destroyTable();

   public abstract void createTable(String var1) throws InterruptedException, IOException;

   public abstract void checkHBaseAvailable(List var1);

   protected abstract void addCell(Put var1, byte[] var2, byte[] var3, Date var4, byte[] var5);

   public HBaseConnectionHelper getHBaseConnectionHelper() {
      return this.hbaseConnectionHelper;
   }

   protected Stage.Context getContext() {
      return this.context;
   }

   private static void validateRootLevelType(Record record) throws OnRecordErrorException {
      Iterator var1 = record.getEscapedFieldPaths().iterator();

      while(var1.hasNext()) {
         String fieldPath = (String)var1.next();
         if (fieldPath.isEmpty()) {
            Field.Type type = record.get(fieldPath).getType();
            if (type != Type.MAP && type != Type.LIST_MAP) {
               throw new OnRecordErrorException(record, Errors.HBASE_29, new Object[]{type});
            }
            break;
         }
      }

   }

   protected byte[] getBytesForRowKey(Record record, StorageType rowKeyStorageType, String hbaseRowKey) throws OnRecordErrorException {
      Field field = record.get(hbaseRowKey);
      if (field == null) {
         throw new OnRecordErrorException(record, Errors.HBASE_27, new Object[]{hbaseRowKey});
      } else {
         byte[] value;
         if (rowKeyStorageType == StorageType.TEXT) {
            value = Bytes.toBytes(field.getValueAsString());
         } else {
            value = this.convertToBinary(field, record);
         }

         if (value.length == 0) {
            throw new OnRecordErrorException(record, Errors.HBASE_35, new Object[0]);
         } else {
            return value;
         }
      }
   }

   private byte[] convertToBinary(Field field, Record record) throws OnRecordErrorException {
      byte[] value;
      switch (field.getType()) {
         case BOOLEAN:
            value = Bytes.toBytes(field.getValueAsBoolean());
            break;
         case BYTE:
            value = Bytes.toBytes((short)field.getValueAsByte());
            break;
         case BYTE_ARRAY:
            value = field.getValueAsByteArray();
            break;
         case CHAR:
            value = Bytes.toBytes(field.getValueAsChar());
            break;
         case DATE:
            throw new OnRecordErrorException(record, Errors.HBASE_12, new Object[]{Type.DATE.name(), StorageType.BINARY.name()});
         case TIME:
            throw new OnRecordErrorException(record, Errors.HBASE_12, new Object[]{Type.TIME.name(), StorageType.BINARY.name()});
         case DATETIME:
            throw new OnRecordErrorException(record, Errors.HBASE_12, new Object[]{Type.DATETIME.name(), StorageType.BINARY.name()});
         case DECIMAL:
            value = Bytes.toBytes(field.getValueAsDecimal());
            break;
         case DOUBLE:
            value = Bytes.toBytes(field.getValueAsDouble());
            break;
         case FLOAT:
            value = Bytes.toBytes(field.getValueAsFloat());
            break;
         case INTEGER:
            value = Bytes.toBytes(field.getValueAsInteger());
            break;
         case LIST:
            throw new OnRecordErrorException(record, Errors.HBASE_12, new Object[]{Type.LIST.name(), StorageType.BINARY.name()});
         case LIST_MAP:
            throw new OnRecordErrorException(record, Errors.HBASE_12, new Object[]{Type.LIST_MAP.name(), StorageType.BINARY.name()});
         case LONG:
            value = Bytes.toBytes(field.getValueAsLong());
            break;
         case MAP:
            throw new OnRecordErrorException(Errors.HBASE_12, new Object[]{Type.MAP.name(), StorageType.BINARY.name(), record});
         case SHORT:
            value = Bytes.toBytes(field.getValueAsShort());
            break;
         case STRING:
            throw new OnRecordErrorException(record, Errors.HBASE_12, new Object[]{Type.STRING.name(), StorageType.BINARY.name()});
         default:
            throw new FieldConversionException("This shouldn't happen: Conversion not defined for " + field.toString());
      }

      return value;
   }

   private byte[] getBytesForValue(Record record, String fieldPath, StorageType storageType, boolean ignoreMissingField) throws OnRecordErrorException {
      StorageType columnStorageType = storageType;
      Field field = record.get(fieldPath);
      if (field != null && field.getValue() != null) {
         if (storageType == null) {
            columnStorageType = this.getColumnStorageType(field.getType());
         }

         byte[] value;
         if (columnStorageType == StorageType.TEXT) {
            if (field.getType() == Type.BYTE_ARRAY || field.getType() == Type.MAP || field.getType() == Type.LIST_MAP || field.getType() == Type.LIST) {
               throw new OnRecordErrorException(record, Errors.HBASE_12, new Object[]{field.getType(), StorageType.TEXT.name()});
            }

            value = Bytes.toBytes(field.getValueAsString());
         } else if (columnStorageType == StorageType.JSON_STRING) {
            if (field.getType() != Type.MAP && field.getType() != Type.LIST && field.getType() != Type.LIST_MAP) {
               throw new OnRecordErrorException(record, Errors.HBASE_12, new Object[]{field.getType(), StorageType.JSON_STRING.name()});
            }

            try {
               value = JsonUtil.jsonRecordToBytes((ContextExtensions)this.getContext(), record, field);
            } catch (StageException var9) {
               throw new OnRecordErrorException(record, Errors.HBASE_31, new Object[]{field.getType(), StorageType.JSON_STRING.getLabel(), var9});
            }
         } else {
            value = this.convertToBinary(field, record);
         }

         return value;
      } else if (!ignoreMissingField) {
         throw new OnRecordErrorException(record, Errors.HBASE_25, new Object[]{fieldPath});
      } else {
         return new byte[0];
      }
   }

   public void validateQuorumConfigs(List issues) {
      HBaseConnectionHelper.validateQuorumConfigs(issues, this.getContext(), Groups.HBASE.name(), this.hBaseConnectionConfig.zookeeperQuorum, this.hBaseConnectionConfig.zookeeperParentZNode, this.hBaseConnectionConfig.clientPort);
   }

   private StorageType getColumnStorageType(Field.Type fieldType) {
      StorageType storageType;
      switch (fieldType) {
         case BOOLEAN:
         case BYTE:
         case CHAR:
         case DATE:
         case TIME:
         case DATETIME:
         case DECIMAL:
         case DOUBLE:
         case FLOAT:
         case INTEGER:
         case LONG:
         case SHORT:
         case STRING:
            storageType = StorageType.TEXT;
            break;
         case BYTE_ARRAY:
            storageType = StorageType.BINARY;
            break;
         case LIST:
         case LIST_MAP:
         case MAP:
            storageType = StorageType.JSON_STRING;
            break;
         default:
            throw new FieldConversionException(Utils.format("Conversion not defined for: {} ", new Object[]{fieldType}));
      }

      return storageType;
   }

   public Date getRecordTime(Record record, String timeDriver) throws OnRecordErrorException {
      if (timeDriver.trim().isEmpty()) {
         return new Date(System.currentTimeMillis());
      } else {
         try {
            ELVars variables = this.getContext().createELVars();
            TimeNowEL.setTimeNowInContext(variables, this.getBatchTime());
            RecordEL.setRecordInContext(variables, record);
            return (Date)this.getContext().createELEval("timeDriver").eval(variables, timeDriver, Date.class);
         } catch (ELEvalException var4) {
            throw new OnRecordErrorException(Errors.HBASE_34, new Object[]{var4});
         }
      }
   }

   private void doExplicitFieldMapping(Put p, Record record, String timeDriver, Map columnMappings, boolean ignoreMissingField) throws OnRecordErrorException {
      Date recordTime = this.getRecordTime(record, timeDriver);
      Iterator var7 = columnMappings.entrySet().iterator();

      while(var7.hasNext()) {
         Map.Entry mapEntry = (Map.Entry)var7.next();
         HBaseColumn hbaseColumn = ((ColumnInfo)mapEntry.getValue()).hbaseColumn;
         byte[] value = this.getBytesForValue(record, (String)mapEntry.getKey(), ((ColumnInfo)mapEntry.getValue()).storageType, ignoreMissingField);
         this.addCell(p, (byte[])hbaseColumn.getCf().get(), (byte[])hbaseColumn.getQualifier().get(), recordTime, value);
      }

   }

   private void doImplicitFieldMapping(Put p, Record record, StringBuilder errorMsgBuilder, Set explicitFields, String timeDriver, boolean ignoreMissingField, boolean ignoreInvalidColumn, String hbaseRowKey) throws OnRecordErrorException {
      validateRootLevelType(record);
      Date recordTime = this.getRecordTime(record, timeDriver);
      Iterator var10 = record.getEscapedFieldPaths().iterator();

      while(true) {
         while(true) {
            String fieldPath;
            do {
               do {
                  do {
                     if (!var10.hasNext()) {
                        return;
                     }

                     fieldPath = (String)var10.next();
                  } while(fieldPath.isEmpty());
               } while(fieldPath.equals(hbaseRowKey));
            } while(explicitFields.contains(fieldPath));

            String fieldPathColumn = fieldPath;
            if (fieldPath.charAt(0) == '/') {
               fieldPathColumn = fieldPath.substring(1);
            }

            HBaseColumn hbaseColumn = this.hbaseConnectionHelper.getColumn(fieldPathColumn.replace("'", ""));
            if (hbaseColumn.getCf().isPresent() && hbaseColumn.getQualifier().isPresent()) {
               byte[] value = this.getBytesForValue(record, fieldPath, null, ignoreMissingField);
               this.addCell(p, (byte[])hbaseColumn.getCf().get(), (byte[])hbaseColumn.getQualifier().get(), recordTime, value);
            } else {
               if (!ignoreInvalidColumn) {
                  throw new OnRecordErrorException(record, Errors.HBASE_28, new Object[]{fieldPathColumn, ':'});
               }

               String errorMessage = Utils.format(Errors.HBASE_28.getMessage(), new Object[]{fieldPathColumn, ':'});
               LOG.warn(errorMessage);
               errorMsgBuilder.append(errorMessage);
            }
         }
      }
   }

   protected Put getHBasePut(Record record, byte[] rowKeyBytes, String timeDriver, Map columnMappings, boolean ignoreMissingField, boolean implicitFieldMapping, boolean ignoreInvalidColumn, String hbaseRowKey) throws OnRecordErrorException {
      Put p = new Put(rowKeyBytes);
      this.doExplicitFieldMapping(p, record, timeDriver, columnMappings, ignoreMissingField);
      if (implicitFieldMapping) {
         StringBuilder errorMsgBuilder = new StringBuilder();
         this.doImplicitFieldMapping(p, record, errorMsgBuilder, columnMappings.keySet(), timeDriver, ignoreMissingField, ignoreInvalidColumn, hbaseRowKey);
         if (p.isEmpty()) {
            throw new OnRecordErrorException(record, Errors.HBASE_30, new Object[]{errorMsgBuilder.toString()});
         }
      }

      return p;
   }

   public Date setBatchTime() {
      this.batchTime = new Date();
      return this.batchTime;
   }

   private Date getBatchTime() {
      return this.batchTime;
   }
}
