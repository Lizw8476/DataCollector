package com.streamsets.pipeline.stage.origin.jdbc.cdc.definition;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OracleCDCOriginSetting implements Label {
   CONNECTION_TYPE("configuration.hikari.connection.connectionType"),
   DATA_HANDLER("configuration.workbench.dataHandler"),
   INITIAL_CHANGE("configuration.oracle.initialChange"),
   INITIAL_INSTANT("configuration.oracle.initialInstant"),
   LARGE_DATA_TYPES("configuration.data.largeDataTypes"),
   MAX_BATCH_VAULT_SIZE("configuration.tuning.maxBatchVaultSize"),
   MAX_BATCH_WAIT_TIME("configuration.tuning.maxBatchWaitTime"),
   PLUGGABLE_DATABASE("configuration.hikari.pluggableDatabase"),
   RING_BUFFER_SIZE("configuration.tuning.ringBufferSize"),
   RECORD_FORMAT("configuration.data.recordFormat"),
   SEND_CHANGE_CONTROL_VALUES("configuration.data.sendChangeControlValues"),
   SEND_NEW_HEXADECIMAL_VALUES("configuration.data.sendNewHexadecimalValues"),
   SEND_NEW_RAW_VALUES("configuration.data.sendNewRawValues"),
   SEND_NEW_VALUES("configuration.data.sendNewValues"),
   SEND_NUMERIC_COLUMNS_DIGITS_STRUCTURE("configuration.data.sendNumericColumnsDigitsStructure"),
   SEND_OLD_HEXADECIMAL_VALUES("configuration.data.sendOldHexadecimalValues"),
   SEND_OLD_RAW_VALUES("configuration.data.sendOldRawValues"),
   SEND_OLD_VALUES("configuration.data.sendOldValues"),
   SEND_PRIMARY_KEY_DEFINITION("configuration.data.sendPrimaryKeyDefinition"),
   SEND_PRIMARY_KEY_NEW_VALUES("configuration.data.sendPrimaryKeyNewValues"),
   SEND_PRIMARY_KEY_OLD_VALUES("configuration.data.sendPrimaryKeyOldValues"),
   SEND_PSEUDO_COLUMNS_NEW_VALUES("configuration.data.sendPseudoColumnsNewValues"),
   SEND_PSEUDO_COLUMNS_OLD_VALUES("configuration.data.sendPseudoColumnsOldValues"),
   SEND_REDO_STATEMENT("configuration.data.sendRedoStatement"),
   SEND_TABLE_DEFINITION("configuration.data.sendTableDefinition"),
   SEND_UNDO_STATEMENT("configuration.data.sendUndoStatement"),
   START_MODE("configuration.hikari.connection.connectionType"),
   TRUNCATE_HANDLING("configuration.oracle.truncateHandling"),
   WINDOW_MODE("configuration.hikari.oracle.windowMode");

   private final String label;

   private OracleCDCOriginSetting(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OracleCDCOriginSetting[] $values() {
      return new OracleCDCOriginSetting[]{CONNECTION_TYPE, DATA_HANDLER, INITIAL_CHANGE, INITIAL_INSTANT, LARGE_DATA_TYPES, MAX_BATCH_VAULT_SIZE, MAX_BATCH_WAIT_TIME, PLUGGABLE_DATABASE, RING_BUFFER_SIZE, RECORD_FORMAT, SEND_CHANGE_CONTROL_VALUES, SEND_NEW_HEXADECIMAL_VALUES, SEND_NEW_RAW_VALUES, SEND_NEW_VALUES, SEND_NUMERIC_COLUMNS_DIGITS_STRUCTURE, SEND_OLD_HEXADECIMAL_VALUES, SEND_OLD_RAW_VALUES, SEND_OLD_VALUES, SEND_PRIMARY_KEY_DEFINITION, SEND_PRIMARY_KEY_NEW_VALUES, SEND_PRIMARY_KEY_OLD_VALUES, SEND_PSEUDO_COLUMNS_NEW_VALUES, SEND_PSEUDO_COLUMNS_OLD_VALUES, SEND_REDO_STATEMENT, SEND_TABLE_DEFINITION, SEND_UNDO_STATEMENT, START_MODE, TRUNCATE_HANDLING, WINDOW_MODE};
   }

   public static final class PropertyPath {
      public static final String RECORD_FORMAT = "configuration.data.recordFormat";
      public static final String SEND_CHANGE_CONTROL_VALUES = "configuration.data.sendChangeControlValues";
      public static final String SEND_NEW_HEXADECIMAL_VALUES = "configuration.data.sendNewHexadecimalValues";
      public static final String SEND_NEW_RAW_VALUES = "configuration.data.sendNewRawValues";
      public static final String SEND_NEW_VALUES = "configuration.data.sendNewValues";
      public static final String SEND_NUMERIC_COLUMNS_DIGITS_STRUCTURE = "configuration.data.sendNumericColumnsDigitsStructure";
      public static final String SEND_OLD_HEXADECIMAL_VALUES = "configuration.data.sendOldHexadecimalValues";
      public static final String SEND_OLD_RAW_VALUES = "configuration.data.sendOldRawValues";
      public static final String SEND_OLD_VALUES = "configuration.data.sendOldValues";
      public static final String SEND_PRIMARY_KEY_DEFINITION = "configuration.data.sendPrimaryKeyDefinition";
      public static final String SEND_PRIMARY_KEY_NEW_VALUES = "configuration.data.sendPrimaryKeyNewValues";
      public static final String SEND_PRIMARY_KEY_OLD_VALUES = "configuration.data.sendPrimaryKeyOldValues";
      public static final String SEND_PSEUDO_COLUMNS_NEW_VALUES = "configuration.data.sendPseudoColumnsNewValues";
      public static final String SEND_PSEUDO_COLUMNS_OLD_VALUES = "configuration.data.sendPseudoColumnsOldValues";
      public static final String SEND_REDO_STATEMENT = "configuration.data.sendRedoStatement";
      public static final String SEND_TABLE_DEFINITION = "configuration.data.sendTableDefinition";
      public static final String SEND_UNDO_STATEMENT = "configuration.data.sendUndoStatement";
      public static final String INITIAL_CHANGE = "configuration.oracle.initialChange";
      public static final String INITIAL_INSTANT = "configuration.oracle.initialInstant";
      public static final String TRUNCATE_HANDLING = "configuration.oracle.truncateHandling";
      public static final String PLUGGABLE_DATABASE = "configuration.hikari.pluggableDatabase";
      public static final String CONNECTION_TYPE = "configuration.hikari.connection.connectionType";
      public static final String START_MODE = "configuration.hikari.oracle.startMode";
      public static final String WINDOW_MODE = "configuration.hikari.oracle.windowMode";
      public static final String MAX_BATCH_VAULT_SIZE = "configuration.tuning.maxBatchVaultSize";
      public static final String MAX_BATCH_WAIT_TIME = "configuration.tuning.maxBatchWaitTime";
      public static final String RING_BUFFER_SIZE = "configuration.tuning.ringBufferSize";
      public static final String DATA_HANDLER = "configuration.workbench.dataHandler";
      public static final String LARGE_DATA_TYPES = "configuration.data.largeDataTypes";
   }

   public static final class PropertyAnchor {
      public static final String CONNECTION_TYPE = "^configuration.hikari.connection.connectionType";
      public static final String DATA_HANDLER = "^configuration.workbench.dataHandler";
      public static final String INITIAL_CHANGE = "^configuration.oracle.initialChange";
      public static final String INITIAL_INSTANT = "^configuration.oracle.initialInstant";
      public static final String LARGE_DATA_TYPES = "^configuration.data.largeDataTypes";
      public static final String MAX_BATCH_VAULT_SIZE = "^configuration.tuning.maxBatchVaultSize";
      public static final String MAX_BATCH_WAIT_TIME = "^configuration.tuning.maxBatchWaitTime";
      public static final String PLUGGABLE_DATABASE = "^configuration.hikari.pluggableDatabase";
      public static final String RING_BUFFER_SIZE = "^configuration.tuning.ringBufferSize";
      public static final String RECORD_FORMAT = "^configuration.data.recordFormat";
      public static final String SEND_CHANGE_CONTROL_VALUES = "^configuration.data.sendChangeControlValues";
      public static final String SEND_NEW_HEXADECIMAL_VALUES = "^configuration.data.sendNewHexadecimalValues";
      public static final String SEND_NEW_RAW_VALUES = "^configuration.data.sendNewRawValues";
      public static final String SEND_NEW_VALUES = "^configuration.data.sendNewValues";
      public static final String SEND_NUMERIC_COLUMNS_DIGITS_STRUCTURE = "^configuration.data.sendNumericColumnsDigitsStructure";
      public static final String SEND_OLD_HEXADECIMAL_VALUES = "^configuration.data.sendOldHexadecimalValues";
      public static final String SEND_OLD_RAW_VALUES = "^configuration.data.sendOldRawValues";
      public static final String SEND_OLD_VALUES = "^configuration.data.sendOldValues";
      public static final String SEND_PRIMARY_KEY_DEFINITION = "^configuration.data.sendPrimaryKeyDefinition";
      public static final String SEND_PRIMARY_KEY_NEW_VALUES = "^configuration.data.sendPrimaryKeyNewValues";
      public static final String SEND_PRIMARY_KEY_OLD_VALUES = "^configuration.data.sendPrimaryKeyOldValues";
      public static final String SEND_PSEUDO_COLUMNS_NEW_VALUES = "^configuration.data.sendPseudoColumnsNewValues";
      public static final String SEND_PSEUDO_COLUMNS_OLD_VALUES = "^configuration.data.sendPseudoColumnsOldValues";
      public static final String SEND_REDO_STATEMENT = "^configuration.data.sendRedoStatement";
      public static final String SEND_TABLE_DEFINITION = "^configuration.data.sendTableDefinition";
      public static final String SEND_UNDO_STATEMENT = "^configuration.data.sendUndoStatement";
      public static final String START_MODE = "^configuration.hikari.connection.connectionType";
      public static final String TRUNCATE_HANDLING = "^configuration.oracle.truncateHandling";
      public static final String WINDOW_MODE = "^configuration.hikari.oracle.windowMode";
   }

   public static final class PropertyLocator {
      public static final String CONNECTION_TYPE = "connectionType";
      public static final String DATA_HANDLER = "dataHandler";
      public static final String INITIAL_CHANGE = "initialChange";
      public static final String INITIAL_INSTANT = "initialInstant";
      public static final String LARGE_DATA_TYPES = "largeDataTypes";
      public static final String MAX_BATCH_VAULT_SIZE = "maxBatchVaultSize";
      public static final String MAX_BATCH_WAIT_TIME = "maxBatchWaitTime";
      public static final String RECORD_FORMAT = "recordFormat";
      public static final String SEND_CHANGE_CONTROL_VALUES = "sendChangeControlValues";
      public static final String SEND_NEW_HEXADECIMAL_VALUES = "sendNewHexadecimalValues";
      public static final String SEND_NEW_RAW_VALUES = "sendNewRawValues";
      public static final String SEND_NEW_VALUES = "sendNewValues";
      public static final String SEND_NUMERIC_COLUMNS_DIGITS_STRUCTURE = "sendNumericColumnsDigitsStructure";
      public static final String SEND_OLD_HEXADECIMAL_VALUES = "sendOldHexadecimalValues";
      public static final String SEND_OLD_RAW_VALUES = "sendOldRawValues";
      public static final String SEND_OLD_VALUES = "sendOldValues";
      public static final String PLUGGABLE_DATABASE = "pluggableDatabase";
      public static final String RING_BUFFER_SIZE = "ringBufferSize";
      public static final String SEND_PRIMARY_KEY_DEFINITION = "sendPrimaryKeyDefinition";
      public static final String SEND_PRIMARY_KEY_NEW_VALUES = "sendPrimaryKeyNewValues";
      public static final String SEND_PRIMARY_KEY_OLD_VALUES = "sendPrimaryKeyOldValues";
      public static final String SEND_PSEUDO_COLUMNS_NEW_VALUES = "sendPseudoColumnsNewValues";
      public static final String SEND_PSEUDO_COLUMNS_OLD_VALUES = "sendPseudoColumnsOldValues";
      public static final String SEND_REDO_STATEMENT = "sendRedoStatement";
      public static final String START_MODE = "startMode";
      public static final String SEND_TABLE_DEFINITION = "sendTableDefinition";
      public static final String TRUNCATE_HANDLING = "truncateHandling";
      public static final String SEND_UNDO_STATEMENT = "sendUndoStatement";
      public static final String WINDOW_MODE = "windowMode";
   }

   public static final class BeanLocator {
      public static final String DATA = "data";
      public static final String HIKARI = "hikari";
      public static final String HIKARI_CONNECTION = "hikari.connection";
      public static final String HIKARI_ORACLE = "hikari.oracle";
      public static final String ORACLE = "oracle";
      public static final String TUNING = "tuning";
      public static final String WORKBENCH = "workbench";
   }

   public static final class ConfigurationLocator {
      public static final String CONFIGURATION = "configuration";
   }

   public static final class Symbol {
      public static final String dot = ".";
      public static final String caret = "^";
   }
}
