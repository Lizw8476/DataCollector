package com.streamsets.stage.config.utils;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.operation.OperationType;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CdcRecordConsolidator {
   private static final Logger LOG = LoggerFactory.getLogger(CdcRecordConsolidator.class);
   public static final String SDC_ORIGINAL_OPERATION_TYPE = "sdc.original.operation.type";
   private final Target.Context context;
   private final TargetDataConfigs dataConfigs;
   private final ErrorRecordHandler errorHandler;

   public static Builder builder() {
      return new Builder();
   }

   CdcRecordConsolidator(Target.Context context, TargetDataConfigs dataConfigs) {
      this.context = context;
      this.dataConfigs = dataConfigs;
      this.errorHandler = new DefaultErrorRecordHandler(context);
   }

   public List consolidate(List records, String table) {
      LinkedHashMap map = new LinkedHashMap();
      LOG.debug("Number of records pre-consolidation: {}", records.size());
      Iterator var4 = records.iterator();

      while(var4.hasNext()) {
         Record currentRecord = (Record)var4.next();

         try {
            Prepared prepared = this.prepareConsolidate(currentRecord, table);
            this.handleConsolidate(map, prepared.cdcKeyColumns, prepared.record, prepared.operation);
         } catch (Exception var7) {
            LOG.error(DataLoadingErrors.DATA_LOADING_36.getMessage(), table, var7.getMessage());
            this.handleErrorRecord(new OnRecordErrorException(currentRecord, DataLoadingErrors.DATA_LOADING_36, new Object[]{table, var7.getMessage(), var7}));
         }
      }

      LOG.debug("Number of records post-consolidation: {}", map.size());
      return ImmutableList.copyOf(map.values());
   }

   private Prepared prepareConsolidate(Record currentRecord, String table) {
      List cdcKeyColumns = this.dataConfigs.getPrimaryKeyColumns(table);
      if (cdcKeyColumns != null && !cdcKeyColumns.isEmpty()) {
         String operation = currentRecord.getHeader().getAttribute("sdc.operation.type");

         int currentOp;
         try {
            currentOp = Integer.parseInt(operation);
         } catch (NumberFormatException var7) {
            throw new StageException(DataLoadingErrors.DATA_LOADING_26, new Object[]{operation});
         }

         if (currentOp != 5 && currentOp != 8) {
            return new Prepared(currentRecord, cdcKeyColumns, currentOp);
         } else {
            throw new StageException(DataLoadingErrors.DATA_LOADING_26, new Object[]{OperationType.getLabelFromIntCode(currentOp)});
         }
      } else {
         throw new StageException(DataLoadingErrors.DATA_LOADING_31, new Object[]{table});
      }
   }

   private void handleConsolidate(LinkedHashMap map, List cdcKeyColumns, Record currentRecord, int currentOp) {
      if ((currentOp == 3 || currentOp == 4) && this.driftInKeyColumnsValues(currentRecord, cdcKeyColumns)) {
         Record deleteOpRecord = this.cloneRecord(currentRecord, 2);
         List oldKeyColumns = this.setPrimaryKeyColumnsValuesFromHeader(deleteOpRecord, cdcKeyColumns, true);
         this.consolidate(map, oldKeyColumns, deleteOpRecord, 2);
         LOG.trace("PK Update: PK: {}. DELETE Record is: {}", oldKeyColumns, deleteOpRecord);
         Record insertOpRecord = this.cloneRecord(currentRecord, 1);
         List newKeyColumns = this.setPrimaryKeyColumnsValuesFromHeader(insertOpRecord, cdcKeyColumns, false);
         this.consolidate(map, newKeyColumns, insertOpRecord, 1);
         LOG.trace("PK Update: PK: {}. INSERT Record is: {}", newKeyColumns, insertOpRecord);
      } else {
         List keyColumns = this.getKeyColumns(currentRecord, cdcKeyColumns);
         this.consolidate(map, keyColumns, currentRecord, currentOp);
         LOG.trace("PK Operation: PK: {}. Op is: {}. Record is: {}", new Object[]{keyColumns, currentRecord, currentRecord});
      }

   }

   private void consolidate(LinkedHashMap map, List keyColumns, Record currentRecord, int currentOp) {
      LOG.trace("PK: {}. Operation is {}", keyColumns, OperationType.getLabelFromIntCode(currentOp));
      Record prevRecord = (Record)map.get(keyColumns);
      if (!keyColumns.isEmpty()) {
         ConsolidateStatus status = this.consolidateRecord(keyColumns, currentRecord, prevRecord, currentOp);
         LOG.trace("PK: {}. ConsolidatedStatus is {}. Record is: {}", new Object[]{keyColumns, status, currentRecord});
         switch (status) {
            case CONSOLIDATE:
               LOG.trace("Adding consolidated record with PK: {}, current map size is {}", keyColumns, map.size());
               map.put(keyColumns, currentRecord);
               break;
            case DISCARD:
            case ERROR:
               LOG.trace("Removing PK: {}, current map size is {}", keyColumns, map.size());
               map.remove(keyColumns);
         }
      }

   }

   private ConsolidateStatus consolidateRecord(List keyColumns, Record currentRecord, Record prevRecord, int currentOp) {
      LOG.trace("PK: {}. Operation is {}", keyColumns, OperationType.getLabelFromIntCode(currentOp));
      if (prevRecord == null) {
         currentRecord.getHeader().setAttribute("sdc.original.operation.type", Integer.toString(currentOp));
         LOG.trace("PK: {}. No previous record found. Original operation will be same as current operation: {}", keyColumns, currentOp);
         return CdcRecordConsolidator.ConsolidateStatus.CONSOLIDATE;
      } else {
         int prevOp = Integer.parseInt(prevRecord.getHeader().getAttribute("sdc.operation.type"));
         int originalOp = Integer.parseInt(prevRecord.getHeader().getAttribute("sdc.original.operation.type"));
         currentRecord.getHeader().setAttribute("sdc.original.operation.type", Integer.toString(originalOp));
         LOG.trace("PK: {}. Found previous record with same PK. Previous operation was: {}. Original operation was: {}. Current operation is {}", new Object[]{keyColumns, prevOp, originalOp, currentOp});
         switch (prevOp) {
            case 1:
            case 4:
            case 6:
               switch (currentOp) {
                  case 1:
                  case 6:
                     this.handleErrorRecord(new OnRecordErrorException(prevRecord, DataLoadingErrors.DATA_LOADING_24, new Object[0]));
                     this.handleErrorRecord(new OnRecordErrorException(currentRecord, DataLoadingErrors.DATA_LOADING_25, new Object[0]));
                     return CdcRecordConsolidator.ConsolidateStatus.ERROR;
                  case 2:
                     if (originalOp != 1 && originalOp != 6) {
                        return CdcRecordConsolidator.ConsolidateStatus.CONSOLIDATE;
                     }

                     return CdcRecordConsolidator.ConsolidateStatus.DISCARD;
                  case 3:
                  case 7:
                     currentRecord.getHeader().setAttribute("sdc.operation.type", Integer.toString(4));
                     return CdcRecordConsolidator.ConsolidateStatus.CONSOLIDATE;
                  case 4:
                     return CdcRecordConsolidator.ConsolidateStatus.CONSOLIDATE;
                  case 5:
                  case 8:
                  default:
                     this.handleErrorRecord(new OnRecordErrorException(currentRecord, DataLoadingErrors.DATA_LOADING_26, new Object[]{OperationType.getLabelFromIntCode(currentOp)}));
                     return CdcRecordConsolidator.ConsolidateStatus.ERROR;
               }
            case 2:
               switch (currentOp) {
                  case 1:
                  case 6:
                     currentRecord.getHeader().setAttribute("sdc.operation.type", Integer.toString(4));
                     return CdcRecordConsolidator.ConsolidateStatus.CONSOLIDATE;
                  case 2:
                  case 3:
                  case 7:
                     this.handleErrorRecord(new OnRecordErrorException(prevRecord, DataLoadingErrors.DATA_LOADING_27, new Object[0]));
                     this.handleErrorRecord(new OnRecordErrorException(currentRecord, DataLoadingErrors.DATA_LOADING_28, new Object[0]));
                     return CdcRecordConsolidator.ConsolidateStatus.ERROR;
                  case 4:
                     return CdcRecordConsolidator.ConsolidateStatus.CONSOLIDATE;
                  case 5:
                  case 8:
                  default:
                     this.handleErrorRecord(new OnRecordErrorException(currentRecord, DataLoadingErrors.DATA_LOADING_26, new Object[]{OperationType.getLabelFromIntCode(currentOp)}));
                     return CdcRecordConsolidator.ConsolidateStatus.ERROR;
               }
            case 3:
               switch (currentOp) {
                  case 1:
                  case 6:
                     this.handleErrorRecord(new OnRecordErrorException(prevRecord, DataLoadingErrors.DATA_LOADING_29, new Object[0]));
                     this.handleErrorRecord(new OnRecordErrorException(currentRecord, DataLoadingErrors.DATA_LOADING_30, new Object[0]));
                     return CdcRecordConsolidator.ConsolidateStatus.ERROR;
                  case 2:
                  case 3:
                  case 4:
                     return CdcRecordConsolidator.ConsolidateStatus.CONSOLIDATE;
                  case 5:
                  case 7:
                  case 8:
                  default:
                     this.handleErrorRecord(new OnRecordErrorException(currentRecord, DataLoadingErrors.DATA_LOADING_26, new Object[]{OperationType.getLabelFromIntCode(currentOp)}));
                     return CdcRecordConsolidator.ConsolidateStatus.ERROR;
               }
            case 5:
            case 7:
            case 8:
            default:
               this.handleErrorRecord(new OnRecordErrorException(currentRecord, DataLoadingErrors.DATA_LOADING_26, new Object[]{OperationType.getLabelFromIntCode(currentOp)}));
               return CdcRecordConsolidator.ConsolidateStatus.ERROR;
         }
      }
   }

   private boolean driftInKeyColumnsValues(Record record, List cdcKeyColumns) {
      if (cdcKeyColumns != null && !cdcKeyColumns.isEmpty()) {
         Iterator var3 = cdcKeyColumns.iterator();

         while(var3.hasNext()) {
            String keyPart = (String)var3.next();
            String keyPartEntity = SqlSchemaUtils.getEntityName(keyPart, this.dataConfigs.isUpperCaseSchema());
            String oldPkValue = SqlSchemaUtils.getPkValue(record, keyPartEntity, this.dataConfigs.isUpperCaseSchema(), true);
            String newPkValue = SqlSchemaUtils.getPkValue(record, keyPartEntity, this.dataConfigs.isUpperCaseSchema(), false);
            if (oldPkValue == null || newPkValue == null) {
               LOG.trace("JDBC CDC Headers not available. Record: {}", record);
               return false;
            }

            if (!oldPkValue.equals(newPkValue)) {
               LOG.trace("Drift found in CDC Headers. Old PK: {}. New PK: {}. Record: {}", new Object[]{oldPkValue, newPkValue, record});
               return true;
            }
         }
      }

      LOG.trace("No drift found in CDC Headers. Record: {}", record);
      return false;
   }

   private List getKeyColumns(Record record, List cdcKeyColumns) {
      LOG.trace("Getting KeyColumns from record. KeyColumnsNames: {}. Record: {}", cdcKeyColumns, record);
      List keyColumns = new ArrayList();

      try {
         Map row = record.get().getValueAsMap();
         if (cdcKeyColumns != null && !cdcKeyColumns.isEmpty()) {
            Iterator var5 = cdcKeyColumns.iterator();

            while(var5.hasNext()) {
               String keyPart = (String)var5.next();
               String keyPartEntity = SqlSchemaUtils.getEntityName(keyPart, this.dataConfigs.isUpperCaseSchema());
               Field keyPartField = (Field)row.get(keyPartEntity);
               if (keyPartField == null) {
                  throw new StageException(DataLoadingErrors.DATA_LOADING_23, new Object[]{keyPartEntity});
               }

               keyColumns.add(keyPartField);
            }
         }
      } catch (Exception var9) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_35, new Object[]{var9.getMessage(), var9});
      }

      LOG.trace("Found KeyColumns: {}", keyColumns);
      return keyColumns;
   }

   private List setPrimaryKeyColumnsValuesFromHeader(Record record, List cdcKeyColumns, boolean isOldValues) {
      LOG.trace("Setting Header values for KeyColumns from record. KeyColumnsNames: {}. Record: {}", cdcKeyColumns, record);
      List keyColumns = new ArrayList();

      try {
         Map row = record.get().getValueAsMap();
         if (cdcKeyColumns != null && !cdcKeyColumns.isEmpty()) {
            Iterator var6 = cdcKeyColumns.iterator();

            while(var6.hasNext()) {
               String keyPart = (String)var6.next();
               String keyPartEntity = SqlSchemaUtils.getEntityName(keyPart, this.dataConfigs.isUpperCaseSchema());
               Field keyPartField = (Field)row.get(keyPartEntity);
               String pkValue = SqlSchemaUtils.getPkValue(record, keyPartEntity, this.dataConfigs.isUpperCaseSchema(), isOldValues);
               if (pkValue != null) {
                  keyPartField = Field.create(keyPartField.getType(), pkValue, keyPartField.getAttributes());
                  record.set("/" + keyPartEntity, keyPartField);
                  keyColumns.add(keyPartField);
               }
            }
         }
      } catch (Exception var11) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_35, new Object[]{var11.getMessage(), var11});
      }

      LOG.trace("Updating PK: Setting PK columns from header. Key Columns Updated: {}. Record: {}", keyColumns, record);
      return keyColumns;
   }

   private Record cloneRecord(Record record, int op) {
      Record clonedRecord = this.context.createRecord(String.valueOf(record.get().hashCode()));
      Iterator var4 = record.getHeader().getAttributeNames().iterator();

      while(var4.hasNext()) {
         String headerName = (String)var4.next();
         clonedRecord.getHeader().setAttribute(headerName, record.getHeader().getAttribute(headerName));
      }

      clonedRecord.set(record.get().clone());
      clonedRecord.getHeader().setAttribute("sdc.operation.type", String.valueOf(op));
      return clonedRecord;
   }

   private void handleErrorRecord(OnRecordErrorException exception) {
      if (LOG.isTraceEnabled()) {
         Map attributes = new HashMap();
         Record record = exception.getRecord();
         Record.Header header = record.getHeader();
         Iterator var5 = header.getAttributeNames().iterator();

         while(var5.hasNext()) {
            String attr = (String)var5.next();
            attributes.put(attr, header.getAttribute(attr));
         }

         LOG.trace("OnRecordErrorException while consolidating. Record: {}. Record Header Attributes: {}. Exception: ", new Object[]{record, attributes, exception});
      }

      this.errorHandler.onError(exception);
   }

   public static class Builder {
      private Target.Context context;
      private TargetDataConfigs dataConfigs;

      public Builder setContext(Target.Context context) {
         this.context = context;
         return this;
      }

      public Builder setDataConfigs(TargetDataConfigs dataConfigs) {
         this.dataConfigs = dataConfigs;
         return this;
      }

      public CdcRecordConsolidator build() {
         Preconditions.checkState(this.context != null, "context cannot be NULL");
         Preconditions.checkState(this.dataConfigs != null, "dataConfigs cannot be NULL");
         return new CdcRecordConsolidator(this.context, this.dataConfigs);
      }
   }

   private static class Prepared {
      final List cdcKeyColumns;
      final Record record;
      final int operation;

      Prepared(Record record, List cdcKeyColumns, int operation) {
         this.cdcKeyColumns = cdcKeyColumns;
         this.record = record;
         this.operation = operation;
      }
   }

   private static enum ConsolidateStatus {
      CONSOLIDATE,
      DISCARD,
      ERROR;

      // $FF: synthetic method
      private static ConsolidateStatus[] $values() {
         return new ConsolidateStatus[]{CONSOLIDATE, DISCARD, ERROR};
      }
   }
}
