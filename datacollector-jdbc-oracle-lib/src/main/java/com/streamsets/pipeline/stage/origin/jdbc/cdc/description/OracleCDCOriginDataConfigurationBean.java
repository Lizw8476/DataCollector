package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Constraint;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginGroup;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginSetting;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.AttributeDataChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.AttributeDataValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.EvictedTransactionChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.EvictedTransactionValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.MissingColumnChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.MissingColumnValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.NullColumnChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.NullColumnValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RecordDataChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RecordDataValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RecordFormatChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.RecordFormatValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.SupplementalDataChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.SupplementalDataValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.SupplementalRichDataChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.SupplementalRichDataValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.UnReadableColumnValuesValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.UnreadableColumnValuesChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.UnsupportedColumnChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.UnsupportedColumnValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.UnsupportedDataTypeChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.UnsupportedDataTypeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleDataType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class OracleCDCOriginDataConfigurationBean {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Record Format",
      description = "Use bare data records or enriched records. Use Basic format if you need full backwards compatibility with old Oracle CDC Client stage. Enriched records cannot be used yet with JDBC-like Processors or Destinations.",
      displayPosition = 10,
      group = "DATA",
      defaultValue = "BASIC"
   )
   @ValueChooserModel(RecordFormatChooserValues.class)
   public RecordFormatValues recordFormat;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Parse Statements",
      description = "Parse redo statement and place values in record.",
      displayPosition = 20,
      group = "DATA",
      defaultValue = "True"
   )
   public boolean parseRedo;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Unreadable Column Values",
      description = "How to handle operations with columns whose values cannot be decoded. Option ignored if Parse Statements is unset.",
      displayPosition = 30,
      group = "DATA",
      defaultValue = "ERROR",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"}
   )
   @ValueChooserModel(UnreadableColumnValuesChooserValues.class)
   public UnReadableColumnValuesValues unreadableColumnValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Unsupported Column Data Types",
      description = "How to handle operations with columns of unsupported data types. Option ignored if Parse Statements is unset.",
      displayPosition = 40,
      group = "DATA",
      defaultValue = "ERROR",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"}
   )
   @ValueChooserModel(UnsupportedDataTypeChooserValues.class)
   public UnsupportedDataTypeValues unsupportedDataTypes;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Missing Columns",
      description = "Behavior on columns not present in redo statement. Option ignored if Parse Statements is unset.",
      displayPosition = 50,
      group = "DATA",
      defaultValue = "DISCARD",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"}
   )
   @ValueChooserModel(MissingColumnChooserValues.class)
   public MissingColumnValues missingColumns;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Null Columns",
      description = "Behavior on values being null in redo statement. Option ignored if Parse Statements is unset.",
      displayPosition = 60,
      group = "DATA",
      defaultValue = "DISCARD",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"}
   )
   @ValueChooserModel(NullColumnChooserValues.class)
   public NullColumnValues nullColumns;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Unsupported Columns",
      description = "Behavior on values on unsupported columns in redo statement. Option ignored if Parse Statements is unset.",
      displayPosition = 70,
      group = "DATA",
      defaultValue = "KEEP",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"}
   )
   @ValueChooserModel(UnsupportedColumnChooserValues.class)
   public UnsupportedColumnValues unsupportedColumns;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Annotate Columns Availability",
      description = "Place annotation attributes about support and presence of columns and values. Option ignored if Parse Statements is unset.",
      displayPosition = 80,
      group = "DATA",
      defaultValue = "False",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"}
   )
   public boolean annotateColumnsAvailability;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Evicted Transactions",
      description = "How to handle operations in transactions whose commit was not received on time.",
      displayPosition = 90,
      group = "DATA",
      defaultValue = "ERROR"
   )
   @ValueChooserModel(EvictedTransactionChooserValues.class)
   public EvictedTransactionValues evictedTransactions;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Change Control Values",
      description = "Send control values describing the record operation.",
      displayPosition = 100,
      group = "DATA",
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   prohibitedValues = {"BODY"}
)},
      defaultValue = "HEADER"
   )
   @ValueChooserModel(SupplementalDataChooserValues.class)
   public SupplementalDataValues sendChangeControlValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Redo Statement",
      description = "Send redo statement.",
      displayPosition = 110,
      group = "DATA",
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   prohibitedValues = {"BODY"}
)},
      defaultValue = "HEADER"
   )
   @ValueChooserModel(SupplementalDataChooserValues.class)
   public SupplementalDataValues sendRedoStatement;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Undo Statement",
      description = "Send undo statement.",
      displayPosition = 120,
      group = "DATA",
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   prohibitedValues = {"BODY"}
)},
      defaultValue = "HEADER"
   )
   @ValueChooserModel(SupplementalDataChooserValues.class)
   public SupplementalDataValues sendUndoStatement;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Table Definition",
      description = "Send table definition.",
      displayPosition = 130,
      group = "DATA",
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   prohibitedValues = {"BODY"}
)},
      defaultValue = "OMIT"
   )
   @ValueChooserModel(SupplementalDataChooserValues.class)
   public SupplementalDataValues sendTableDefinition;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Primary Key Definition",
      description = "Send primary key definition.",
      displayPosition = 140,
      group = "DATA",
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   prohibitedValues = {"BODY"}
)},
      defaultValue = "HEADER"
   )
   @ValueChooserModel(SupplementalDataChooserValues.class)
   public SupplementalDataValues sendPrimaryKeyDefinition;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Numeric Columns Digits Structure",
      description = "Send precision and scale of numeric fields.",
      displayPosition = 150,
      group = "DATA",
      defaultValue = "BOTH"
   )
   @ValueChooserModel(AttributeDataChooserValues.class)
   public AttributeDataValues sendNumericColumnsDigitsStructure;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "New Values",
      description = "Send column new values. Option ignored if Parse Statements is unset.",
      displayPosition = 160,
      group = "DATA",
      defaultValue = "BODY",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"}
   )
   @ValueChooserModel(RecordDataChooserValues.class)
   public RecordDataValues sendNewValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Old Values",
      description = "Send column old values. Option ignored if Parse Statements is unset.",
      displayPosition = 170,
      group = "DATA",
      defaultValue = "OMIT",
      dependencies = {@Dependency(
   configName = "parseRedo",
   triggeredByValues = {"True"}
), @Dependency(
   configName = "recordFormat",
   triggeredByValues = {"RICH"}
)},
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   permittedValues = {"OMIT"}
)}
   )
   @ValueChooserModel(RecordDataChooserValues.class)
   public RecordDataValues sendOldValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "New Hexadecimal Values",
      description = "Send column new hexadecimal values. Option ignored if Parse Statements is unset.",
      displayPosition = 180,
      group = "DATA",
      defaultValue = "OMIT",
      dependencies = {@Dependency(
   configName = "parseRedo",
   triggeredByValues = {"True"}
), @Dependency(
   configName = "recordFormat",
   triggeredByValues = {"RICH"}
)},
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   permittedValues = {"OMIT"}
)}
   )
   @ValueChooserModel(RecordDataChooserValues.class)
   public RecordDataValues sendNewHexadecimalValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Old Hexadecimal Values",
      description = "Send column old hexadecimal values. Option ignored if Parse Statements is unset.",
      displayPosition = 190,
      group = "DATA",
      defaultValue = "OMIT",
      dependencies = {@Dependency(
   configName = "parseRedo",
   triggeredByValues = {"True"}
), @Dependency(
   configName = "recordFormat",
   triggeredByValues = {"RICH"}
)},
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   permittedValues = {"OMIT"}
)}
   )
   @ValueChooserModel(RecordDataChooserValues.class)
   public RecordDataValues sendOldHexadecimalValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "New Raw Values",
      description = "Send column new raw values. Option ignored if Parse Statements is unset.",
      displayPosition = 200,
      group = "DATA",
      defaultValue = "OMIT",
      dependencies = {@Dependency(
   configName = "parseRedo",
   triggeredByValues = {"True"}
), @Dependency(
   configName = "recordFormat",
   triggeredByValues = {"RICH"}
)},
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   permittedValues = {"OMIT"}
)}
   )
   @ValueChooserModel(RecordDataChooserValues.class)
   public RecordDataValues sendNewRawValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Old Raw Values",
      description = "Send column old raw values. Option ignored if Parse Statements is unset.",
      displayPosition = 210,
      group = "DATA",
      defaultValue = "OMIT",
      dependencies = {@Dependency(
   configName = "parseRedo",
   triggeredByValues = {"True"}
), @Dependency(
   configName = "recordFormat",
   triggeredByValues = {"RICH"}
)}
   )
   @ValueChooserModel(RecordDataChooserValues.class)
   public RecordDataValues sendOldRawValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Primary Key New Values",
      description = "Send primary key new values. Option ignored if Parse Statements is unset.",
      displayPosition = 220,
      group = "DATA",
      defaultValue = "HEADER",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"},
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   prohibitedValues = {"BODY"}
)}
   )
   @ValueChooserModel(SupplementalDataChooserValues.class)
   public SupplementalDataValues sendPrimaryKeyNewValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Primary Key Old Values",
      description = "Send primary key old values. Option ignored if Parse Statements is unset.",
      displayPosition = 230,
      group = "DATA",
      defaultValue = "HEADER",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"},
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   prohibitedValues = {"BODY"}
)}
   )
   @ValueChooserModel(SupplementalDataChooserValues.class)
   public SupplementalDataValues sendPrimaryKeyOldValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Oracle's Pseudo Columns New Values",
      description = "Send pseudo columns new values. Option ignored if Parse Statements is unset.",
      displayPosition = 240,
      group = "DATA",
      dependsOn = "parseRedo",
      triggeredByValue = {"True"},
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   prohibitedValues = {"EXTENDED"}
)},
      defaultValue = "HEADER"
   )
   @ValueChooserModel(SupplementalRichDataChooserValues.class)
   public SupplementalRichDataValues sendPseudoColumnsNewValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Oracle's Pseudo Columns Old Values",
      description = "Send pseudo columns old values. Option ignored if Parse Statements is unset.",
      displayPosition = 250,
      group = "DATA",
      defaultValue = "OMIT",
      dependencies = {@Dependency(
   configName = "parseRedo",
   triggeredByValues = {"True"}
), @Dependency(
   configName = "recordFormat",
   triggeredByValues = {"RICH"}
)},
      constraints = {@Constraint(
   constraintSetting = "^configuration.data.recordFormat",
   constraintValue = "BASIC",
   permittedValues = {"OMIT"}
)}
   )
   @ValueChooserModel(SupplementalRichDataChooserValues.class)
   public SupplementalRichDataValues sendPseudoColumnsOldValues;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Large Data Types",
      description = "Large data types to be processed by the stage.",
      displayPosition = 280,
      group = "DATA",
      defaultValue = "[]"
   )
   @ListBeanModel
   public List largeDataTypes;
   public List lobOperationCodes;
   public Map<String, String> lobMaxSizes;

   public boolean trackLobs() {
      return !this.largeDataTypes.isEmpty();
   }

   public List init(Stage.Context context, OracleCDCOriginConfigurationBean configuration) {
      List issues = new ArrayList();
      issues.addAll(this.recordFormat == RecordFormatValues.BASIC ? this.validateRecordFormatBasic(context) : this.validateRecordFormatRich(context));
      issues.addAll(this.initAndValidateLargeDataTypes(context));
      return issues;
   }

   public List validateRecordFormatBasic(Stage.Context context) {
      List issues = new ArrayList();
      if (this.sendChangeControlValues == SupplementalDataValues.BODY) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_CHANGE_CONTROL_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0041, new Object[0]));
      }

      if (this.sendRedoStatement == SupplementalDataValues.BODY) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_REDO_STATEMENT.getLabel(), OracleCDCOriginError.ORACLE_CDC_0043, new Object[0]));
      }

      if (this.sendUndoStatement == SupplementalDataValues.BODY) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_UNDO_STATEMENT.getLabel(), OracleCDCOriginError.ORACLE_CDC_0045, new Object[0]));
      }

      if (this.sendTableDefinition == SupplementalDataValues.BODY) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_TABLE_DEFINITION.getLabel(), OracleCDCOriginError.ORACLE_CDC_0047, new Object[0]));
      }

      if (this.sendPrimaryKeyDefinition == SupplementalDataValues.BODY) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_PRIMARY_KEY_DEFINITION.getLabel(), OracleCDCOriginError.ORACLE_CDC_0049, new Object[0]));
      }

      if (this.sendOldValues != RecordDataValues.OMIT) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_OLD_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0058, new Object[0]));
      }

      if (this.sendNewHexadecimalValues != RecordDataValues.OMIT) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_NEW_HEXADECIMAL_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0059, new Object[0]));
      }

      if (this.sendOldHexadecimalValues != RecordDataValues.OMIT) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_OLD_HEXADECIMAL_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0060, new Object[0]));
      }

      if (this.sendNewRawValues != RecordDataValues.OMIT) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_NEW_RAW_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0061, new Object[0]));
      }

      if (this.sendOldRawValues != RecordDataValues.OMIT) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_NEW_RAW_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0062, new Object[0]));
      }

      if (this.sendPrimaryKeyOldValues == SupplementalDataValues.BODY) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_PRIMARY_KEY_OLD_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0054, new Object[0]));
      }

      if (this.sendPrimaryKeyNewValues == SupplementalDataValues.BODY) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_PRIMARY_KEY_NEW_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0055, new Object[0]));
      }

      if (this.sendPseudoColumnsNewValues == SupplementalRichDataValues.EXTENDED) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_PSEUDO_COLUMNS_NEW_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0056, new Object[0]));
      }

      if (this.sendPseudoColumnsOldValues != SupplementalRichDataValues.OMIT) {
         issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.SEND_PSEUDO_COLUMNS_OLD_VALUES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0065, new Object[0]));
      }

      return issues;
   }

   public List validateRecordFormatRich(Stage.Context context) {
      List issues = new ArrayList();
      return issues;
   }

   public List initAndValidateLargeDataTypes(Stage.Context context) {
      List issues = new ArrayList();
      this.lobOperationCodes = new ArrayList();
      if (this.trackLobs()) {
         this.lobOperationCodes.add(Short.valueOf((short)10));
         this.lobOperationCodes.add(Short.valueOf((short)29));
         this.lobOperationCodes.add(Short.valueOf((short)11));
      }

      this.lobMaxSizes = new EnumMap(OracleDataType.class) {
         {
            this.put(OracleDataType.BLOB, Integer.MAX_VALUE);
            this.put(OracleDataType.CLOB, Integer.MAX_VALUE);
         }
      };
      Set acceptedTypes = new HashSet();
      Iterator var4 = this.largeDataTypes.iterator();

      while(true) {
         while(var4.hasNext()) {
            OracleCDCOriginLargeDataTypesConfigurationBean dataType = (OracleCDCOriginLargeDataTypesConfigurationBean)var4.next();
            if (acceptedTypes.contains(dataType.dataType.getLabel())) {
               issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.LARGE_DATA_TYPES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0076, new Object[]{dataType.dataType.getLabel()}));
            }

            acceptedTypes.add(dataType.dataType.getLabel());
            if (dataType.maxSize > -1 && dataType.maxSize <= Integer.MAX_VALUE) {
               this.lobMaxSizes.put(OracleDataType.valueOf(dataType.dataType.getLabel()), dataType.maxSize);
            } else if (dataType.maxSize < -1 || dataType.maxSize > Integer.MAX_VALUE) {
               issues.add(context.createConfigIssue(OracleCDCOriginGroup.DATA.getLabel(), OracleCDCOriginSetting.LARGE_DATA_TYPES.getLabel(), OracleCDCOriginError.ORACLE_CDC_0077, new Object[]{dataType.dataType.getLabel(), dataType.maxSize}));
            }
         }

         return issues;
      }
   }
}
