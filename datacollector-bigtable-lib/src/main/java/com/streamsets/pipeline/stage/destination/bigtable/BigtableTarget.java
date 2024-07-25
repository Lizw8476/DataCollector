package com.streamsets.pipeline.stage.destination.bigtable;

import com.google.cloud.bigtable.hbase.BigtableConfiguration;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.hadoop.hbase.HColumnDescriptor;
import org.apache.hadoop.hbase.HTableDescriptor;
import org.apache.hadoop.hbase.TableName;
import org.apache.hadoop.hbase.client.Admin;
import org.apache.hadoop.hbase.client.Connection;
import org.apache.hadoop.hbase.client.Put;
import org.apache.hadoop.hbase.client.Table;
import org.apache.hadoop.hbase.util.Bytes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BigtableTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(BigtableTarget.class);
   private static final String GOOGLE_CREDENTIALS = "GOOGLE_APPLICATION_CREDENTIALS";
   private static final String REGEX = "[_a-zA-Z0-9][-_.a-zA-Z0-9]*";
   private static final String CONFIG = "CONFIG";
   private static final String COLUMN_FAMILY = "Column Family";
   private static final String FIELD_PATH = "Field Path";
   private static final Pattern fieldNameRegex = Pattern.compile("[_a-zA-Z0-9][-_.a-zA-Z0-9]*");
   private BigtableConfigBean conf;
   private Connection connection;
   private Table table;
   private int rowKeySize = -1;
   private long timeStamp = 0L;
   private Map destinationNames = new HashMap();
   private ErrorRecordHandler errorRecordHandler;

   public BigtableTarget(BigtableConfigBean conf) {
      this.conf = conf;
   }

   private void verifyBothParts(BigtableFieldMapping fld, String colFam, String qual, List issues) {
      if (fieldNameRegex.matcher(colFam).matches() && fieldNameRegex.matcher(qual).matches()) {
         if (this.conf.explicitFieldMapping) {
            this.destinationNames.put(fld.column, new ColumnAndQualifier(colFam, qual));
         } else if (this.conf.columnFamily.isEmpty()) {
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Column Family", Errors.BIGTABLE_06, new Object[]{fld.column}));
         } else {
            this.destinationNames.put(fld.column, new ColumnAndQualifier(this.conf.columnFamily, qual));
         }
      } else {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Column Family", Errors.BIGTABLE_16, new Object[]{qual}));
      }

   }

   private void verify1Part(String qual, List issues) {
      if (this.conf.columnFamily.isEmpty()) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Field Path", Errors.BIGTABLE_06, new Object[]{qual}));
      } else if (fieldNameRegex.matcher(qual).matches()) {
         this.destinationNames.put(qual, new ColumnAndQualifier(this.conf.columnFamily, qual));
      } else {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Field Path", Errors.BIGTABLE_16, new Object[]{qual}));
      }

   }

   private void verifyColumnFamilyAndQualifiers(List issues) {
      if (this.conf.fieldColumnMapping.isEmpty()) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Field Path", Errors.BIGTABLE_24, new Object[0]));
      } else {
         Iterator var2 = this.conf.fieldColumnMapping.iterator();

         while(var2.hasNext()) {
            BigtableFieldMapping f = (BigtableFieldMapping)var2.next();
            String[] parts = f.column.split(":");
            if (parts.length == 2) {
               this.verifyBothParts(f, parts[0], parts[1], issues);
            } else if (parts.length == 1) {
               this.verify1Part(parts[0], issues);
            } else {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Field Path", Errors.BIGTABLE_16, new Object[]{f.column}));
            }
         }

      }
   }

   private Set uniqueColumnFamilies() {
      HashMap temp = new HashMap();
      if (!this.conf.columnFamily.isEmpty()) {
         temp.put(this.conf.columnFamily, this.conf.columnFamily);
      }

      Iterator var2 = this.destinationNames.values().iterator();

      while(var2.hasNext()) {
         ColumnAndQualifier p = (ColumnAndQualifier)var2.next();
         temp.put(new String(p.columnFamily), new String(p.columnFamily));
      }

      return temp.keySet();
   }

   private Connection connectToBigtable(List issues) {
      try {
         Connection conn = BigtableConfiguration.connect(this.conf.bigtableProjectID, this.conf.bigtableInstanceID);
         return conn;
      } catch (Exception var4) {
         LOG.error(Errors.BIGTABLE_01.getMessage(), new Object[]{this.conf.bigtableProjectID, var4.toString(), var4});
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "CONFIG", Errors.BIGTABLE_01, new Object[]{this.conf.bigtableProjectID, var4.toString()}));
         return null;
      }
   }

   private Admin setUpAdmin(Connection connection, List issues) {
      Admin admin = null;

      try {
         admin = connection.getAdmin();
      } catch (Exception var5) {
         LOG.error(Errors.BIGTABLE_02.getMessage(), var5.toString(), var5);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "CONFIG", Errors.BIGTABLE_02, new Object[]{var5.toString()}));
      }

      return admin;
   }

   private Table setUpTable(Connection connection, List issues) {
      Table tab = null;

      try {
         tab = connection.getTable(TableName.valueOf(this.conf.tableName));
      } catch (Exception var5) {
         LOG.info(Errors.BIGTABLE_19.getMessage(), new Object[]{this.conf.tableName, var5.toString(), var5});
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "CONFIG", Errors.BIGTABLE_19, new Object[]{this.conf.tableName, var5.toString()}));
      }

      return tab;
   }

   private void checkEnvironment(List issues) {
      Map vars = System.getenv();
      if (!vars.containsKey("GOOGLE_APPLICATION_CREDENTIALS") || ((String)vars.get("GOOGLE_APPLICATION_CREDENTIALS")).isEmpty() || !Files.exists(Paths.get((String)vars.get("GOOGLE_APPLICATION_CREDENTIALS")), new LinkOption[0])) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "CONFIG", Errors.BIGTABLE_07, new Object[]{vars.get("GOOGLE_APPLICATION_CREDENTIALS"), "GOOGLE_APPLICATION_CREDENTIALS"}));
      }

   }

   private void createTable(Admin admin, List issues) {
      if (this.conf.createTableAndColumnFamilies) {
         try {
            HTableDescriptor descriptor = new HTableDescriptor(TableName.valueOf(this.conf.tableName));
            admin.createTable(descriptor);
         } catch (IOException var4) {
            LOG.info(Errors.BIGTABLE_18.getMessage(), new Object[]{this.conf.tableName, var4.toString(), var4});
            issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "CONFIG", Errors.BIGTABLE_18, new Object[]{this.conf.tableName, var4.toString()}));
         }
      } else {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "CONFIG", Errors.BIGTABLE_22, new Object[]{this.conf.tableName}));
      }

   }

   private void checkRowKeyComponents(List issues) {
      if (this.conf.createCompositeRowKey) {
         Iterator var2 = this.conf.rowKeyColumnMapping.iterator();

         while(var2.hasNext()) {
            BigtableRowKeyMapping rowKeyMap = (BigtableRowKeyMapping)var2.next();
            if ("".equals(rowKeyMap.rowKeyComponent)) {
               issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Row Key", Errors.BIGTABLE_09, new Object[]{rowKeyMap.rowKeyComponent}));
            }
         }
      } else if (this.conf.singleColumnRowKey == null) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Row Key", Errors.BIGTABLE_11, new Object[]{""}));
      }

   }

   protected List init() {
      List issues = super.init();
      if (this.conf.timeBasis == TimeBasis.PIPELINE_START) {
         this.timeStamp = System.currentTimeMillis();
      }

      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.checkEnvironment(issues);
      this.checkRowKeyComponents(issues);
      this.verifyColumnFamilyAndQualifiers(issues);
      if (this.conf.timeBasis == TimeBasis.FROM_RECORD && "".equals(this.conf.timeStampField)) {
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Time Basis", Errors.BIGTABLE_03, new Object[0]));
      }

      if (!issues.isEmpty()) {
         return issues;
      } else {
         this.connection = this.connectToBigtable(issues);
         if (this.connection != null && issues.isEmpty()) {
            Admin admin = this.setUpAdmin(this.connection, issues);
            if (admin != null && issues.isEmpty()) {
               try {
                  if (!admin.isTableAvailable(TableName.valueOf(this.conf.tableName))) {
                     this.createTable(admin, issues);
                  }
               } catch (IOException var7) {
                  LOG.info(Errors.BIGTABLE_17.getMessage(), var7.toString(), var7);
                  issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Table Name", Errors.BIGTABLE_17, new Object[]{var7.toString()}));
               }

               this.table = this.setUpTable(this.connection, issues);
               if (!issues.isEmpty()) {
                  return issues;
               } else {
                  Iterator var3 = this.uniqueColumnFamilies().iterator();

                  while(var3.hasNext()) {
                     String family = (String)var3.next();

                     try {
                        if (!this.table.getTableDescriptor().hasFamily(family.getBytes())) {
                           if (this.conf.createTableAndColumnFamilies) {
                              this.createColumnFamily(admin, family, issues);
                           } else {
                              LOG.info(Errors.BIGTABLE_04.getMessage(), family);
                              issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Column Family", Errors.BIGTABLE_04, new Object[]{family}));
                           }
                        }
                     } catch (IOException var6) {
                        LOG.info(Errors.BIGTABLE_05.getMessage(), new Object[]{this.conf.tableName, var6.toString(), var6});
                        issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Column Family", Errors.BIGTABLE_05, new Object[]{var6.toString()}));
                     }
                  }

                  return issues;
               }
            } else {
               return issues;
            }
         } else {
            return issues;
         }
      }
   }

   private void createColumnFamily(Admin admin, String family, List issues) {
      try {
         admin.addColumn(TableName.valueOf(this.conf.tableName), new HColumnDescriptor(family));
      } catch (Exception var5) {
         LOG.info(Errors.BIGTABLE_17.getMessage(), var5.toString(), var5);
         issues.add(((Target.Context)this.getContext()).createConfigIssue(Groups.BIGTABLE.name(), "Column Family", Errors.BIGTABLE_17, new Object[]{var5.toString()}));
      }

   }

   private byte[] buildRowKey(Record rec) throws StageException {
      if (!this.conf.createCompositeRowKey) {
         Field f = rec.get(this.conf.singleColumnRowKey);
         if (f == null) {
            this.errorRecordHandler.onError(new OnRecordErrorException(rec, Errors.BIGTABLE_11, new Object[]{this.conf.singleColumnRowKey}));
            return new byte[0];
         } else {
            return f.getType() == Type.STRING ? f.getValueAsString().getBytes() : this.convertToBinary(f, rec);
         }
      } else {
         if (this.rowKeySize == -1) {
            this.rowKeySize = 0;
            Iterator var2 = this.conf.rowKeyColumnMapping.iterator();

            while(var2.hasNext()) {
               BigtableRowKeyMapping component = (BigtableRowKeyMapping)var2.next();
               Field field = rec.get(component.rowKeyComponent);
               if (field == null) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(rec, Errors.BIGTABLE_10, new Object[]{component.rowKeyComponent}));
                  return new byte[0];
               }

               if (field.getType() == Type.STRING) {
                  this.rowKeySize += component.columnWidth;
               } else {
                  this.rowKeySize += this.convertToBinary(field, rec).length;
               }
            }
         }

         byte[] rowKey = new byte[this.rowKeySize];
         int offset = 0;
         Iterator var11 = this.conf.rowKeyColumnMapping.iterator();

         while(var11.hasNext()) {
            BigtableRowKeyMapping component = (BigtableRowKeyMapping)var11.next();
            Field field = rec.get(component.rowKeyComponent);
            if (field == null || "".equals(field.getValueAsString())) {
               this.errorRecordHandler.onError(new OnRecordErrorException(rec, Errors.BIGTABLE_10, new Object[]{component.rowKeyComponent}));
               return new byte[0];
            }

            byte[] ba;
            if (field.getType() == Type.STRING) {
               ba = Arrays.copyOf(field.getValueAsString().getBytes(), component.columnWidth);
               System.arraycopy(ba, 0, rowKey, offset, component.columnWidth);
               offset += component.columnWidth;
            } else {
               ba = this.convertToBinary(field, rec);
               System.arraycopy(ba, 0, rowKey, offset, ba.length);
               offset += ba.length;
            }
         }

         return rowKey;
      }
   }

   private byte[] convertValue(BigtableFieldMapping map, Field field, Record rec) throws StageException {
      try {
         return map.storageType.equals(BigtableStorageType.TEXT) ? this.getBytesForValue(field, rec, map.storageType) : this.convertToBinary(field, rec);
      } catch (Exception var5) {
         throw new OnRecordErrorException(rec, Errors.BIGTABLE_21, new Object[]{map.source, field.getType(), map.storageType, var5});
      }
   }

   public void write(Batch batch) throws StageException {
      long counter = 0L;
      if (this.conf.timeBasis == TimeBasis.BATCH_START) {
         this.timeStamp = System.currentTimeMillis();
      }

      List theList = new ArrayList();
      Iterator recordIter = batch.getRecords();

      while(true) {
         while(true) {
            Record rec;
            byte[] rowKey;
            do {
               if (!recordIter.hasNext()) {
                  if (counter > 0L) {
                     this.commitRecords(theList);
                  }

                  return;
               }

               rec = (Record)recordIter.next();
               rowKey = this.buildRowKey(rec);
            } while(rowKey.length == 0);

            if (this.conf.timeBasis == TimeBasis.SYSTEM_TIME) {
               this.timeStamp = System.currentTimeMillis();
            } else if (this.conf.timeBasis == TimeBasis.FROM_RECORD) {
               Field f = rec.get(this.conf.timeStampField);
               if (f == null) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(rec, Errors.BIGTABLE_14, new Object[]{this.conf.timeStampField}));
                  continue;
               }

               if (f.getType() != Type.LONG) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(rec, Errors.BIGTABLE_08, new Object[]{f.getType().name(), this.conf.timeStampField}));
                  continue;
               }

               this.timeStamp = f.getValueAsLong();
            }

            Map values = new HashMap();
            int nullFields = 0;
            int cantConvert = 0;
            Iterator var11 = this.conf.fieldColumnMapping.iterator();

            while(var11.hasNext()) {
               BigtableFieldMapping f = (BigtableFieldMapping)var11.next();
               Field tempField = rec.get(f.source);
               if (tempField == null) {
                  ++nullFields;
               } else {
                  try {
                     values.put(f.source, this.convertValue(f, tempField, rec));
                  } catch (OnRecordErrorException var15) {
                     ++cantConvert;
                  }
               }
            }

            if (cantConvert > 0) {
               this.errorRecordHandler.onError(new OnRecordErrorException(rec, Errors.BIGTABLE_23, new Object[0]));
            } else {
               if (!this.conf.ignoreMissingFields) {
                  if (nullFields > 0) {
                     this.errorRecordHandler.onError(new OnRecordErrorException(rec, Errors.BIGTABLE_23, new Object[0]));
                     continue;
                  }
               } else if (nullFields == this.conf.fieldColumnMapping.size()) {
                  this.errorRecordHandler.onError(new OnRecordErrorException(rec, Errors.BIGTABLE_23, new Object[0]));
                  continue;
               }

               Put put = new Put(rowKey, this.timeStamp);
               Iterator var18 = this.conf.fieldColumnMapping.iterator();

               while(var18.hasNext()) {
                  BigtableFieldMapping f = (BigtableFieldMapping)var18.next();
                  if (values.containsKey(f.source)) {
                     theList.add(put.addColumn(((ColumnAndQualifier)this.destinationNames.get(f.column)).columnFamily, ((ColumnAndQualifier)this.destinationNames.get(f.column)).qualifier, this.timeStamp, (byte[])values.get(f.source)));
                  }
               }

               ++counter;
               if (counter >= (long)this.conf.numToBuffer) {
                  LOG.debug("Calling put for list of '{}' Records", counter);
                  this.commitRecords(theList);
                  theList.clear();
                  counter = 0L;
               }
            }
         }
      }
   }

   private void commitRecords(List theList) throws StageException {
      try {
         this.table.put(theList);
      } catch (IOException var3) {
         LOG.error(Errors.BIGTABLE_20.getMessage(), var3.toString(), var3);
         throw new StageException(Errors.BIGTABLE_20, new Object[]{var3.toString(), var3});
      }
   }

   public void destroy() {
      try {
         if (this.connection != null) {
            this.connection.close();
         }
      } catch (IOException var2) {
         LOG.error("destroy(): IOException closing connection: '{}' ", var2.toString(), var2);
      }

   }

   private byte[] getBytesForValue(Field field, Record record, BigtableStorageType columnStorageType) throws OnRecordErrorException {
      byte[] value;
      if (columnStorageType == BigtableStorageType.TEXT) {
         switch (field.getType()) {
            case BYTE_ARRAY:
            case MAP:
            case LIST_MAP:
            case LIST:
               throw new OnRecordErrorException(record, Errors.BIGTABLE_12, new Object[]{field.getType(), BigtableStorageType.TEXT.name()});
            default:
               value = Bytes.toBytes(field.getValueAsString());
         }
      } else {
         value = this.convertToBinary(field, record);
      }

      return value;
   }

   private byte[] convertToBinary(Field field, Record record) throws OnRecordErrorException {
      byte[] value;
      switch (field.getType()) {
         case BYTE_ARRAY:
            value = field.getValueAsByteArray();
            break;
         case MAP:
            throw new OnRecordErrorException(Errors.BIGTABLE_12, new Object[]{Type.MAP.name(), BigtableStorageType.BINARY.name(), record});
         case LIST_MAP:
            throw new OnRecordErrorException(record, Errors.BIGTABLE_12, new Object[]{Type.LIST_MAP.name(), BigtableStorageType.BINARY.name()});
         case LIST:
            throw new OnRecordErrorException(record, Errors.BIGTABLE_12, new Object[]{Type.LIST.name(), BigtableStorageType.BINARY.name()});
         case BOOLEAN:
            value = Bytes.toBytes(field.getValueAsBoolean());
            break;
         case BYTE:
            value = Bytes.toBytes((short)field.getValueAsByte());
            break;
         case CHAR:
            value = Bytes.toBytes(field.getValueAsChar());
            break;
         case DATE:
            throw new OnRecordErrorException(record, Errors.BIGTABLE_12, new Object[]{Type.DATE.name(), BigtableStorageType.BINARY.name()});
         case TIME:
            throw new OnRecordErrorException(record, Errors.BIGTABLE_12, new Object[]{Type.TIME.name(), BigtableStorageType.BINARY.name()});
         case DATETIME:
            throw new OnRecordErrorException(record, Errors.BIGTABLE_12, new Object[]{Type.DATETIME.name(), BigtableStorageType.BINARY.name()});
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
         case LONG:
            value = Bytes.toBytes(field.getValueAsLong());
            break;
         case SHORT:
            value = Bytes.toBytes(field.getValueAsShort());
            break;
         case STRING:
            throw new OnRecordErrorException(record, Errors.BIGTABLE_12, new Object[]{Type.STRING.name(), BigtableStorageType.BINARY.name()});
         default:
            throw new OnRecordErrorException(record, Errors.BIGTABLE_13, new Object[]{field.toString()});
      }

      return value;
   }

   private class ColumnAndQualifier {
      byte[] columnFamily;
      byte[] qualifier;

      private ColumnAndQualifier(String columnFamily, String qualifier) {
         this.columnFamily = columnFamily.getBytes();
         this.qualifier = qualifier.getBytes();
      }

      // $FF: synthetic method
      ColumnAndQualifier(String x1, String x2, Object x3) {
         this(x1, x2);
      }
   }
}
