package com.streamsets.pipeline.stage.processor.javascript;

import com.streamsets.datacollector.java.specifics.JavaVersionSpecifics;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.script.ScriptEngine;

public class JavaScriptObjectFactory extends ScriptObjectFactory {
   private static final Class SCRIPT_OBJECT_MIRROR_CLASS;
   private static final Method IS_ARRAY_METHOD;
   private static final Method ENTRY_SET_METHOD;
   private static final String REFLECTION_ERROR_MESSAGE = "Error performing reflection on " + System.getProperty("java.version") + ". Please report: ";

   public JavaScriptObjectFactory(ScriptEngine engine, Stage.Context context, ScriptRecordType scriptRecordType) {
      super(engine, context, scriptRecordType);
   }

   protected Field scriptToField(Object scriptObject, Record record, String path) {
      Field field;
      if (scriptObject != null) {
         ArrayList fields;
         LinkedHashMap mapfields;
         Iterator var7;
         Object listObj;
         if (SCRIPT_OBJECT_MIRROR_CLASS.isInstance(scriptObject)) {
            try {
               Set set = (Set)ENTRY_SET_METHOD.invoke(scriptObject);
               Map.Entry entry;
               if ((Boolean)IS_ARRAY_METHOD.invoke(scriptObject)) {
                  fields = new ArrayList(set.size());
                  var7 = set.iterator();

                  while(var7.hasNext()) {
                     listObj = var7.next();
                     entry = (Map.Entry)listObj;
                     fields.add(this.scriptToField(entry.getValue(), record, this.composeMapPath(path, (String)entry.getKey())));
                  }

                  field = Field.create(fields);
               } else {
                  mapfields = new LinkedHashMap();
                  var7 = set.iterator();

                  while(var7.hasNext()) {
                     listObj = var7.next();
                     entry = (Map.Entry)listObj;
                     mapfields.put((String)entry.getKey(), this.scriptToField(entry.getValue(), record, this.composeMapPath(path, (String)entry.getKey())));
                  }

                  field = Field.create(mapfields);
               }
            } catch (Exception var10) {
               throw new RuntimeException(var10);
            }
         } else if (scriptObject instanceof Map) {
            Map mapScriptObject = (Map)scriptObject;
            mapfields = new LinkedHashMap();
            var7 = mapScriptObject.entrySet().iterator();

            while(var7.hasNext()) {
               Map.Entry entry = (Map.Entry)var7.next();
               mapfields.put(entry.getKey().toString(), this.scriptToField(mapScriptObject.get(entry.getKey()), record, this.composeMapPath(path, entry.getKey().toString())));
            }

            boolean isListMap = scriptObject instanceof ScriptObjectFactory.MapInfo && ((ScriptObjectFactory.MapInfo)scriptObject).isListMap();
            field = isListMap ? Field.createListMap(mapfields) : Field.create(mapfields);
         } else if (scriptObject instanceof List) {
            List listScriptObject = (List)scriptObject;
            fields = new ArrayList(listScriptObject.size());

            for(int i = 0; i < listScriptObject.size(); ++i) {
               listObj = listScriptObject.get(i);
               fields.add(this.scriptToField(listObj, record, this.composeArrayPath(path, i)));
            }

            field = Field.create(fields);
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

   static {
      try {
         SCRIPT_OBJECT_MIRROR_CLASS = JavaVersionSpecifics.getCurrentVersionSpecifics().getScriptObjectMirrorClass(JavaScriptObjectFactory.class.getClassLoader());
         IS_ARRAY_METHOD = SCRIPT_OBJECT_MIRROR_CLASS.getMethod("isArray");
         ENTRY_SET_METHOD = SCRIPT_OBJECT_MIRROR_CLASS.getMethod("entrySet");
      } catch (Exception var1) {
         throw new RuntimeException(REFLECTION_ERROR_MESSAGE + var1, var1);
      }
   }
}
