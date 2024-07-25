package com.streamsets.pipeline.stage.origin.scripting;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.util.scripting.Errors;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.ScriptRecord;
import com.streamsets.pipeline.stage.util.scripting.ScriptingStageBindings;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;

public class ScriptingOriginBindings extends ScriptingStageBindings {
   private final PushSource.Context context;
   public final int numThreads;
   public final int batchSize;
   public final Map lastOffsets;
   public ErrorRecordHandler errorRecordHandler;

   public ScriptingOriginBindings(ScriptObjectFactory scriptObjectFactory, PushSource.Context context, Map userParams, Logger log, int numThreads, int batchSize, Map lastOffsets) {
      super(scriptObjectFactory, context, userParams, log);
      this.context = context;
      this.numThreads = numThreads;
      this.batchSize = batchSize;
      this.lastOffsets = lastOffsets;
   }

   public PushSourceScriptBatch createBatch() {
      PushSourceScriptBatch curBatch = new PushSourceScriptBatch();
      this.errorRecordHandler = new DefaultErrorRecordHandler(this.context, curBatch.batchContext);
      return curBatch;
   }

   public void commitOffset(String entityName, String entityOffset) {
      this.context.commitOffset(entityName, entityOffset);
   }

   public final class PushSourceScriptBatch {
      private int size;
      private int errorCount;
      private int eventCount;
      private BatchContext batchContext;
      private String[] allLanes;

      private PushSourceScriptBatch() {
         this.size = 0;
         this.errorCount = 0;
         this.eventCount = 0;
         this.batchContext = ScriptingOriginBindings.this.context.startBatch();
         this.allLanes = (String[])this.batchContext.getBatchMaker().getLanes().toArray(new String[0]);
      }

      public int size() {
         return this.size;
      }

      public int errorCount() {
         return this.errorCount;
      }

      public int eventCount() {
         return this.eventCount;
      }

      public boolean process(String entityName, String entityOffset) {
         if (entityName == null) {
            entityName = "";
         }

         this.size = 0;
         this.errorCount = 0;
         this.eventCount = 0;
         return ScriptingOriginBindings.this.context.processBatch(this.batchContext, entityName, entityOffset);
      }

      public void add(ScriptRecord scriptRecord) {
         ++this.size;
         Record record = ScriptingOriginBindings.this.scriptObjectFactory.getRecord(scriptRecord);
         this.batchContext.getBatchMaker().addRecord(record, this.allLanes);
      }

      public void add(Collection scriptRecords) {
         Iterator var2 = scriptRecords.iterator();

         while(var2.hasNext()) {
            ScriptRecord scriptRecord = (ScriptRecord)var2.next();
            this.add(scriptRecord);
         }

      }

      public void add(ScriptRecord[] scriptRecords) {
         ScriptRecord[] var2 = scriptRecords;
         int var3 = scriptRecords.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            ScriptRecord scriptRecord = var2[var4];
            this.add(scriptRecord);
         }

      }

      public void addError(ScriptRecord scriptRecord, String errorMsg) {
         ++this.errorCount;
         Record record = ScriptingOriginBindings.this.scriptObjectFactory.getRecord(scriptRecord);
         ScriptingOriginBindings.this.errorRecordHandler.onError(Errors.SCRIPTING_04, new Object[]{errorMsg});
         this.batchContext.toError(record, errorMsg);
      }

      public void addEvent(ScriptRecord scriptRecord) {
         ++this.eventCount;
         Record record = ScriptingOriginBindings.this.scriptObjectFactory.getRecord(scriptRecord);
         EventRecord eventRecord = (EventRecord)record;
         this.batchContext.toEvent(eventRecord);
      }

      public List getSourceResponseRecords() {
         List records = this.batchContext.getSourceResponseRecords();
         List scriptRecords = new ArrayList();
         Iterator var3 = records.iterator();

         while(var3.hasNext()) {
            Record record = (Record)var3.next();
            scriptRecords.add(ScriptingOriginBindings.this.scriptObjectFactory.createScriptRecord(record));
         }

         return scriptRecords;
      }

      // $FF: synthetic method
      PushSourceScriptBatch(Object x1) {
         this();
      }
   }
}
