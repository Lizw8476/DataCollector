package com.streamsets.pipeline.stage.util.scripting;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import java.util.Date;

public class ScriptTypedNullObject {
   public static final Object NULL_BOOLEAN = new Object();
   public static final Object NULL_CHAR = new Object();
   public static final Object NULL_BYTE = new Object();
   public static final Object NULL_SHORT = new Object();
   public static final Object NULL_INTEGER = new Object();
   public static final Object NULL_LONG = new Object();
   public static final Object NULL_FLOAT = new Object();
   public static final Object NULL_DOUBLE = new Object();
   public static final Object NULL_DATE = new Object();
   public static final Object NULL_DATETIME = new Object();
   public static final Object NULL_TIME = new Object();
   public static final Object NULL_DECIMAL = new Object();
   public static final Object NULL_BYTE_ARRAY = new Object();
   public static final Object NULL_STRING = new Object();
   public static final Object NULL_LIST = new Object();
   public static final Object NULL_MAP = new Object();

   public static Object getFieldNull(Record record, String fieldPath) {
      Field f = record.get(fieldPath);
      if (f != null) {
         return f.getValue() == null ? getTypedNullFromField(f) : f.getValue();
      } else {
         return null;
      }
   }

   public static Field getTypedNullFieldFromScript(Object scriptObject) {
      Field field;
      if (scriptObject == NULL_BOOLEAN) {
         field = Field.create(Type.BOOLEAN, null);
      } else if (scriptObject == NULL_CHAR) {
         field = Field.create(Type.CHAR, null);
      } else if (scriptObject == NULL_BYTE) {
         field = Field.create(Type.BYTE, null);
      } else if (scriptObject == NULL_SHORT) {
         field = Field.create(Type.SHORT, null);
      } else if (scriptObject == NULL_INTEGER) {
         field = Field.create(Type.INTEGER, null);
      } else if (scriptObject == NULL_LONG) {
         field = Field.create(Type.LONG, null);
      } else if (scriptObject == NULL_FLOAT) {
         field = Field.create(Type.FLOAT, null);
      } else if (scriptObject == NULL_DOUBLE) {
         field = Field.create(Type.DOUBLE, null);
      } else if (scriptObject == NULL_DATE) {
         field = Field.createDate(null);
      } else if (scriptObject == NULL_DATETIME) {
         field = Field.createDatetime(null);
      } else if (scriptObject == NULL_TIME) {
         field = Field.createTime(null);
      } else if (scriptObject == NULL_DECIMAL) {
         field = Field.create(Type.DECIMAL, null);
      } else if (scriptObject == NULL_BYTE_ARRAY) {
         field = Field.create(Type.BYTE_ARRAY, null);
      } else if (scriptObject == NULL_STRING) {
         field = Field.create(Type.STRING, null);
      } else if (scriptObject == NULL_LIST) {
         field = Field.create(Type.LIST, null);
      } else if (scriptObject == NULL_MAP) {
         field = Field.create(Type.MAP, null);
      } else {
         field = null;
      }

      return field;
   }

   public static Object getTypedNullFromField(Field field) {
      switch (field.getType()) {
         case BOOLEAN:
            return NULL_BOOLEAN;
         case CHAR:
            return NULL_CHAR;
         case SHORT:
            return NULL_SHORT;
         case INTEGER:
            return NULL_INTEGER;
         case LONG:
            return NULL_LONG;
         case FLOAT:
            return NULL_FLOAT;
         case DOUBLE:
            return NULL_DOUBLE;
         case DATE:
            return NULL_DATE;
         case DATETIME:
            return NULL_DATETIME;
         case DECIMAL:
            return NULL_DECIMAL;
         case BYTE_ARRAY:
            return NULL_BYTE_ARRAY;
         case STRING:
            return NULL_STRING;
         case LIST:
            return NULL_LIST;
         case MAP:
            return NULL_MAP;
         default:
            return null;
      }
   }
}
