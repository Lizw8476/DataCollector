package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.composer;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RecordLabelBasic;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RuntimeConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RecordDataValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.SupplementalRichDataValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.ComposerFleet;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.RecordDescriptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.pojo.Rosetta;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.TableColumn;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.DatabaseOperation;
import java.sql.JDBCType;
import java.util.LinkedHashMap;
import java.util.Map;

public class RecordCrafterBasic extends RecordCrafter {
   public RecordCrafterBasic(OracleCDCOriginRealm realm) {
      super(realm);
   }

   protected void composeTableSpecification(Record record, Rosetta rosetta) {
      switch (this.getRealm().getConfiguration().data.sendTableDefinition) {
         case HEADER:
            Map headers = this.buildHeaderTableSpecification(rosetta);
            headers.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
         case OMIT:
            return;
         case BODY:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0047, new Object[0]);
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0048, new Object[]{this.getRealm().getConfiguration().data.sendTableDefinition.name()});
      }
   }

   protected void composePrimaryKeySpecification(Record record, Rosetta rosetta) {
      switch (this.getRealm().getConfiguration().data.sendPrimaryKeyDefinition) {
         case HEADER:
            Map headers = this.buildHeaderPrimaryKeySpecification(rosetta);
            headers.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
         case OMIT:
            return;
         case BODY:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0049, new Object[0]);
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0050, new Object[]{this.getRealm().getConfiguration().data.sendPrimaryKeyDefinition.name()});
      }
   }

   protected void composeNumericColumnsDigitsStructure(Record record, Rosetta rosetta) {
      switch (this.getRealm().getConfiguration().data.sendNumericColumnsDigitsStructure) {
         case HEADER:
         case BOTH:
            Map headers = this.buildHeaderNumericColumnsDigitsStructure(rosetta);
            headers.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
         case BODY:
         case OMIT:
            return;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0052, new Object[]{this.getRealm().getConfiguration().data.sendNumericColumnsDigitsStructure.name()});
      }
   }

   protected void composeChangeControlValues(Record record, Rosetta rosetta) {
      switch (this.getRealm().getConfiguration().data.sendChangeControlValues) {
         case HEADER:
            Map headers = this.buildHeaderChangeControlValues(rosetta);
            headers.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
         case OMIT:
            return;
         case BODY:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0041, new Object[0]);
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0042, new Object[]{this.getRealm().getConfiguration().data.sendChangeControlValues.name()});
      }
   }

   protected void composeRedoStatement(Record record, Rosetta rosetta) {
      Map values;
      switch (this.getRealm().getConfiguration().data.sendRedoStatement) {
         case HEADER:
            values = this.buildHeaderRedoStatement(rosetta);
            values.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
         case OMIT:
            if (!this.getRealm().getConfiguration().data.parseRedo) {
               values = this.buildBodyRedoStatement(rosetta);
               values.forEach((key, value) -> {
                  record.set(key, value, true);
               });
            }

            return;
         case BODY:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0043, new Object[0]);
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0044, new Object[]{this.getRealm().getConfiguration().data.sendRedoStatement.name()});
      }
   }

   protected void composeUndoStatement(Record record, Rosetta rosetta) {
      switch (this.getRealm().getConfiguration().data.sendUndoStatement) {
         case HEADER:
            Map headers = this.buildHeaderUndoStatement(rosetta);
            headers.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
         case OMIT:
            return;
         case BODY:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0045, new Object[0]);
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0046, new Object[]{this.getRealm().getConfiguration().data.sendUndoStatement.name()});
      }
   }

   protected void composeOldValues(Record record, Rosetta rosetta, RecordDescriptor descriptor) {
      ComposerFleet fleet = this.buildValues(rosetta, rosetta.getOldBagValuesReal(), rosetta.getOldBagValuesVirtual(), this.getRealm().getConfiguration().data.sendOldRawValues, this.getRealm().getConfiguration().data.sendOldHexadecimalValues, this.getRealm().getConfiguration().data.sendOldValues, this.getRealm().getConfiguration().data.sendPrimaryKeyOldValues);
      switch (this.getRealm().getConfiguration().data.sendPrimaryKeyOldValues) {
         case HEADER:
            fleet.getVesselReal().getKeyFields().forEach((key, field) -> {
               String string = field.getValueAsString();
               String value = string == null ? "" : string;
               record.getHeader().setAttribute(String.format(RecordLabelBasic.Header.JDBC_PRIMARY_KEY_COLUMN_OLD_VALUE.path, key), value);
            });
         case OMIT:
            descriptor.classify(fleet);
            return;
         case BODY:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0054, new Object[0]);
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0051, new Object[]{this.getRealm().getConfiguration().data.sendPrimaryKeyOldValues.name()});
      }
   }

   protected void composeNewValues(Record record, Rosetta rosetta, RecordDescriptor descriptor) {
      ComposerFleet fleet = this.buildValues(rosetta, rosetta.getNewBagValuesReal(), rosetta.getNewBagValuesVirtual(), this.getRealm().getConfiguration().data.sendNewRawValues, this.getRealm().getConfiguration().data.sendNewHexadecimalValues, this.getRealm().getConfiguration().data.sendNewValues, this.getRealm().getConfiguration().data.sendPrimaryKeyNewValues);
      if (this.getRealm().getConfiguration().data.sendNewValues == RecordDataValues.BODY) {
         if (this.getRealm().getConfiguration().data.sendPseudoColumnsNewValues == SupplementalRichDataValues.BODY) {
            LinkedHashMap endFields = new LinkedHashMap(fleet.getVesselReal().getEndFields());
            endFields.putAll(fleet.getVesselVirtual().getEndFields());
            record.set(Field.createListMap(endFields));
         } else {
            record.set(Field.createListMap(fleet.getVesselReal().getEndFields()));
         }
      }

      switch (this.getRealm().getConfiguration().data.sendPseudoColumnsNewValues) {
         case HEADER:
            fleet.getVesselVirtual().getEndFields().forEach((column, field) -> {
               String string = field.getValueAsString();
               String value = string == null ? "" : string;
               record.getHeader().setAttribute(String.format(RecordLabelBasic.Header.ORACLE_PSEUDO_COLUMN.path, column), value);
            });
         case BODY:
         case OMIT:
            switch (this.getRealm().getConfiguration().data.sendPrimaryKeyNewValues) {
               case HEADER:
                  fleet.getVesselReal().getKeyFields().forEach((key, field) -> {
                     String string = field.getValueAsString();
                     String value = string == null ? "" : string;
                     record.getHeader().setAttribute(String.format(RecordLabelBasic.Header.JDBC_PRIMARY_KEY_COLUMN_NEW_VALUE.path, key), value);
                  });
               case OMIT:
                  descriptor.classify(fleet);
                  descriptor.identify(fleet);
                  return;
               case BODY:
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_0055, new Object[0]);
               default:
                  throw new StageException(OracleCDCOriginError.ORACLE_CDC_0053, new Object[]{this.getRealm().getConfiguration().data.sendPrimaryKeyNewValues.name()});
            }
         case EXTENDED:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0056, new Object[0]);
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0064, new Object[]{this.getRealm().getConfiguration().data.sendPseudoColumnsNewValues.name()});
      }
   }

   protected boolean oldValuesSemanticsSupports(Short operationCode) {
      return operationCode == 3 || operationCode == 2 || DatabaseOperation.lobop(operationCode) && this.getRealm().getConfiguration().data.trackLobs();
   }

   protected boolean newValuesSemanticsSupports(Short operationCode) {
      return operationCode == 1 || operationCode == 3 || operationCode == 2 || DatabaseOperation.lobop(operationCode) && this.getRealm().getConfiguration().data.trackLobs();
   }

   protected Map buildHeaderTableSpecification(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelBasic.Header.JDBC_TABLE_SPECIFICATION.path, rosetta.getLogMinerRecord().getTable().getJsonColumnsBasic());
      return values;
   }

   protected Map buildBodyTableSpecification(Rosetta rosetta) {
      return null;
   }

   protected Map buildHeaderPrimaryKeySpecification(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelBasic.Header.JDBC_PRIMARY_KEY_SPECIFICATION.path, rosetta.getLogMinerRecord().getTable().getJsonPrimaryBasic());
      return values;
   }

   protected Map buildBodyPrimaryKeySpecification(Rosetta rosetta) {
      return null;
   }

   protected Map buildHeaderNumericColumnsDigitsStructure(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      rosetta.getLogMinerRecord().getTable().getColumns().forEach((id, column) -> {
         if (column.getVariety().jdbc != null && (column.getVariety().jdbc == JDBCType.DECIMAL || column.getVariety().jdbc == JDBCType.NUMERIC)) {
            values.put(String.format(RecordLabelBasic.Header.JDBC_NUMERIC_PRECISION.path, column.getName()), column.getPrecision().toString());
            values.put(String.format(RecordLabelBasic.Header.JDBC_NUMERIC_SCALE.path, column.getName()), column.getScale().toString());
         }

      });
      return values;
   }

   protected void buildBodyNumericColumnsDigitsStructure(Rosetta rosetta, String column, Field field) {
      field.setAttribute(RecordLabelBasic.Body.Attribute.PRECISION.attribute, ((TableColumn)rosetta.getLogMinerRecord().getTable().getColumnsNames().get(column)).getPrecision().toString());
      field.setAttribute(RecordLabelBasic.Body.Attribute.SCALE.attribute, ((TableColumn)rosetta.getLogMinerRecord().getTable().getColumnsNames().get(column)).getScale().toString());
   }

   protected Map buildBodyNumericColumnsDigitsStructure(Rosetta rosetta) {
      return null;
   }

   protected Map buildHeaderChangeControlValues(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_USER.path, rosetta.getLogMinerRecord().getRow().getUserName());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_TRANSACTION.path, rosetta.getLogMinerRecord().getRow().getTransaction());
      values.put(RecordLabelBasic.Header.JDBC_VENDOR.path, this.getRealm().getVendor());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_SCHEMA.path, rosetta.getLogMinerRecord().getTable().getSchema());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_TABLE.path, rosetta.getLogMinerRecord().getTable().getName());
      if (rosetta.getLogMinerRecord().getRow().getOperationCode() == DatabaseOperation.DDL.code) {
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_NAME.path, "TRUNCATE");
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_CODE.path, DatabaseOperation.TRUNCATE_CODE.toString());
      } else {
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_NAME.path, rosetta.getLogMinerRecord().getRow().getOperation());
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_CODE.path, rosetta.getLogMinerRecord().getRow().getOperationCode().toString());
      }

      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_ROW.path, rosetta.getLogMinerRecord().getRow().getRowId());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_PRECISION_TIMESTAMP.path, RuntimeConstants.LOCAL_DATETIME_FORMATTER.format(rosetta.getLogMinerRecord().getRow().getTimestamp()));
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_TIMESTAMP.path, RuntimeConstants.SIMPLE_LOCAL_DATETIME_FORMATTER.format(rosetta.getLogMinerRecord().getRow().getTimestamp()));
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_CHANGE.path, rosetta.getLogMinerRecord().getRow().getChange().toPlainString());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_RECORD_SET_ID.path, rosetta.getLogMinerRecord().getRow().getRecordSetId());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_SQL_SEQUENCE_NUMBER.path, rosetta.getLogMinerRecord().getRow().getSqlSequenceNumber().toPlainString());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_SEQUENCE.path, rosetta.getLogMinerRecord().getRow().getSequence().toPlainString());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_SEQUENCE_ORACLE.path, rosetta.getLogMinerRecord().getRow().getSequence().toPlainString());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_SEQUENCE_COLLECTOR.path, Long.toString(this.ordinal.getAndIncrement()));
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_ROLLBACK_FLAG.path, rosetta.getLogMinerRecord().getRow().getRollback().toString());
      return values;
   }

   protected Map buildBodyChangeControlValues(Rosetta rosetta) {
      return null;
   }

   protected Map buildHeaderRedoStatement(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_REDO_VALUE.path, rosetta.getLogMinerRecord().getRow().getRedoValue().toPlainString());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_REDO_STATEMENT.path, rosetta.getLogMinerRecord().getRow().getRedoStatement());
      return values;
   }

   protected Map buildBodyRedoStatement(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelBasic.Body.REDO_STATEMENT.path, Field.create(rosetta.getLogMinerRecord().getRow().getRedoStatement()));
      return values;
   }

   protected Map buildHeaderUndoStatement(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_UNDO_VALUE.path, rosetta.getLogMinerRecord().getRow().getUndoValue().toPlainString());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_UNDO_STATEMENT.path, rosetta.getLogMinerRecord().getRow().getUndoStatement());
      return values;
   }

   protected Map buildBodyUndoStatement(Rosetta rosetta) {
      return null;
   }
}
