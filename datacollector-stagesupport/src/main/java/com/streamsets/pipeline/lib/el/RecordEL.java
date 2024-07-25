package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElConstant;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RecordEL {
   public static final String RECORD_EL_PREFIX = "record";
   private static final String RECORD_CONTEXT_VAR = "record";
   @ElConstant(
      name = "NUMBER",
      description = "Field Type Integer"
   )
   public static Field.Type INTEGER;
   @ElConstant(
      name = "BOOLEAN",
      description = "Field Type Boolean"
   )
   public static Field.Type BOOLEAN;
   @ElConstant(
      name = "BYTE",
      description = "Field Type Byte"
   )
   public static Field.Type BYTE;
   @ElConstant(
      name = "BYTE_ARRAY",
      description = "Field Type Byte Array"
   )
   public static Field.Type BYTE_ARRAY;
   @ElConstant(
      name = "CHAR",
      description = "Field Type Char"
   )
   public static Field.Type CHAR;
   @ElConstant(
      name = "DATE",
      description = "Field Type Date"
   )
   public static Field.Type DATE;
   @ElConstant(
      name = "TIME",
      description = "Field Type Time"
   )
   public static Field.Type TIME;
   @ElConstant(
      name = "DATETIME",
      description = "Field Type Date Time"
   )
   public static Field.Type DATETIME;
   @ElConstant(
      name = "DECIMAL",
      description = "Field Type Decimal"
   )
   public static Field.Type DECIMAL;
   @ElConstant(
      name = "DOUBLE",
      description = "Field Type Double"
   )
   public static Field.Type DOUBLE;
   @ElConstant(
      name = "FLOAT",
      description = "Field Type Float"
   )
   public static Field.Type FLOAT;
   @ElConstant(
      name = "LIST",
      description = "Field Type List"
   )
   public static Field.Type LIST;
   @ElConstant(
      name = "MAP",
      description = "Field Type Map"
   )
   public static Field.Type MAP;
   @ElConstant(
      name = "LIST_MAP",
      description = "Field Type List-Map"
   )
   public static Field.Type LIST_MAP;
   @ElConstant(
      name = "LONG",
      description = "Field Type Long"
   )
   public static Field.Type LONG;
   @ElConstant(
      name = "SHORT",
      description = "Field Type Short"
   )
   public static Field.Type SHORT;
   @ElConstant(
      name = "STRING",
      description = "Field Type String"
   )
   public static Field.Type STRING;

   public static Record getRecordInContext() {
      return (Record)ELEval.getVariablesInScope().getContextVariable("record");
   }

   @ElFunction(
      prefix = "record",
      name = "type",
      description = "Returns the type of the field represented by path 'fieldPath' for the record in context"
   )
   public static Field.Type getType(@ElParam("fieldPath") String fieldPath) {
      Field.Type type = null;
      Record record = getRecordInContext();
      if (record != null) {
         Field field = record.get(fieldPath);
         if (field != null) {
            type = field.getType();
         }
      }

      return type;
   }

   @ElFunction(
      prefix = "record",
      name = "value",
      description = "Returns the value of the field represented by path 'fieldPath' for the record in context"
   )
   public static Object getValue(@ElParam("fieldPath") String fieldPath) {
      Object value = null;
      Record record = getRecordInContext();
      if (record != null) {
         Field field = record.get(fieldPath);
         if (field != null) {
            value = field.getValue();
         }
      }

      return value;
   }

   @ElFunction(
      prefix = "record",
      name = "valueOrDefault",
      description = "Returns the value of the field represented by path 'fieldPath' for the record in context or the default value if the field is not present or if the field is null"
   )
   public static Object getValueOrDefault(@ElParam("fieldPath") String fieldPath, @ElParam("defaultValue") Object defaultValue) {
      Object value = null;
      Record record = getRecordInContext();
      if (record != null) {
         Field field = record.get(fieldPath);
         if (field != null && field.getValue() != null) {
            value = field.getValue();
         } else {
            value = defaultValue;
         }
      }

      return value;
   }

   @ElFunction(
      prefix = "record",
      name = "attributeOrDefault",
      description = "Returns the value of the attribute represented by 'attributeName' for the record in context or the default value if the attribute is not present or if the attribute is null"
   )
   public static Object getAttributeOrDefault(@ElParam("attributeName") String attributeName, @ElParam("defaultValue") String defaultValue) {
      Record record = getRecordInContext();
      if (record != null) {
         Object attributeValue = record.getHeader().getAttribute(attributeName);
         if (attributeValue != null) {
            return attributeValue;
         }
      }

      return defaultValue;
   }

   @ElFunction(
      prefix = "record",
      name = "exists",
      description = "Checks if the field represented by path 'fieldPath' exists in the record"
   )
   public static boolean exists(@ElParam("fieldPath") String fieldPath) {
      Record record = getRecordInContext();
      return record != null ? record.has(fieldPath) : false;
   }

   @ElFunction(
      prefix = "record",
      name = "fieldAttribute",
      description = "Returns the value of the attribute named 'attributeName' of the field specified by 'fieldPath'"
   )
   public static String getFieldAttributeValue(@ElParam("fieldPath") String fieldPath, @ElParam("attributeName") String attributeName) {
      Record record = getRecordInContext();
      if (record != null) {
         Field field = record.get(fieldPath);
         if (field != null) {
            return field.getAttribute(attributeName);
         }
      }

      return null;
   }

   @ElFunction(
      prefix = "record",
      name = "fieldAttributeOrDefault",
      description = "Returns the value of the attribute named 'attributeName' of the field specified by 'fieldPath' or the 'defaultValue' if not found "
   )
   public static String getFieldAttributeValueOrDefault(@ElParam("fieldPath") String fieldPath, @ElParam("attributeName") String attributeName, @ElParam("defaultValue") String defaultValue) {
      String value = getFieldAttributeValue(fieldPath, attributeName);
      return value != null ? value : defaultValue;
   }

   private static Object getFromHeader(HeaderProperty prop) {
      Object value = null;
      Record record = getRecordInContext();
      if (record != null) {
         switch (prop) {
            case ID:
               value = record.getHeader().getSourceId();
               break;
            case STAGE_CREATOR:
               value = record.getHeader().getStageCreator();
               break;
            case STAGES_PATH:
               value = record.getHeader().getStagesPath();
               break;
            case ERROR_STAGE:
               value = record.getHeader().getErrorStage();
               break;
            case ERROR_STAGE_LABEL:
               value = record.getHeader().getErrorStageLabel();
               break;
            case ERROR_CODE:
               value = record.getHeader().getErrorCode();
               break;
            case ERROR_MESSAGE:
               value = record.getHeader().getErrorMessage();
               break;
            case ERROR_STACK_TRACE:
               value = record.getHeader().getErrorStackTrace();
               break;
            case ERROR_DATA_COLLECTOR_ID:
               value = record.getHeader().getErrorDataCollectorId();
               break;
            case ERROR_PIPELINE_NAME:
               value = record.getHeader().getErrorPipelineName();
               break;
            case ERROR_JOB_ID:
               value = record.getHeader().getErrorJobId();
               break;
            case ERROR_JOB_NAME:
               value = record.getHeader().getErrorJobName();
               break;
            case ERROR_TIME:
               value = record.getHeader().getErrorTimestamp();
               break;
            case EVENT_TYPE:
               value = record.getHeader().getAttribute("sdc.event.type");
               break;
            case EVENT_VERSION:
               value = record.getHeader().getAttribute("sdc.event.version");
               break;
            case EVENT_CREATION:
               value = record.getHeader().getAttribute("sdc.event.creation_timestamp");
         }
      }

      return value;
   }

   @ElFunction(
      prefix = "record",
      name = "id",
      description = "Returns the id of the record in context"
   )
   public static String getId() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ID);
   }

   @ElFunction(
      prefix = "record",
      name = "creator",
      description = "Returns the id of the record in context"
   )
   public static String getStageCreator() {
      return (String)getFromHeader(RecordEL.HeaderProperty.STAGE_CREATOR);
   }

   @ElFunction(
      prefix = "record",
      name = "path",
      description = "Returns the stage path for the record in context"
   )
   public static String getStagesPath() {
      return (String)getFromHeader(RecordEL.HeaderProperty.STAGES_PATH);
   }

   @ElFunction(
      prefix = "record",
      name = "errorStage",
      description = "Returns the error stage for the record in context"
   )
   public static String getErrorStage() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_STAGE);
   }

   @ElFunction(
      prefix = "record",
      name = "errorStageLabel",
      description = "Returns the error stage label for the record in context"
   )
   public static String getErrorStageLabel() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_STAGE_LABEL);
   }

   @ElFunction(
      prefix = "record",
      name = "errorCode",
      description = "Returns the error code for the record in context"
   )
   public static String getErrorCode() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_CODE);
   }

   @ElFunction(
      prefix = "record",
      name = "errorMessage",
      description = "Returns the error message for the record in context"
   )
   public static String getErrorMessage() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_MESSAGE);
   }

   @ElFunction(
      prefix = "record",
      name = "errorStackTrace",
      description = "Returns the error stack trace for the record in context"
   )
   public static String getErrorStackTrace() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_STACK_TRACE);
   }

   @ElFunction(
      prefix = "record",
      name = "errorCollectorId",
      description = "Returns the error data collector id for the record in context"
   )
   public static String getErrorDataCollectorId() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_DATA_COLLECTOR_ID);
   }

   @ElFunction(
      prefix = "record",
      name = "errorPipeline",
      description = "Returns the error pipeline name for the record in context"
   )
   public static String getErrorPipelineName() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_PIPELINE_NAME);
   }

   @ElFunction(
      prefix = "record",
      name = "errorJobId",
      description = "Returns the error job id for the record in context"
   )
   public static String getErrorJobId() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_JOB_ID);
   }

   @ElFunction(
      prefix = "record",
      name = "errorJobName",
      description = "Returns the error job name for the record in context"
   )
   public static String getErrorJobName() {
      return (String)getFromHeader(RecordEL.HeaderProperty.ERROR_JOB_NAME);
   }

   @ElFunction(
      prefix = "record",
      name = "errorTime",
      description = "Returns the error time for the record in context"
   )
   public static long getErrorTime() {
      return (Long)getFromHeader(RecordEL.HeaderProperty.ERROR_TIME);
   }

   @ElFunction(
      prefix = "record",
      name = "eventType",
      description = "Returns type of the event for event records and null for non-event records."
   )
   public static String getEventType() {
      return (String)getFromHeader(RecordEL.HeaderProperty.EVENT_TYPE);
   }

   @ElFunction(
      prefix = "record",
      name = "eventVersion",
      description = "Returns version of the event for event records and null for non-event records."
   )
   public static String getEventVersion() {
      return (String)getFromHeader(RecordEL.HeaderProperty.EVENT_VERSION);
   }

   @ElFunction(
      prefix = "record",
      name = "eventCreation",
      description = "Returns creation time of the event for event records and null for non-event records."
   )
   public static String getEventCreationTime() {
      return (String)getFromHeader(RecordEL.HeaderProperty.EVENT_CREATION);
   }

   @ElFunction(
      prefix = "record",
      name = "attribute",
      description = "Returns a record header attribute"
   )
   public static String getAttribute(@ElParam("name") String name) {
      String attribute = null;
      Record record = getRecordInContext();
      if (record != null) {
         attribute = record.getHeader().getAttribute(name);
      }

      return attribute;
   }

   @ElFunction(
      prefix = "record",
      name = "dValue",
      description = "Returns the value of the specified header name"
   )
   public static String getDelimitedValue(@ElParam("header") String header) {
      String value = null;
      Record record = getRecordInContext();
      if (record != null) {
         Field root = record.get();
         if (root != null && root.getType() == Type.LIST && root.getValue() != null) {
            List list = root.getValueAsList();
            Iterator var5 = list.iterator();

            while(var5.hasNext()) {
               Field element = (Field)var5.next();
               if (element.getType() == Type.MAP && element.getValue() != null) {
                  Map map = element.getValueAsMap();
                  if (map.containsKey("header")) {
                     Field headerField = (Field)map.get("header");
                     if (headerField.getType() == Type.STRING && headerField.getValue() != null && headerField.getValueAsString().equals(header) && map.containsKey("value")) {
                        Field valueField = (Field)map.get("value");
                        if (valueField.getType() == Type.STRING && valueField.getValue() != null) {
                           value = valueField.getValueAsString();
                           break;
                        }
                     }
                  }
               }
            }
         }
      }

      return value;
   }

   @ElFunction(
      prefix = "record",
      name = "dExists",
      description = "Returns the value of the specified header name"
   )
   public static boolean getDelimitedExists(@ElParam("header") String header) {
      return getDelimitedValue(header) != null;
   }

   @ElFunction(
      prefix = "record",
      name = "dValueAt",
      description = "Returns the value of the specified header name"
   )
   public static String getDelimitedValueAt(@ElParam("index") int index) {
      String value = null;
      if (index >= 0) {
         Record record = getRecordInContext();
         if (record != null) {
            Field root = record.get();
            if (root != null && root.getType() == Type.LIST && root.getValue() != null) {
               List list = root.getValueAsList();
               if (index < list.size()) {
                  Field element = (Field)list.get(index);
                  if (element.getType() == Type.MAP && element.getValue() != null) {
                     Map map = element.getValueAsMap();
                     if (map.containsKey("value")) {
                        Field valueField = (Field)map.get("value");
                        if (valueField.getType() == Type.STRING && valueField.getValue() != null) {
                           value = valueField.getValueAsString();
                        }
                     }
                  }
               }
            }
         }
      }

      return value;
   }

   @ElFunction(
      prefix = "record",
      name = "dToMap",
      description = "Converts Columns to a Map"
   )
   public static Map getDelimitedAsMap() {
      Map asMap = new LinkedHashMap();
      Record record = getRecordInContext();
      if (record != null) {
         Field root = record.get();
         if (root != null && root.getType() == Type.LIST && root.getValue() != null) {
            List list = root.getValueAsList();

            for(int i = 0; i < list.size(); ++i) {
               Field element = (Field)list.get(i);
               if (element.getType() == Type.MAP && element.getValue() != null) {
                  Map map = element.getValueAsMap();
                  Field nameField = (Field)map.get("header");
                  String name;
                  if (nameField != null && nameField.getType() == Type.STRING && nameField.getValue() != null) {
                     name = nameField.getValueAsString();
                  } else {
                     name = Integer.toString(i);
                  }

                  asMap.put(name, (Field)map.get("value"));
               }
            }
         }
      }

      return asMap;
   }

   @ElFunction(
      prefix = "record",
      name = "dIndex",
      description = "Returns the index of the specific header name"
   )
   public static int getDelimitedIndex(@ElParam("header") String header) {
      return getDelimitedIndex(header, 0);
   }

   @ElFunction(
      prefix = "record",
      name = "dIsDupHeader",
      description = "Returns if a header is more than once"
   )
   public static boolean isDelimitedDuplicateHeader(@ElParam("header") String header) {
      boolean dup = false;
      int idx = getDelimitedIndex(header, 0);
      if (idx > -1) {
         dup = getDelimitedIndex(header, idx + 1) > 0;
      }

      return dup;
   }

   @ElFunction(
      prefix = "record",
      name = "dHasDupHeaders",
      description = "Returns if there are duplicate headers"
   )
   public static boolean hasDelimitedDuplicateHeaders() {
      boolean dup = false;
      Record record = getRecordInContext();
      if (record != null) {
         Field root = record.get();
         if (root != null && root.getType() == Type.LIST && root.getValue() != null) {
            Set headers = new HashSet();
            List list = root.getValueAsList();
            Iterator var5 = list.iterator();

            while(var5.hasNext()) {
               Field element = (Field)var5.next();
               if (element.getType() == Type.MAP && element.getValue() != null) {
                  Map map = element.getValueAsMap();
                  Field nameField = (Field)map.get("header");
                  if (nameField != null && nameField.getType() == Type.STRING && nameField.getValue() != null) {
                     String name = nameField.getValueAsString();
                     if (headers.contains(name)) {
                        dup = true;
                        break;
                     }

                     headers.add(name);
                  }
               }
            }
         }
      }

      return dup;
   }

   private static int getDelimitedIndex(String header, int startIndex) {
      int index = -1;
      Record record = getRecordInContext();
      if (record != null) {
         Field root = record.get();
         if (root != null && root.getType() == Type.LIST && root.getValue() != null) {
            List list = root.getValueAsList();

            for(int i = startIndex; index == -1 && i < list.size(); ++i) {
               Field element = (Field)list.get(i);
               if (element.getType() == Type.MAP && element.getValue() != null) {
                  Map map = element.getValueAsMap();
                  if (map.containsKey("header")) {
                     Field headerField = (Field)map.get("header");
                     if (headerField.getType() == Type.STRING && headerField.getValue() != null && headerField.getValueAsString().equals(header)) {
                        index = i;
                     }
                  }
               }
            }
         }
      }

      return index;
   }

   public static void setRecordInContext(ELVars variables, Record record) {
      Utils.checkNotNull(variables, "variables");
      variables.addContextVariable("record", record);
   }

   static {
      INTEGER = Type.INTEGER;
      BOOLEAN = Type.BOOLEAN;
      BYTE = Type.BYTE;
      BYTE_ARRAY = Type.BYTE_ARRAY;
      CHAR = Type.CHAR;
      DATE = Type.DATE;
      TIME = Type.TIME;
      DATETIME = Type.DATETIME;
      DECIMAL = Type.DECIMAL;
      DOUBLE = Type.DOUBLE;
      FLOAT = Type.FLOAT;
      LIST = Type.LIST;
      MAP = Type.MAP;
      LIST_MAP = Type.LIST_MAP;
      LONG = Type.LONG;
      SHORT = Type.SHORT;
      STRING = Type.STRING;
   }

   private static enum HeaderProperty {
      ID,
      STAGE_CREATOR,
      STAGES_PATH,
      ERROR_STAGE,
      ERROR_STAGE_LABEL,
      ERROR_CODE,
      ERROR_MESSAGE,
      ERROR_STACK_TRACE,
      ERROR_DATA_COLLECTOR_ID,
      ERROR_PIPELINE_NAME,
      ERROR_JOB_ID,
      ERROR_JOB_NAME,
      ERROR_TIME,
      EVENT_TYPE,
      EVENT_VERSION,
      EVENT_CREATION;

      // $FF: synthetic method
      private static HeaderProperty[] $values() {
         return new HeaderProperty[]{ID, STAGE_CREATOR, STAGES_PATH, ERROR_STAGE, ERROR_STAGE_LABEL, ERROR_CODE, ERROR_MESSAGE, ERROR_STACK_TRACE, ERROR_DATA_COLLECTOR_ID, ERROR_PIPELINE_NAME, ERROR_JOB_ID, ERROR_JOB_NAME, ERROR_TIME, EVENT_TYPE, EVENT_VERSION, EVENT_CREATION};
      }
   }
}
