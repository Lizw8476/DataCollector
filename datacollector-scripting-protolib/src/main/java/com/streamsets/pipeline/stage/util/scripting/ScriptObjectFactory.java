package com.streamsets.pipeline.stage.util.scripting;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FileRef;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.script.ScriptEngine;

public class ScriptObjectFactory {
   protected final ScriptEngine engine;
   protected final Stage.Context context;
   private final ScriptRecordType scriptRecordType;
   public static final Pattern PATTERN = Pattern.compile("\\W", 2);

   public ScriptObjectFactory(ScriptEngine engine, Stage.Context context, ScriptRecordType scriptRecordType) {
      this.engine = engine;
      this.context = context;
      this.scriptRecordType = scriptRecordType;
   }

   public ScriptRecord createScriptRecord(Record record) {
      if (this.scriptRecordType == ScriptRecordType.SDC_RECORDS) {
         return new SdcScriptRecord(record);
      } else {
         Object scriptValue = null;
         if (record.get() != null) {
            scriptValue = this.fieldToScript(record.get());
         }

         return new NativeScriptRecord(record, scriptValue);
      }
   }

   public Record getRecord(ScriptRecord scriptRecord) {
      if (scriptRecord instanceof SdcScriptRecord) {
         return ((SdcScriptRecord)scriptRecord).sdcRecord;
      } else {
         NativeScriptRecord nativeScriptRecord = (NativeScriptRecord)scriptRecord;
         Record record = nativeScriptRecord.sdcRecord;
         Field field = this.scriptToField(nativeScriptRecord.value, record, "");
         record.set(field);
         this.updateRecordHeader(nativeScriptRecord.attributes, record);
         return record;
      }
   }

   public void putInMap(Object obj, Object key, Object value) {
      ((Map)obj).put(key, value);
   }

   public Object createMap(boolean isListMap) {
      return new LinkedHashMapWithMapInfo(isListMap);
   }

   public Object createArray(List elements) {
      return elements;
   }

   protected Object fieldToScript(Field field) {
      Object scriptObject = null;
      if (field != null) {
         scriptObject = field.getValue();
         if (scriptObject != null) {
            switch (field.getType()) {
               case MAP:
               case LIST_MAP:
                  Map fieldMap = (Map)scriptObject;
                  Object scriptMap = this.createMap(field.getType() == Type.LIST_MAP);
                  Iterator var9 = fieldMap.entrySet().iterator();

                  while(var9.hasNext()) {
                     Map.Entry entry = (Map.Entry)var9.next();
                     this.putInMap(scriptMap, entry.getKey(), this.fieldToScript((Field)entry.getValue()));
                  }

                  scriptObject = scriptMap;
                  break;
               case LIST:
                  List fieldArray = (List)scriptObject;
                  List scripArrayElements = new ArrayList();
                  Iterator var7 = fieldArray.iterator();

                  while(var7.hasNext()) {
                     Field aFieldArray = (Field)var7.next();
                     scripArrayElements.add(this.fieldToScript(aFieldArray));
                  }

                  scriptObject = this.createArray(scripArrayElements);
                  break;
               case FILE_REF:
                  scriptObject = new ScriptFileRefImpl(field.getValueAsFileRef(), this.context);
            }
         }
      }

      return scriptObject;
   }

   protected static String singleQuoteEscape(String path) {
      if (path != null) {
         Matcher matcher = PATTERN.matcher(path);
         if (matcher.find()) {
            path = path.replace("\\", "\\\\").replace("\"", "\\\"").replace("'", "\\\\'");
            return "'" + path + "'";
         }
      }

      return path;
   }

   protected String composeMapPath(String parent, String mapEntry) {
      return parent + "/" + singleQuoteEscape(mapEntry);
   }

   protected String composeArrayPath(String parent, int arrayIndex) {
      return parent + "[" + arrayIndex + "]";
   }

   protected void updateRecordHeader(Map header, Record record) {
      Iterator var3 = header.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         record.getHeader().setAttribute((String)entry.getKey(), (String)entry.getValue());
      }

      Set removedHeaders = new HashSet(record.getHeader().getAttributeNames());
      removedHeaders.removeAll(header.keySet());
      Iterator var7 = removedHeaders.iterator();

