package com.streamsets.pipeline.lib.datawarehouse.utils;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import com.streamsets.pipeline.lib.operation.OperationType;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CdcRecordConsolidator {
   private final Target.Context context;
   private final DataConfigs dataConfigs;
   private final ErrorRecordHandler errorRecordHandler;

   public static Builder builder() {
      return new Builder();
   }

   CdcRecordConsolidator(Target.Context context, DataConfigs dataConfigs, ErrorRecordHandler errorRecordHandler) {
      this.context = context;
      this.dataConfigs = dataConfigs;
      this.errorRecordHandler = errorRecordHandler;
   }

   List getKeyColumns(Record record, String table) {
      List keyColumns = new ArrayList();
      Map row = record.get().getValueAsMap();
      if (this.dataConfigs.isPKMetadataFromJdbcHeader()) {
         this.dataConfigs.addPrimaryKeyColumns(table, SqlSchemaUtils.getPrimaryKeyColumns(record));
      }

      List cdcKeyColumns = this.dataConfigs.getPrimaryKeyColumns(table);
      if (cdcKeyColumns != null && !cdcKeyColumns.isEmpty()) {
         Iterator var6 = cdcKeyColumns.iterator();

         while(var6.hasNext()) {
            String keyPart = (String)var6.next();
            Field keyPartField = (Field)row.get(keyPart);
            if (keyPartField == null) {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_32, new Object[]{keyPart}));
               return Collections.emptyList();
            }

            keyColumns.add(keyPartField);
         }

         return keyColumns;
      } else {
         this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_33, new Object[]{table}));
         return Collections.emptyList();
      }
   }

   public List consolidate(List records, String table) {
      LinkedHashMap map = new LinkedHashMap();
      Iterator var4 = records.iterator();

      while(var4.hasNext()) {
         Record currentRecord = (Record)var4.next();
         int currentOp = Integer.parseInt(currentRecord.getHeader().getAttribute("sdc.operation.type"));
         List keyColumns = this.getKeyColumns(currentRecord, table);
         if (currentOp == 5) {
            this.errorRecordHandler.onError(Collections.singletonList(currentRecord), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_27, new Object[]{OperationType.getLabelFromIntCode(currentOp)}));
         }

         if (currentOp == 8) {
            this.errorRecordHandler.onError(Collections.singletonList(currentRecord), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_27, new Object[]{OperationType.getLabelFromIntCode(currentOp)}));
         }

         if (currentOp == 3 && this.dataConfigs.isPKMetadataFromJdbcHeader() && this.driftInKeyColumnsValues(currentRecord, table)) {
            keyColumns = this.consolidatePrimaryKeyUpdates(currentRecord, table, map);
         }

         if (!keyColumns.isEmpty()) {
            Record prevRecord = (Record)map.get(keyColumns);
            if (prevRecord != null) {
               int prevOp = Integer.parseInt(prevRecord.getHeader().getAttribute("sdc.operation.type"));
               label58:
               switch (prevOp) {
                  case 1:
                  case 4:
                  case 6:
                     switch (currentOp) {
                        case 1:
                        case 6:
                           this.errorRecordHandler.onError(Collections.singletonList(prevRecord), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_25, new Object[0]));
                           this.errorRecordHandler.onError(Collections.singletonList(currentRecord), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_26, new Object[0]));
                           map.remove(keyColumns);
                           currentRecord = null;
                           break label58;
                        case 2:
                           if (prevOp != 4) {
                              map.remove(keyColumns);
                              currentRecord = null;
                           }
                           break label58;
                        case 3:
                        case 7:
                           currentRecord.getHeader().setAttribute("sdc.operation.type", Integer.toString(4));
                        case 4:
                           break label58;
                        case 5:
                        default:
                           throw new IllegalStateException(Utils.format("Unexpected Operation '{}' for record key '{}'", new Object[]{OperationType.getLabelFromIntCode(currentOp), keyColumns}));
                        case 8:
                           throw new IllegalStateException("Cannot reach here, Unsupported CDC Operation check");
                     }
                  case 2:
                     switch (currentOp) {
                        case 1:
                        case 6:
                           currentRecord.getHeader().setAttribute("sdc.operation.type", Integer.toString(4));
                           break label58;
                        case 2:
                        case 3:
                        case 7:
                           this.errorRecordHandler.onError(Collections.singletonList(prevRecord), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_28, new Object[0]));
                           this.errorRecordHandler.onError(Collections.singletonList(currentRecord), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_29, new Object[0]));
                           map.remove(keyColumns);
                           currentRecord = null;
                        case 4:
                           break label58;
                        case 5:
                        default:
                           throw new IllegalStateException(Utils.format("Unexpected Operation '{}' for record key '{}'", new Object[]{OperationType.getLabelFromIntCode(currentOp), keyColumns}));
                        case 8:
                           throw new IllegalStateException("Cannot reach here, Unsupported CDC Operation check");
                     }
                  case 3:
                     switch (currentOp) {
                        case 1:
                        case 6:
                           this.errorRecordHandler.onError(Collections.singletonList(prevRecord), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_30, new Object[0]));
                           this.errorRecordHandler.onError(Collections.singletonList(currentRecord), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_31, new Object[0]));
                           map.remove(keyColumns);
                           currentRecord = null;
                        case 2:
                        case 3:
                        case 4:
                           break;
                        case 5:
                        case 7:
                        default:
                           throw new IllegalStateException(Utils.format("Unexpected Operation '{}' for record key '{}'", new Object[]{OperationType.getLabelFromIntCode(currentOp), keyColumns}));
                        case 8:
                           throw new IllegalStateException("Cannot reach here, Unsupported CDC Operation check");
                     }
                  case 5:
                  case 7:
                  default:
                     break;
                  case 8:
                     throw new IllegalStateException("Cannot reach here, Unsupported CDC Operation check");
               }
            }

            if (currentRecord != null) {
               map.put(keyColumns, currentRecord);
            }
         }
      }

      return ImmutableList.copyOf(map.values());
   }

   List consolidatePrimaryKeyUpdates(Record record, String table, LinkedHashMap map) {
      List keyColumns = new ArrayList();
      List oldKeyColumns = this.setPrimaryKeyColumnsValuesFromHeader(record, table, true);
      if (!oldKeyColumns.isEmpty()) {
         Record deleteOpRecord = this.context.createRecord(String.valueOf(record.get().hashCode()));
         Iterator var7 = record.getHeader().getAttributeNames().iterator();

         while(var7.hasNext()) {
            String headerName = (String)var7.next();
            deleteOpRecord.getHeader().setAttribute(headerName, record.getHeader().getAttribute(headerName));
         }

         deleteOpRecord.set(record.get().clone());
         deleteOpRecord.getHeader().setAttribute("sdc.operation.type", String.valueOf(2));
         Record prevRecord = (Record)map.put(oldKeyColumns, deleteOpRecord);
         record.getHeader().setAttribute("sdc.operation.type", String.valueOf(1));
         keyColumns = this.setPrimaryKeyColumnsValuesFromHeader(record, table, false);
         if (prevRecord != null) {
            int prevOp = Integer.parseInt(prevRecord.getHeader().getAttribute("sdc.operation.type"));
            if (prevOp == 1) {
               map.remove(oldKeyColumns);
            }
         }
      }

      return (List)keyColumns;
   }

   boolean driftInKeyColumnsValues(Record record, String table) {
      boolean driftInKeyColumnsValues = false;
      List cdcKeyColumns = this.dataConfigs.getPrimaryKeyColumns(table);
      if (cdcKeyColumns != null && !cdcKeyColumns.isEmpty()) {
         Iterator var5 = cdcKeyColumns.iterator();

         while(var5.hasNext()) {
            String keyPart = (String)var5.next();
            String oldPkValue = SqlSchemaUtils.getPkOldValue(record, keyPart);
            String newPkValue = SqlSchemaUtils.getPkNewValue(record, keyPart);
            if (oldPkValue == null || newPkValue == null) {
               this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_57, new Object[]{keyPart}));
               break;
            }

            if (!oldPkValue.equals(newPkValue)) {
               driftInKeyColumnsValues = true;
            }
         }
      }

      return driftInKeyColumnsValues;
   }

   List setPrimaryKeyColumnsValuesFromHeader(Record record, String table, boolean isOldValues) {
      List keyColumns = new ArrayList();
      Map row = record.get().getValueAsMap();
      List cdcKeyColumns = this.dataConfigs.getPrimaryKeyColumns(table);
      if (cdcKeyColumns != null && !cdcKeyColumns.isEmpty()) {
         Iterator var7 = cdcKeyColumns.iterator();

         while(var7.hasNext()) {
            String keyPart = (String)var7.next();
            Field keyPartField = (Field)row.get(keyPart);
            String pkValue = isOldValues ? SqlSchemaUtils.getPkOldValue(record, keyPart) : SqlSchemaUtils.getPkNewValue(record, keyPart);
            if (pkValue != null) {
               keyPartField = Field.create(keyPartField.getType(), pkValue, keyPartField.getAttributes());
               record.set("/" + keyPart, keyPartField);
               ((List)keyColumns).add(keyPartField);
            }
         }
      } else {
         this.errorRecordHandler.onError(Collections.singletonList(record), new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_56, new Object[]{table}));
         keyColumns = Collections.emptyList();
      }

      return (List)keyColumns;
   }

   public List getPrimaryKeys(String table) {
      return this.dataConfigs.getPrimaryKeyColumns(table);
   }

   public static class Builder {
      private Target.Context context;
      private DataConfigs dataConfigs;
      private ErrorRecordHandler errorRecordHandler;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setDataConfigs(DataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public Builder setErrorRecordHandler(ErrorRecordHandler errorRecordHandler) {
         this.errorRecordHandler = errorRecordHandler;
         return this;
      }

      public CdcRecordConsolidator build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         Preconditions.checkState(this.errorRecordHandler != null, "errorRecordHandler cannot be NULL");
         return new CdcRecordConsolidator(this.context, this.dataConfigs, this.errorRecordHandler);
      }
   }
}
