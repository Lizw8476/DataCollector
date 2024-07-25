package com.streamsets.pipeline.stage.origin.javascript;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.origin.scripting.AbstractScriptingSource;
import com.streamsets.pipeline.stage.origin.scripting.config.ScriptSourceConfigBean;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import javax.script.ScriptEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JavascriptSource extends AbstractScriptingSource {
   private static final Logger LOG = LoggerFactory.getLogger(JavascriptSource.class);
   private final ScriptRecordType scriptRecordType;
   public static final String JAVASCRIPT_ENGINE = "javascript";

   public JavascriptSource(String script, ScriptSourceConfigBean scriptConf) {
      super(LOG, "javascript", "Javascript", script, scriptConf);
      this.scriptRecordType = scriptConf.scriptRecordType;
   }

   protected ScriptObjectFactory createScriptObjectFactory(Stage.Context context) {
      return new JavascriptObjectFactory(this.engine, context, this.scriptRecordType);
   }

   private static class JavascriptObjectFactory extends ScriptObjectFactory {
      public JavascriptObjectFactory(ScriptEngine scriptEngine, Stage.Context context, ScriptRecordType scriptRecordType) {
         super(scriptEngine, context, scriptRecordType);
      }
   }
}
