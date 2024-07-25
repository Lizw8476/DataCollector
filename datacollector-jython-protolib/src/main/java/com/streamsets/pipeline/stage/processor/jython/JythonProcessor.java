package com.streamsets.pipeline.stage.processor.jython;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.processor.scripting.AbstractScriptingProcessor;
import com.streamsets.pipeline.stage.processor.scripting.ProcessingMode;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.ScriptTypedNullObject;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;
import javax.script.ScriptEngine;
import org.python.core.PyDictionary;
import org.python.core.PyList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JythonProcessor extends AbstractScriptingProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(JythonProcessor.class);
   public static final String JYTHON_ENGINE = "jython";
   private final ScriptRecordType scriptRecordType;
   private final Boolean onScriptError;

   public JythonProcessor(ProcessingMode processingMode, String script, String initScript, String destroyScript, ScriptRecordType scriptRecordType, Map userParams, Boolean onScriptError) {
      super(LOG, "jython", Groups.JYTHON.name(), processingMode, script, initScript, destroyScript, userParams, onScriptError);
      this.scriptRecordType = scriptRecordType;
      this.onScriptError = onScriptError;
   }

   public JythonProcessor(ProcessingMode processingMode, String script) {
      this(processingMode, script, "", "", ScriptRecordType.NATIVE_OBJECTS, new HashMap(), false);
   }

   protected ScriptObjectFactory createScriptObjectFactory(Stage.Context context) {
      return new JythonScriptObjectFactory(this.engine, context, this.scriptRecordType);
   }

   private static class JythonScriptObjectFactory extends ScriptObjectFactory {
      public JythonScriptObjectFactory(ScriptEngine scriptEngine, Stage.Context context, ScriptRecordType scriptRecordType) {
         super(scriptEngine, context, scriptRecordType);
      }

      public void putInMap(Object obj, Object key, Object value) {
         ((PyDictionary)obj).put(key, value);
      }

      public Object createMap(boolean isListMap) {
         return new PyDictionaryMapInfo(isListMap);
      }

      public Object createArray(List elements) {
         PyList list = new PyList();
         Iterator var3 = elements.iterator();

         while(var3.hasNext()) {
            Object element = var3.next();
            list.add(element);
         }

         return list;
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
         } else if (scriptObject instanceof BigInteger) {
            field = Field.create(((BigInteger)scriptObject).longValue());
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
         } else if (scriptObject instanceof ScriptObjectFactory.ScriptFileRef) {
            field = Field.create(this.getFileRefFromScriptFileRef((ScriptObjectFactory.ScriptFileRef)scriptObject));
         } else {
            field = ScriptTypedNullObject.getTypedNullFieldFromScript(scriptObject);
            if (field == null) {
               field = Field.create(scriptObject.toString());
            }
         }

         return field;
      }

      private static class PyDictionaryMapInfo extends PyDictionary implements ScriptObjectFactory.MapInfo {
         private final boolean isListMap;

         public PyDictionaryMapInfo(boolean isListMap) {
            super(new ConcurrentLinkedHashMap(), true);
            this.isListMap = isListMap;
         }

         public boolean isListMap() {
            return this.isListMap;
         }
      }

      private static class ConcurrentLinkedHashMap extends LinkedHashMap implements ConcurrentMap {
         private ConcurrentLinkedHashMap() {
         }

         public synchronized boolean containsValue(Object value) {
            return super.containsValue(value);
         }

         public synchronized Object get(Object key) {
            return super.get(key);
         }

         public synchronized void clear() {
            super.clear();
         }

         protected synchronized boolean removeEldestEntry(Map.Entry eldest) {
            return super.removeEldestEntry(eldest);
         }

         public synchronized int size() {
            return super.size();
         }

         public synchronized boolean isEmpty() {
            return super.isEmpty();
         }

         public synchronized boolean containsKey(Object key) {
            return super.containsKey(key);
         }

         public synchronized Object put(Object key, Object value) {
            return super.put(key, value);
         }

         public synchronized void putAll(Map m) {
            super.putAll(m);
         }

         public synchronized Object remove(Object key) {
            return super.remove(key);
         }

         public synchronized Object clone() {
            return super.clone();
         }

         public synchronized Set keySet() {
            return super.keySet();
         }

         public synchronized Collection values() {
            return super.values();
         }

         public synchronized Set entrySet() {
            return super.entrySet();
         }

         public synchronized boolean equals(Object o) {
            return super.equals(o);
         }

         public synchronized int hashCode() {
            return super.hashCode();
         }

         public synchronized String toString() {
            return super.toString();
         }

         public synchronized Object putIfAbsent(Object key, Object value) {
            return !this.containsKey(key) ? this.put(key, value) : this.get(key);
         }

         public synchronized boolean remove(Object key, Object value) {
            if (!this.containsKey(key)) {
               return false;
            } else if ((this.get(key) == null || !this.get(key).equals(value)) && (this.get(key) != null || value != null)) {
               return false;
            } else {
               this.remove(key);
               return true;
            }
         }

         public synchronized boolean replace(Object key, Object oldValue, Object newValue) {
            if (!this.containsKey(key)) {
               return false;
            } else if ((this.get(key) == null || !this.get(key).equals(oldValue)) && (this.get(key) != null || oldValue != null)) {
               return false;
            } else {
               this.put(key, newValue);
               return true;
            }
         }

         public synchronized Object replace(Object key, Object value) {
            return this.containsKey(key) ? this.put(key, value) : null;
         }

         // $FF: synthetic method
         ConcurrentLinkedHashMap(Object x0) {
            this();
         }
      }
   }
}
