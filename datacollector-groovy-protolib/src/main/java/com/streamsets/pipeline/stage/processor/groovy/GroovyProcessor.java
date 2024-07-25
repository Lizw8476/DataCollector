package com.streamsets.pipeline.stage.processor.groovy;

import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.processor.scripting.AbstractScriptingProcessor;
import com.streamsets.pipeline.stage.processor.scripting.ProcessingMode;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import javax.script.ScriptEngine;
import javax.script.ScriptException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GroovyProcessor extends AbstractScriptingProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(GroovyProcessor.class);
   static final String GROOVY_ENGINE = "groovy-sdc";
   static final String GROOVY_INDY_ENGINE = "groovy-sdc-indy";
   private final ScriptRecordType scriptRecordType;
   private final Boolean onScriptError;

   public GroovyProcessor(ProcessingMode processingMode, String script, String initScript, String destroyScript, String engineName, ScriptRecordType scriptRecordType, Map userParams, Boolean onScriptError) {
      super(LOG, engineName, Groups.GROOVY.name(), processingMode, script, initScript, destroyScript, userParams, onScriptError);
      this.scriptRecordType = scriptRecordType;
      this.onScriptError = onScriptError;
   }

   public GroovyProcessor(ProcessingMode processingMode, String script, String engineName, ScriptRecordType scriptRecordType, Boolean onScriptError) {
      this(processingMode, script, "", "", engineName, scriptRecordType, new HashMap(), onScriptError);
   }

   public GroovyProcessor(ProcessingMode processingMode, String script, String initScript, String destroyScript) {
      this(processingMode, script, initScript, destroyScript, "groovy-sdc", ScriptRecordType.NATIVE_OBJECTS, new HashMap(), false);
   }

   public GroovyProcessor(ProcessingMode processingMode, String script) {
      this(processingMode, script, "groovy-sdc", ScriptRecordType.NATIVE_OBJECTS, false);
   }

   protected ScriptObjectFactory createScriptObjectFactory(Stage.Context context) {
      return new GroovyScriptObjectFactory(this.engine, context, this.scriptRecordType);
   }

   protected List validateEngine() {
      if (((Processor.Context)this.getContext()).getConfiguration().get(GroovyConstants.SKIP_SECURITY_MANAGER_VALIDATION, GroovyConstants.DEFAULT_SKIP_SECURITY_MANAGER_VALIDATION) > 0) {
         return Collections.emptyList();
      } else {
         List issues = new LinkedList();
         String engineValidationScript = "sdc.log.debug(\"Validating Security Manager for Groovy Engine\")\nevent = sdcFunctions.createEvent(\"event\", 1)\nfor(e in sdcFunctions.pipelineParameters()) {\n}\n";

         try {
            this.engine.eval(engineValidationScript, this.createInitDestroyBindings());
         } catch (ScriptException var4) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.GROOVY.name(), "script", GroovyErrors.GROOVY_00, new Object[]{var4.getMessage(), var4}));
         }

         return issues;
      }
   }

   private static class GroovyScriptObjectFactory extends ScriptObjectFactory {
      public GroovyScriptObjectFactory(ScriptEngine engine, Stage.Context context, ScriptRecordType scriptRecordType) {
         super(engine, context, scriptRecordType);
      }
   }
}
