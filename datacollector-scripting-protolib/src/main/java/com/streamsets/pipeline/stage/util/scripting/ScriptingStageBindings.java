package com.streamsets.pipeline.stage.util.scripting;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;
import org.slf4j.Logger;

public abstract class ScriptingStageBindings {
   protected final ScriptObjectFactory scriptObjectFactory;
   protected final Stage.Context context;
   private static final TimedReentrantLock lock = new TimedReentrantLock();
   public final Map userParams;
   public final Logger log;
   public final Object NULL_BOOLEAN;
   public final Object NULL_CHAR;
   public final Object NULL_BYTE;
   public final Object NULL_SHORT;
   public final Object NULL_INTEGER;
   public final Object NULL_LONG;
   public final Object NULL_FLOAT;
   public final Object NULL_DOUBLE;
   public final Object NULL_DATE;
   public final Object NULL_DATETIME;
   public final Object NULL_TIME;
   public final Object NULL_DECIMAL;
   public final Object NULL_BYTE_ARRAY;
   public final Object NULL_STRING;
   public final Object NULL_LIST;
   public final Object NULL_MAP;

   public ScriptingStageBindings(ScriptObjectFactory scriptObjectFactory, Stage.Context context, Map userParams, Logger log) {
      this.NULL_BOOLEAN = ScriptTypedNullObject.NULL_BOOLEAN;
      this.NULL_CHAR = ScriptTypedNullObject.NULL_CHAR;
      this.NULL_BYTE = ScriptTypedNullObject.NULL_BYTE;
      this.NULL_SHORT = ScriptTypedNullObject.NULL_SHORT;
      this.NULL_INTEGER = ScriptTypedNullObject.NULL_INTEGER;
      this.NULL_LONG = ScriptTypedNullObject.NULL_LONG;
      this.NULL_FLOAT = ScriptTypedNullObject.NULL_FLOAT;
      this.NULL_DOUBLE = ScriptTypedNullObject.NULL_DOUBLE;
      this.NULL_DATE = ScriptTypedNullObject.NULL_DATE;
      this.NULL_DATETIME = ScriptTypedNullObject.NULL_DATETIME;
      this.NULL_TIME = ScriptTypedNullObject.NULL_TIME;
      this.NULL_DECIMAL = ScriptTypedNullObject.NULL_DECIMAL;
      this.NULL_BYTE_ARRAY = ScriptTypedNullObject.NULL_BYTE_ARRAY;
      this.NULL_STRING = ScriptTypedNullObject.NULL_STRING;
      this.NULL_LIST = ScriptTypedNullObject.NULL_LIST;
      this.NULL_MAP = ScriptTypedNullObject.NULL_MAP;
      this.scriptObjectFactory = scriptObjectFactory;
      this.context = context;
      this.userParams = userParams;
      this.log = log;
   }

   public ScriptRecord createRecord(String recordSourceId) {
      return this.scriptObjectFactory.createScriptRecord(this.context.createRecord(recordSourceId));
   }

   public ScriptRecord createEvent(String type, int version) {
      String recordSourceId = Utils.format("event:{}:{}:{}", new Object[]{type, version, System.currentTimeMillis()});
      EventRecord eventRecord = this.context.createEventRecord(type, version, recordSourceId);
      ScriptRecord scriptRecord = this.scriptObjectFactory.createScriptRecord(eventRecord);
      return scriptRecord;
   }

   public boolean isPreview() {
      return this.context.isPreview();
   }

   public boolean isStopped() {
      return this.context.isStopped();
   }

   public Map pipelineParameters() {
      return this.context.getPipelineConstants();
   }

   public Object createMap(boolean listMap) {
      return this.scriptObjectFactory.createMap(listMap);
   }

   public Object getFieldNull(ScriptRecord scriptRecord, String fieldPath) {
      return ScriptTypedNullObject.getFieldNull(this.scriptObjectFactory.getRecord(scriptRecord), fieldPath);
   }

   public void importLock() {
      ScriptingStageMetrics.setLockStatusWaitingForLock(this.context);
      long timeForLock = lock.timeLock();
      ScriptingStageMetrics.setLockStatusLocked(this.context, timeForLock);
   }

   public void importUnlock() {
      long timeLocked = lock.timeUnlock();
      ScriptingStageMetrics.setLockStatusUnlocked(this.context, timeLocked);
   }
}
