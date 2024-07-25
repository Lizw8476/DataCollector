package com.streamsets.pipeline.stage.processor.scripting;

import com.streamsets.datacollector.java.specifics.JavaVersionSpecifics;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.util.scripting.DeprecatedBindings;
import com.streamsets.pipeline.stage.util.scripting.Errors;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.ScriptRecord;
import com.streamsets.pipeline.stage.util.scripting.ScriptStageUtil;
import com.streamsets.pipeline.stage.util.scripting.ScriptingStageMetrics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.ScriptEngine;
import javax.script.ScriptException;
import javax.script.SimpleBindings;
import org.slf4j.Logger;

public abstract class AbstractScriptingProcessor extends SingleLaneProcessor {
   private final Logger log;
   private final String scriptingEngineName;
   private final String scriptConfigGroup;
   private final ProcessingMode processingMode;
   private final String script;
   private final String initScript;
   private final String destroyScript;
   private Object state;
   private CompiledScript compiledScript;
   private ScriptObjectFactory scriptObjectFactory;
   private ErrorRecordHandler errorRecordHandler;
   private List records;
   protected ScriptEngine engine;
   public final Map userParams;
   public final Boolean onScriptError;
   public ConcurrentHashMap unwarnedDeprecatedMappings;

   public AbstractScriptingProcessor(Logger log, String scriptingEngineName, String scriptConfigGroup, ProcessingMode processingMode, String script, String initScript, String destroyScript, Map userParams, Boolean onScriptError) {
      this.unwarnedDeprecatedMappings = new ConcurrentHashMap(DeprecatedBindings.allDeprecatedMappings);
      this.log = log;
      this.scriptingEngineName = scriptingEngineName;
      this.scriptConfigGroup = scriptConfigGroup;
      this.processingMode = processingMode;
      this.script = script;
      this.initScript = initScript;
      this.destroyScript = destroyScript;
      this.userParams = userParams;
      this.records = new ArrayList();
      this.onScriptError = onScriptError;
   }

   private ScriptObjectFactory getScriptObjectFactory() {
      if (this.scriptObjectFactory == null) {
         this.scriptObjectFactory = this.createScriptObjectFactory(this.getContext());
      }

      return this.scriptObjectFactory;
   }

   protected abstract ScriptObjectFactory createScriptObjectFactory(Stage.Context var1);

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      this.state = this.getScriptObjectFactory().createMap(false);
      this.unwarnedDeprecatedMappings = new ConcurrentHashMap(DeprecatedBindings.allDeprecatedMappings);

