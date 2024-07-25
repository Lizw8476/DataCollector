package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.logminer.composer;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RecordLabelBasic;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RecordLabelRich;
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

public class RecordCrafterRich extends RecordCrafter {
   public RecordCrafterRich(OracleCDCOriginRealm realm) {
      super(realm);
   }

   protected void composeTableSpecification(Record record, Rosetta rosetta) {
      switch (this.getRealm().getConfiguration().data.sendTableDefinition) {
         case HEADER:
            Map values = this.buildHeaderTableSpecification(rosetta);
            values.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
            break;
         case BODY:
            record.set(RecordLabelRich.Body.TABLE_SPECIFICATION.path, Field.createListMap(this.buildBodyTableSpecification(rosetta)), true);
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0048, new Object[]{this.getRealm().getConfiguration().data.sendTableDefinition.name()});
      }

   }

   protected void composePrimaryKeySpecification(Record record, Rosetta rosetta) {
      switch (this.getRealm().getConfiguration().data.sendPrimaryKeyDefinition) {
         case HEADER:
            Map values = this.buildHeaderPrimaryKeySpecification(rosetta);
            values.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
            break;
         case BODY:
            record.set(RecordLabelRich.Body.PRIMARY_KEY_SPECIFICATION.path, Field.createListMap(this.buildBodyPrimaryKeySpecification(rosetta)), true);
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0050, new Object[]{this.getRealm().getConfiguration().data.sendPrimaryKeyDefinition.name()});
      }

   }

   protected void composeNumericColumnsDigitsStructure(Record record, Rosetta rosetta) {
      Map values;
      switch (this.getRealm().getConfiguration().data.sendNumericColumnsDigitsStructure) {
         case HEADER:
            values = this.buildHeaderNumericColumnsDigitsStructure(rosetta);
            values.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
            break;
         case BODY:
            record.set(RecordLabelRich.Body.DIGITS_STRUCTURE.path, Field.createListMap(this.buildBodyNumericColumnsDigitsStructure(rosetta)), true);
            break;
         case BOTH:
            values = this.buildHeaderNumericColumnsDigitsStructure(rosetta);
            values.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
            record.set(RecordLabelRich.Body.DIGITS_STRUCTURE.path, Field.createListMap(this.buildBodyNumericColumnsDigitsStructure(rosetta)), true);
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0052, new Object[]{this.getRealm().getConfiguration().data.sendNumericColumnsDigitsStructure.name()});
      }

   }

   protected void composeChangeControlValues(Record record, Rosetta rosetta) {
      Map values;
      switch (this.getRealm().getConfiguration().data.sendChangeControlValues) {
         case HEADER:
            values = this.buildHeaderChangeControlValues(rosetta);
            values.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
            break;
         case BODY:
            values = this.buildBodyChangeControlValues(rosetta);
            values.forEach((key, value) -> {
               record.set(key, value, true);
            });
         case OMIT:
            break;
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
            break;
         case BODY:
            values = this.buildBodyRedoStatement(rosetta);
            values.forEach((key, value) -> {
               record.set(key, value, true);
            });
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0044, new Object[]{this.getRealm().getConfiguration().data.sendRedoStatement.name()});
      }

   }

   protected void composeUndoStatement(Record record, Rosetta rosetta) {
      Map values;
      switch (this.getRealm().getConfiguration().data.sendUndoStatement) {
         case HEADER:
            values = this.buildHeaderUndoStatement(rosetta);
            values.forEach((key, value) -> {
               record.getHeader().setAttribute(key, value);
            });
            break;
         case BODY:
            values = this.buildBodyUndoStatement(rosetta);
            values.forEach((key, value) -> {
               record.set(key, value, true);
            });
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0046, new Object[]{this.getRealm().getConfiguration().data.sendUndoStatement.name()});
      }

   }

   protected void composeOldValues(Record record, Rosetta rosetta, RecordDescriptor descriptor) {
      ComposerFleet fleet = this.buildValues(rosetta, rosetta.getOldBagValuesReal(), rosetta.getOldBagValuesVirtual(), this.getRealm().getConfiguration().data.sendOldRawValues, this.getRealm().getConfiguration().data.sendOldHexadecimalValues, this.getRealm().getConfiguration().data.sendOldValues, this.getRealm().getConfiguration().data.sendPrimaryKeyOldValues);
      if (this.getRealm().getConfiguration().data.sendOldRawValues == RecordDataValues.BODY) {
         record.set(RecordLabelRich.Body.OLD_RAW_VALUES.path, Field.createListMap(fleet.getVesselReal().getRawFields()), true);
      }

      if (this.getRealm().getConfiguration().data.sendOldHexadecimalValues == RecordDataValues.BODY) {
         record.set(RecordLabelRich.Body.OLD_HEX_VALUES.path, Field.createListMap(fleet.getVesselReal().getHexFields()), true);
      }

      if (this.getRealm().getConfiguration().data.sendOldValues == RecordDataValues.BODY) {
         if (this.getRealm().getConfiguration().data.sendPseudoColumnsOldValues == SupplementalRichDataValues.BODY) {
            LinkedHashMap endFields = new LinkedHashMap(fleet.getVesselReal().getEndFields());
            endFields.putAll(fleet.getVesselVirtual().getEndFields());
            record.set(RecordLabelRich.Body.OLD_VALUES.path, Field.createListMap(endFields), true);
         } else {
            record.set(RecordLabelRich.Body.OLD_VALUES.path, Field.createListMap(fleet.getVesselReal().getEndFields()), true);
         }
      }

      switch (this.getRealm().getConfiguration().data.sendPseudoColumnsOldValues) {
         case HEADER:
            fleet.getVesselVirtual().getEndFields().forEach((column, field) -> {
               String string = field.getValueAsString();
               String value = string == null ? "" : string;
               record.getHeader().setAttribute(String.format(RecordLabelRich.Header.PSEUDO_COLUMN_OLD_VALUE.path, column), value);
            });
            break;
         case EXTENDED:
            record.set(RecordLabelRich.Body.OLD_PSEUDO_COLUMN_VALUES.path, Field.createListMap(fleet.getVesselVirtual().getEndFields()), true);
         case BODY:
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0063, new Object[]{this.getRealm().getConfiguration().data.sendPseudoColumnsOldValues.name()});
      }

      switch (this.getRealm().getConfiguration().data.sendPrimaryKeyOldValues) {
         case HEADER:
            fleet.getVesselReal().getKeyFields().forEach((key, field) -> {
               String string = field.getValueAsString();
               String value = string == null ? "" : string;
               record.getHeader().setAttribute(String.format(RecordLabelRich.Header.PRIMARY_KEY_COLUMN_OLD_VALUE.path, key), value);
            });
            break;
         case BODY:
            record.set(RecordLabelRich.Body.PRIMARY_KEY_OLD_VALUES.path, Field.createListMap(fleet.getVesselReal().getKeyFields()), true);
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0051, new Object[]{this.getRealm().getConfiguration().data.sendPrimaryKeyOldValues.name()});
      }

      descriptor.classify(fleet);
   }

   protected void composeNewValues(Record record, Rosetta rosetta, RecordDescriptor descriptor) {
      ComposerFleet fleet = this.buildValues(rosetta, rosetta.getNewBagValuesReal(), rosetta.getNewBagValuesVirtual(), this.getRealm().getConfiguration().data.sendNewRawValues, this.getRealm().getConfiguration().data.sendNewHexadecimalValues, this.getRealm().getConfiguration().data.sendNewValues, this.getRealm().getConfiguration().data.sendPrimaryKeyNewValues);
      if (this.getRealm().getConfiguration().data.sendNewRawValues == RecordDataValues.BODY) {
         record.set(RecordLabelRich.Body.NEW_RAW_VALUES.path, Field.createListMap(fleet.getVesselReal().getRawFields()), true);
      }

      if (this.getRealm().getConfiguration().data.sendNewHexadecimalValues == RecordDataValues.BODY) {
         record.set(RecordLabelRich.Body.NEW_HEX_VALUES.path, Field.createListMap(fleet.getVesselReal().getHexFields()), true);
      }

      if (this.getRealm().getConfiguration().data.sendNewValues == RecordDataValues.BODY) {
         if (this.getRealm().getConfiguration().data.sendPseudoColumnsNewValues == SupplementalRichDataValues.BODY) {
            LinkedHashMap endFields = new LinkedHashMap(fleet.getVesselReal().getEndFields());
            endFields.putAll(fleet.getVesselVirtual().getEndFields());
            record.set(RecordLabelRich.Body.NEW_VALUES.path, Field.createListMap(endFields), true);
         } else {
            record.set(RecordLabelRich.Body.NEW_VALUES.path, Field.createListMap(fleet.getVesselReal().getEndFields()), true);
         }
      }

      switch (this.getRealm().getConfiguration().data.sendPseudoColumnsNewValues) {
         case HEADER:
            fleet.getVesselVirtual().getEndFields().forEach((column, field) -> {
               String string = field.getValueAsString();
               String value = string == null ? "" : string;
               record.getHeader().setAttribute(String.format(RecordLabelRich.Header.PSEUDO_COLUMN_NEW_VALUE.path, column), value);
            });
            break;
         case EXTENDED:
            record.set(RecordLabelRich.Body.NEW_PSEUDO_COLUMN_VALUES.path, Field.createListMap(fleet.getVesselVirtual().getEndFields()), true);
         case BODY:
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0064, new Object[]{this.getRealm().getConfiguration().data.sendPseudoColumnsNewValues.name()});
      }

      switch (this.getRealm().getConfiguration().data.sendPrimaryKeyNewValues) {
         case HEADER:
            fleet.getVesselReal().getKeyFields().forEach((key, field) -> {
               String string = field.getValueAsString();
               String value = string == null ? "" : string;
               record.getHeader().setAttribute(String.format(RecordLabelRich.Header.PRIMARY_KEY_COLUMN_NEW_VALUE.path, key), value);
            });
            break;
         case BODY:
            record.set(RecordLabelRich.Body.PRIMARY_KEY_NEW_VALUES.path, Field.createListMap(fleet.getVesselReal().getKeyFields()), true);
         case OMIT:
            break;
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0053, new Object[]{this.getRealm().getConfiguration().data.sendPrimaryKeyNewValues.name()});
      }

      descriptor.classify(fleet);
      descriptor.identify(fleet);
   }

   protected boolean oldValuesSemanticsSupports(Short operationCode) {
      return operationCode == 3 || operationCode == 2 || DatabaseOperation.lobop(operationCode) && this.getRealm().getConfiguration().data.trackLobs();
   }

   protected boolean newValuesSemanticsSupports(Short operationCode) {
      return operationCode == 1 || operationCode == 3 || DatabaseOperation.lobop(operationCode) && this.getRealm().getConfiguration().data.trackLobs();
   }

   protected Map buildHeaderTableSpecification(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelRich.Header.TABLE_SPECIFICATION.path, rosetta.getLogMinerRecord().getTable().getJsonColumnsRich());
      return values;
   }

   protected LinkedHashMap buildBodyTableSpecification(Rosetta rosetta) {
      LinkedHashMap values = new LinkedHashMap();
      rosetta.getLogMinerRecord().getTable().getColumnsRich().forEach((key, value) -> {
         values.put(key, Field.createListMap(value.toMap()));
      });
      return values;
   }

   protected Map buildHeaderPrimaryKeySpecification(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelRich.Header.TABLE_SPECIFICATION.path, rosetta.getLogMinerRecord().getTable().getJsonPrimaryRich());
      return values;
   }

   protected LinkedHashMap buildBodyPrimaryKeySpecification(Rosetta rosetta) {
      LinkedHashMap values = new LinkedHashMap();
      rosetta.getLogMinerRecord().getTable().getPrimaryRich().forEach((key, value) -> {
         values.put(key, Field.createListMap(value.toMap()));
      });
      return values;
   }

   protected Map buildHeaderNumericColumnsDigitsStructure(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      rosetta.getLogMinerRecord().getTable().getColumns().forEach((id, column) -> {
         if (column.getVariety().jdbc != null && (column.getVariety().jdbc == JDBCType.DECIMAL || column.getVariety().jdbc == JDBCType.NUMERIC)) {
            values.put(String.format(RecordLabelRich.Header.NUMERIC_PRECISION.path, column.getName()), column.getPrecision().toString());
            values.put(String.format(RecordLabelRich.Header.NUMERIC_SCALE.path, column.getName()), column.getScale().toString());
         }

      });
      return values;
   }

   protected void buildBodyNumericColumnsDigitsStructure(Rosetta rosetta, String column, Field field) {
      field.setAttribute(RecordLabelRich.Body.Attribute.PRECISION.attribute, ((TableColumn)rosetta.getLogMinerRecord().getTable().getColumnsNames().get(column)).getPrecision().toString());
      field.setAttribute(RecordLabelRich.Body.Attribute.SCALE.attribute, ((TableColumn)rosetta.getLogMinerRecord().getTable().getColumnsNames().get(column)).getScale().toString());
   }

   protected LinkedHashMap buildBodyNumericColumnsDigitsStructure(Rosetta rosetta) {
      LinkedHashMap values = new LinkedHashMap();
      rosetta.getLogMinerRecord().getTable().getColumns().forEach((id, column) -> {
         if (column.getVariety().jdbc != null && (column.getVariety().jdbc == JDBCType.DECIMAL || column.getVariety().jdbc == JDBCType.NUMERIC)) {
            LinkedHashMap digitsStructure = new LinkedHashMap();
            digitsStructure.put(RecordLabelRich.Body.PRECISION.path, Field.create(column.getPrecision()));
            digitsStructure.put(RecordLabelRich.Body.SCALE.path, Field.create(column.getScale()));
            values.put(column.getName(), Field.createListMap(digitsStructure));
         }

      });
      return values;
   }

   protected Map buildHeaderChangeControlValues(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelRich.Header.USER.path, rosetta.getLogMinerRecord().getRow().getUserName());
      values.put(RecordLabelRich.Header.TRANSACTION.path, rosetta.getLogMinerRecord().getRow().getTransaction());
      values.put(RecordLabelRich.Header.JDBC_VENDOR.path, this.getRealm().getVendor());
      values.put(RecordLabelRich.Header.SCHEMA.path, rosetta.getLogMinerRecord().getTable().getSchema());
      values.put(RecordLabelRich.Header.TABLE.path, rosetta.getLogMinerRecord().getTable().getName());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_SCHEMA.path, rosetta.getLogMinerRecord().getTable().getSchema());
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_TABLE.path, rosetta.getLogMinerRecord().getTable().getName());
      if (rosetta.getLogMinerRecord().getRow().getOperationCode() == DatabaseOperation.DDL.code) {
         values.put(RecordLabelRich.Header.OPERATION_NAME.path, "TRUNCATE");
         values.put(RecordLabelRich.Header.OPERATION_CODE.path, DatabaseOperation.TRUNCATE_CODE.toString());
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_NAME.path, "TRUNCATE");
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_CODE.path, DatabaseOperation.TRUNCATE_CODE.toString());
      } else {
         values.put(RecordLabelRich.Header.OPERATION_NAME.path, rosetta.getLogMinerRecord().getRow().getOperation());
         values.put(RecordLabelRich.Header.OPERATION_CODE.path, rosetta.getLogMinerRecord().getRow().getOperationCode().toString());
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_NAME.path, rosetta.getLogMinerRecord().getRow().getOperation());
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_CODE.path, rosetta.getLogMinerRecord().getRow().getOperationCode().toString());
      }

      values.put(RecordLabelRich.Header.ROW.path, rosetta.getLogMinerRecord().getRow().getRowId());
      values.put(RecordLabelRich.Header.INSTANT.path, RuntimeConstants.SIMPLE_LOCAL_DATETIME_FORMATTER.format(rosetta.getLogMinerRecord().getRow().getTimestamp()));
      values.put(RecordLabelRich.Header.CHANGE.path, rosetta.getLogMinerRecord().getRow().getChange().toPlainString());
      values.put(RecordLabelRich.Header.RECORD_SET_ID.path, rosetta.getLogMinerRecord().getRow().getRecordSetId());
      values.put(RecordLabelRich.Header.SQL_SEQUENCE_NUMBER.path, rosetta.getLogMinerRecord().getRow().getSqlSequenceNumber().toPlainString());
      values.put(RecordLabelRich.Header.SEQUENCE.path, rosetta.getLogMinerRecord().getRow().getSequence().toPlainString());
      values.put(RecordLabelRich.Header.ORDINAL_ORACLE.path, rosetta.getLogMinerRecord().getRow().getSequence().toPlainString());
      values.put(RecordLabelRich.Header.ORDINAL_COLLECTOR.path, Long.toString(this.ordinal.getAndIncrement()));
      return values;
   }

   protected Map buildBodyChangeControlValues(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelRich.Body.USER.path, Field.create(rosetta.getLogMinerRecord().getRow().getUserName()));
      values.put(RecordLabelRich.Body.TRANSACTION.path, Field.create(rosetta.getLogMinerRecord().getRow().getTransaction()));
      values.put(RecordLabelRich.Body.SCHEMA.path, Field.create(rosetta.getLogMinerRecord().getTable().getSchema()));
      values.put(RecordLabelRich.Body.TABLE.path, Field.create(rosetta.getLogMinerRecord().getTable().getName()));
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_SCHEMA.path, Field.create(rosetta.getLogMinerRecord().getTable().getSchema()));
      values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_TABLE.path, Field.create(rosetta.getLogMinerRecord().getTable().getName()));
      if (rosetta.getLogMinerRecord().getRow().getOperationCode() == DatabaseOperation.DDL.code) {
         values.put(RecordLabelRich.Body.OPERATION_NAME.path, Field.create("TRUNCATE"));
         values.put(RecordLabelRich.Body.OPERATION_CODE.path, Field.create(DatabaseOperation.TRUNCATE_CODE.toString()));
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_NAME.path, Field.create("TRUNCATE"));
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_CODE.path, Field.create(DatabaseOperation.TRUNCATE_CODE.toString()));
      } else {
         values.put(RecordLabelRich.Body.OPERATION_NAME.path, Field.create(rosetta.getLogMinerRecord().getRow().getOperation()));
         values.put(RecordLabelRich.Body.OPERATION_CODE.path, Field.create(rosetta.getLogMinerRecord().getRow().getOperationCode()));
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_NAME.path, Field.create(rosetta.getLogMinerRecord().getRow().getOperation()));
         values.put(RecordLabelBasic.Header.ORACLE_REDO_LOG_OPERATION_CODE.path, Field.create(rosetta.getLogMinerRecord().getRow().getOperationCode()));
      }

      values.put(RecordLabelRich.Body.ROW.path, Field.create(rosetta.getLogMinerRecord().getRow().getRowId()));
      values.put(RecordLabelRich.Body.INSTANT.path, Field.createZonedDateTime(rosetta.getLogMinerRecord().getRow().getTimestamp().atZone(this.getRealm().getDataHandler().getDatabaseTimeZone().toZoneId())));
      values.put(RecordLabelRich.Body.CHANGE.path, Field.create(rosetta.getLogMinerRecord().getRow().getChange()));
      values.put(RecordLabelRich.Body.RECORD_SET_ID.path, Field.create(rosetta.getLogMinerRecord().getRow().getRecordSetId()));
      values.put(RecordLabelRich.Body.SQL_SEQUENCE_NUMBER.path, Field.create(rosetta.getLogMinerRecord().getRow().getSqlSequenceNumber()));
      values.put(RecordLabelRich.Body.SEQUENCE.path, Field.create(rosetta.getLogMinerRecord().getRow().getSequence()));
      values.put(RecordLabelRich.Body.ORDINAL_ORACLE.path, Field.create(rosetta.getLogMinerRecord().getRow().getSequence()));
      values.put(RecordLabelRich.Body.ORDINAL_COLLECTOR.path, Field.create(this.ordinal.getAndIncrement()));
      return values;
   }

   protected Map buildHeaderRedoStatement(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelRich.Header.REDO_VALUE.path, rosetta.getLogMinerRecord().getRow().getRedoValue().toPlainString());
      values.put(RecordLabelRich.Header.REDO_STATEMENT.path, rosetta.getLogMinerRecord().getRow().getRedoStatement());
      return values;
   }

   protected Map buildBodyRedoStatement(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelRich.Body.REDO_VALUE.path, Field.create(rosetta.getLogMinerRecord().getRow().getRedoValue()));
      values.put(RecordLabelRich.Body.REDO_STATEMENT.path, Field.create(rosetta.getLogMinerRecord().getRow().getRedoStatement()));
      return values;
   }

   protected Map buildHeaderUndoStatement(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelRich.Header.UNDO_VALUE.path, rosetta.getLogMinerRecord().getRow().getUndoValue().toPlainString());
      values.put(RecordLabelRich.Header.UNDO_STATEMENT.path, rosetta.getLogMinerRecord().getRow().getUndoStatement());
      return values;
   }

   protected Map buildBodyUndoStatement(Rosetta rosetta) {
      Map values = new LinkedHashMap();
      values.put(RecordLabelRich.Body.UNDO_VALUE.path, Field.create(rosetta.getLogMinerRecord().getRow().getUndoValue()));
      values.put(RecordLabelRich.Body.UNDO_STATEMENT.path, Field.create(rosetta.getLogMinerRecord().getRow().getUndoStatement()));
      return values;
   }
}