      while(var7.hasNext()) {
         String removedHeader = (String)var7.next();
         record.getHeader().deleteAttribute(removedHeader);
      }

   }

   protected Field scriptToField(Object scriptObject, Record record, String path) {
      Field field;
      if (scriptObject != null) {
         if (scriptObject instanceof Map) {
            Map scriptMap = (Map)scriptObject;
            LinkedHashMap fieldMap = new LinkedHashMap();
            Iterator var7 = scriptMap.entrySet().iterator();

            while(var7.hasNext()) {
               Map.Entry entry = (Map.Entry)var7.next();
               fieldMap.put((String)entry.getKey(), this.scriptToField(entry.getValue(), record, this.composeMapPath(path, (String)entry.getKey())));
            }

            boolean isListMap = scriptObject instanceof MapInfo && ((MapInfo)scriptObject).isListMap();
            field = isListMap ? Field.createListMap(fieldMap) : Field.create(fieldMap);
         } else if (scriptObject instanceof List) {
            List scriptArray = (List)scriptObject;
            List fieldArray = new ArrayList(scriptArray.size());

            for(int i = 0; i < scriptArray.size(); ++i) {
               Object element = scriptArray.get(i);
               fieldArray.add(this.scriptToField(element, record, this.composeArrayPath(path, i)));
            }

            field = Field.create(fieldArray);
         } else {
            field = this.convertPrimitiveObject(scriptObject);
         }
      } else {
         Field originalField = record.get(path);
         if (originalField != null) {
            field = Field.create(originalField.getType(), null);
         } else {
            field = Field.create(null);
         }
      }

      return field;
   }

   protected Field convertPrimitiveObject(Object scriptObject) {
      Field field;
      if (scriptObject instanceof Boolean) {
         field = Field.create((Boolean)scriptObject);
      } else if (scriptObject instanceof Character) {
         field = Field.create((Character)scriptObject);
      } else if (scriptObject instanceof Byte) {
         field = Field.create((Byte)scriptObject);
      } else if (scriptObject instanceof Short) {
         field = Field.create((Short)scriptObject);
      } else if (scriptObject instanceof Integer) {
         field = Field.create((Integer)scriptObject);
      } else if (scriptObject instanceof Long) {
         field = Field.create((Long)scriptObject);
      } else if (scriptObject instanceof Float) {
         field = Field.create((Float)scriptObject);
      } else if (scriptObject instanceof Double) {
         field = Field.create((Double)scriptObject);
      } else if (scriptObject instanceof Date) {
         field = Field.createDatetime((Date)scriptObject);
      } else if (scriptObject instanceof BigDecimal) {
         field = Field.create((BigDecimal)scriptObject);
      } else if (scriptObject instanceof String) {
         field = Field.create((String)scriptObject);
      } else if (scriptObject instanceof byte[]) {
         field = Field.create((byte[])scriptObject);
      } else if (scriptObject instanceof ScriptFileRef) {
         field = Field.create(this.getFileRefFromScriptFileRef((ScriptFileRef)scriptObject));
      } else {
         field = ScriptTypedNullObject.getTypedNullFieldFromScript(scriptObject);
         if (field == null) {
            if (scriptObject == null) {
               field = Field.create(Type.STRING, null);
            } else {
               field = Field.create(scriptObject.toString());
            }
         }
      }

      return field;
   }

   protected FileRef getFileRefFromScriptFileRef(ScriptFileRef scriptObject) {
      return ((ScriptFileRefImpl)scriptObject).fileRef;
   }

   private static class LinkedHashMapWithMapInfo extends LinkedHashMap implements MapInfo {
      private final boolean isListMap;

      public LinkedHashMapWithMapInfo(boolean isListMap) {
         this.isListMap = isListMap;
      }

      public boolean isListMap() {
         return this.isListMap;
      }
   }

   private class ScriptFileRefImpl implements ScriptFileRef {
      private final FileRef fileRef;
      private final Stage.Context context;

      ScriptFileRefImpl(FileRef fileRef, Stage.Context context) {
         this.fileRef = fileRef;
         this.context = context;
      }

      public InputStream getInputStream() throws IOException {
         return (InputStream)this.fileRef.createInputStream(this.context, InputStream.class);
      }
   }

   public interface MapInfo {
      boolean isListMap();
   }

   public interface ScriptFileRef {
      InputStream getInputStream() throws IOException;
   }
}