      try {
         this.engine = JavaVersionSpecifics.getCurrentVersionSpecifics().getScriptEngine(this.getClass().getClassLoader(), this.scriptingEngineName);
         if (this.engine == null) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(null, null, Errors.SCRIPTING_00, new Object[]{this.scriptingEngineName}));
         }
      } catch (Exception var5) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(null, null, Errors.SCRIPTING_01, new Object[]{this.scriptingEngineName, var5.toString(), var5}));
      }

      issues.addAll(this.validateEngine());
      if (!issues.isEmpty()) {
         return issues;
      } else {
         if (this.script.trim().isEmpty()) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(this.scriptConfigGroup, "script", Errors.SCRIPTING_02, new Object[0]));
         } else {
            try {
               this.compiledScript = ((Compilable)this.engine).compile(this.script);
            } catch (ScriptException var4) {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(this.scriptConfigGroup, "script", Errors.SCRIPTING_03, new Object[]{var4.toString()}));
               this.log.error(Errors.SCRIPTING_03.getMessage(), var4.toString(), var4);
            }
         }

         try {
            this.engine.eval(this.initScript, this.createInitDestroyBindings());
         } catch (ScriptException var3) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(this.scriptConfigGroup, "initScript", Errors.SCRIPTING_08, new Object[]{var3.toString(), var3}));
         }

         return issues;
      }
   }

   protected List validateEngine() {
      return Collections.emptyList();
   }

   public void destroy() {
      try {
         if (this.engine != null) {
            this.engine.eval(this.destroyScript, this.createInitDestroyBindings());
         }
      } catch (ScriptException var2) {
         this.log.error(Errors.SCRIPTING_09.getMessage(), var2.toString(), var2);
      }

      ScriptStageUtil.closeEngine(this.engine, this.getInfo(), this.log);
      this.engine = null;
      super.destroy();
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      ScriptingProcessorOutput out = (scriptRecord) -> {
         singleLaneBatchMaker.addRecord(this.getScriptObjectFactory().getRecord(scriptRecord));
      };
      this.records.clear();
      switch (this.processingMode) {
         case RECORD:
            this.runRecord(batch, out);
            break;
         case BATCH:
            this.runBatch(batch, out);
            break;
         default:
            throw new IllegalStateException(Utils.format("Unknown Processing Mode: '{}'", new Object[]{this.processingMode}));
      }

   }

   private void runRecord(Batch batch, ScriptingProcessorOutput out) throws StageException {
      this.records.add(null);
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         this.records.set(0, this.getScriptObjectFactory().createScriptRecord(record));
         this.runScript(this.records, out);
      }

   }

   private void runBatch(Batch batch, ScriptingProcessorOutput out) throws StageException {
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         this.records.add(this.getScriptObjectFactory().createScriptRecord(record));
      }

      this.runScript(this.records, out);
   }

   private void runScript(List records, ScriptingProcessorOutput out) throws StageException {
      long startTime = System.currentTimeMillis();
      long finishTime = 0L;

      try {
         this.runScript(this.createProcessBindings(records, out));
         finishTime = System.currentTimeMillis();
      } catch (ScriptException var11) {
         finishTime = System.currentTimeMillis();
         switch (this.processingMode) {
            case RECORD:
               this.errorRecordHandler.onError(new OnRecordErrorException(this.getScriptObjectFactory().getRecord((ScriptRecord)records.get(0)), Errors.SCRIPTING_05, new Object[]{var11.toString(), var11}));
               break;
            case BATCH:
               if (!this.onScriptError) {
                  throw new StageException(Errors.SCRIPTING_06, new Object[]{var11.toString(), var11});
               }

               this.errorRecordHandler.onError(new OnRecordErrorException(this.getScriptObjectFactory().getRecord((ScriptRecord)records.get(0)), Errors.SCRIPTING_06, new Object[]{var11.toString(), var11}));
            default:
               throw new IllegalStateException(Utils.format("Unknown OnError value '{}'", new Object[]{((Processor.Context)this.getContext()).getOnErrorRecord(), var11}));
         }
      } finally {
         ScriptingStageMetrics.setScriptExecutionTime(this.getContext(), finishTime - startTime);
      }

   }

   /** @deprecated */
   @Deprecated
   private void addDeprecatedInitDestroyBindings(DeprecatedBindings bindings, ScriptingProcessorInitDestroyBindings spb) {
      bindings.put("error", spb.error);
      bindings.put("log", spb.log);
      bindings.put("state", spb.state);
      bindings.put("sdcFunctions", new SdcFunctions(spb));
      bindings.put("NULL_BOOLEAN", spb.NULL_BOOLEAN);
      bindings.put("NULL_CHAR", spb.NULL_CHAR);
      bindings.put("NULL_BYTE", spb.NULL_BYTE);
      bindings.put("NULL_SHORT", spb.NULL_SHORT);
      bindings.put("NULL_INTEGER", spb.NULL_INTEGER);
      bindings.put("NULL_LONG", spb.NULL_LONG);
      bindings.put("NULL_FLOAT", spb.NULL_FLOAT);
      bindings.put("NULL_DOUBLE", spb.NULL_DOUBLE);
      bindings.put("NULL_DATE", spb.NULL_DATE);
      bindings.put("NULL_DATETIME", spb.NULL_DATETIME);
      bindings.put("NULL_TIME", spb.NULL_TIME);
      bindings.put("NULL_DECIMAL", spb.NULL_DECIMAL);
      bindings.put("NULL_BYTE_ARRAY", spb.NULL_BYTE_ARRAY);
      bindings.put("NULL_STRING", spb.NULL_STRING);
      bindings.put("NULL_LIST", spb.NULL_LIST);
      bindings.put("NULL_MAP", spb.NULL_MAP);
   }

   /** @deprecated */
   @Deprecated
   private void addDeprecatedProcessBindings(DeprecatedBindings bindings, ScriptingProcessorProcessBindings spb) {
      this.addDeprecatedInitDestroyBindings(bindings, spb);
      bindings.put("records", spb.records);
      bindings.put("output", spb.output);
   }

   protected SimpleBindings createInitDestroyBindings() {
      DeprecatedBindings bindings = new DeprecatedBindings(this.log, this.unwarnedDeprecatedMappings);
      ScriptingProcessorInitDestroyBindings spb = new ScriptingProcessorInitDestroyBindings(this.scriptObjectFactory, (Processor.Context)this.getContext(), this.errorRecordHandler, this.userParams, this.log, this.state);
      bindings.put("sdc", spb);
      this.addDeprecatedInitDestroyBindings(bindings, spb);
      return bindings;
   }

   private SimpleBindings createProcessBindings(List records, ScriptingProcessorOutput out) {
      DeprecatedBindings bindings = new DeprecatedBindings(this.log, this.unwarnedDeprecatedMappings);
      ScriptingProcessorProcessBindings spb = new ScriptingProcessorProcessBindings(this.scriptObjectFactory, (Processor.Context)this.getContext(), this.errorRecordHandler, this.userParams, this.log, this.state, out, records);
      bindings.put("sdc", spb);
      this.addDeprecatedProcessBindings(bindings, spb);
      return bindings;
   }

   private void runScript(SimpleBindings bindings) throws ScriptException {
      this.compiledScript.eval(bindings);
   }

   public List getScriptRecords() {
      return this.records;
   }

   /** @deprecated */
   @Deprecated
   public class SdcFunctions {
      private final ScriptingProcessorInitDestroyBindings spb;

      public SdcFunctions(ScriptingProcessorInitDestroyBindings spb) {
         this.spb = spb;
      }

      public ScriptRecord createRecord(String recordSourceId) {
         return this.spb.createRecord(recordSourceId);
      }

      public ScriptRecord createEvent(String type, int version) {
         return this.spb.createEvent(type, version);
      }

      public void toEvent(ScriptRecord event) throws StageException {
         this.spb.toEvent(event);
      }

      public boolean isPreview() {
         return this.spb.isPreview();
      }

      public boolean isStopped() {
         return this.spb.isStopped();
      }

      public Map pipelineParameters() {
         return this.spb.pipelineParameters();
      }

      public Object createMap(boolean listMap) {
         return this.spb.createMap(listMap);
      }

      public Object getFieldNull(ScriptRecord scriptRecord, String fieldPath) {
         return this.spb.getFieldNull(scriptRecord, fieldPath);
      }
   }
}
