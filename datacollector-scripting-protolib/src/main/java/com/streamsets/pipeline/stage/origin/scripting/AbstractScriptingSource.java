package com.streamsets.pipeline.stage.origin.scripting;

import com.streamsets.datacollector.java.specifics.JavaVersionSpecifics;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.stage.origin.scripting.config.ScriptSourceConfigBean;
import com.streamsets.pipeline.stage.util.scripting.Errors;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.ScriptStageUtil;
import com.streamsets.pipeline.stage.util.scripting.ScriptingStageMetrics;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.script.Compilable;
import javax.script.CompiledScript;
import javax.script.ScriptEngine;
import javax.script.ScriptException;
import javax.script.SimpleBindings;
import org.slf4j.Logger;

public abstract class AbstractScriptingSource extends BasePushSource {
   private Logger log;
   private String scriptingEngineName;
   private String scriptConfigGroup;
   private final String script;
   private final Map params;
   private final int numThreads;
   private final int batchSize;
   private CompiledScript compiledScript;
   private ScriptObjectFactory scriptObjectFactory;
   protected ScriptEngine engine;

   public AbstractScriptingSource(Logger log, String scriptingEngineName, String scriptConfigGroup, String script, ScriptSourceConfigBean scriptConf) {
      this.log = log;
      this.scriptingEngineName = scriptingEngineName;
      this.scriptConfigGroup = scriptConfigGroup;
      this.script = script;
      this.batchSize = scriptConf.batchSize;
      this.numThreads = scriptConf.numThreads;
      this.params = scriptConf.params;
   }

   public int getNumberOfThreads() {
      return this.numThreads;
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

      try {
         this.engine = JavaVersionSpecifics.getCurrentVersionSpecifics().getScriptEngine(this.getClass().getClassLoader(), this.scriptingEngineName);
         if (this.engine == null) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(null, null, Errors.SCRIPTING_00, new Object[]{this.scriptingEngineName}));
         }
      } catch (Exception var4) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(null, null, Errors.SCRIPTING_01, new Object[]{this.scriptingEngineName, var4.toString(), var4}));
      }

      issues.addAll(this.validateEngine());
      if (!issues.isEmpty()) {
         return issues;
      } else {
         if (this.script.trim().isEmpty()) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(this.scriptConfigGroup, "script", Errors.SCRIPTING_02, new Object[0]));
         } else {
            try {
               this.compiledScript = ((Compilable)this.engine).compile(this.script);
            } catch (ScriptException var3) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(this.scriptConfigGroup, "script", Errors.SCRIPTING_03, new Object[]{var3.toString()}));
               this.log.error(Errors.SCRIPTING_03.getMessage(), var3.toString(), var3);
            }
         }

         return issues;
      }
   }

   protected List validateEngine() {
      return Collections.emptyList();
   }

   protected SimpleBindings createBindings(Map lastOffsets, int maxBatchSize) {
      SimpleBindings bindings = new SimpleBindings();
      ScriptingOriginBindings scriptingOriginBindings = new ScriptingOriginBindings(this.getScriptObjectFactory(), (PushSource.Context)this.getContext(), this.params, this.log, this.numThreads, Math.min(this.batchSize, maxBatchSize), lastOffsets);
      bindings.put("sdc", scriptingOriginBindings);
      return bindings;
   }

   private void runScript(SimpleBindings bindings) throws ScriptException {
      long startTime = System.currentTimeMillis();
      boolean var10 = false;

      try {
         var10 = true;
         this.compiledScript.eval(bindings);
         var10 = false;
      } finally {
         if (var10) {
            long finishTime = System.currentTimeMillis();
            ScriptingStageMetrics.setScriptExecutionTime(this.getContext(), finishTime - startTime);
         }
      }

      long finishTime = System.currentTimeMillis();
      ScriptingStageMetrics.setScriptExecutionTime(this.getContext(), finishTime - startTime);
   }

   public void produce(Map lastOffsets, int maxBatchSize) throws StageException {
      try {
         this.runScript(this.createBindings(lastOffsets, maxBatchSize));
      } catch (ScriptException var4) {
         throw new StageException(Errors.SCRIPTING_10, new Object[]{var4.toString()});
      }
   }

   public void destroy() {
      super.destroy();
      ScriptStageUtil.closeEngine(this.engine, this.getInfo(), this.log);
      this.engine = null;
   }
}
