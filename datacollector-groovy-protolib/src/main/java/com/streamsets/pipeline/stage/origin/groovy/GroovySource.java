package com.streamsets.pipeline.stage.origin.groovy;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.origin.scripting.AbstractScriptingSource;
import com.streamsets.pipeline.stage.origin.scripting.config.ScriptSourceConfigBean;
import com.streamsets.pipeline.stage.processor.groovy.GroovyConstants;
import com.streamsets.pipeline.stage.processor.groovy.GroovyErrors;
import com.streamsets.pipeline.stage.processor.groovy.Groups;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import javax.script.ScriptEngine;
import javax.script.ScriptException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GroovySource extends AbstractScriptingSource {
   private static final Logger LOG = LoggerFactory.getLogger(GroovySource.class);
   private final ScriptRecordType scriptRecordType;
   static final String GROOVY_ENGINE = "groovy-sdc";

   public GroovySource(String script, ScriptSourceConfigBean scriptConf) {
      super(LOG, "groovy-sdc", "Groovy", script, scriptConf);
      this.scriptRecordType = scriptConf.scriptRecordType;
   }

   protected List validateEngine() {
      if (((PushSource.Context)this.getContext()).getConfiguration().get(GroovyConstants.SKIP_SECURITY_MANAGER_VALIDATION, GroovyConstants.DEFAULT_SKIP_SECURITY_MANAGER_VALIDATION) > 0) {
         return Collections.emptyList();
      } else {
         List issues = new LinkedList();
         String engineValidationScript = "sdc.log.debug(\"Validating Security Manager for Groovy Engine\")\nevent = sdc.createEvent(\"event\", 1)\nfor(e in sdc.pipelineParameters()) {\n}\n";

         try {
            this.engine.eval(engineValidationScript, this.createBindings(Collections.emptyMap(), 1));
         } catch (ScriptException var4) {
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.GROOVY.name(), "script", GroovyErrors.GROOVY_00, new Object[]{var4.getMessage(), var4}));
         }

         return issues;
      }
   }

   protected ScriptObjectFactory createScriptObjectFactory(Stage.Context context) {
      return new GroovyScriptObjectFactory(this.engine, context, this.scriptRecordType);
   }

   private static class GroovyScriptObjectFactory extends ScriptObjectFactory {
      public GroovyScriptObjectFactory(ScriptEngine scriptEngine, Stage.Context context, ScriptRecordType scriptRecordType) {
         super(scriptEngine, context, scriptRecordType);
      }
   }
}
