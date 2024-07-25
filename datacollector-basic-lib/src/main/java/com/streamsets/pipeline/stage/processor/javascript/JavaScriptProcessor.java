package com.streamsets.pipeline.stage.processor.javascript;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.processor.scripting.AbstractScriptingProcessor;
import com.streamsets.pipeline.stage.processor.scripting.ProcessingMode;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JavaScriptProcessor extends AbstractScriptingProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(JavaScriptProcessor.class);
   public static final String JAVASCRIPT_ENGINE = "javascript";
   private final ScriptRecordType scriptRecordType;
   private final Boolean onScriptError;

   public JavaScriptProcessor(ProcessingMode processingMode, String script, String initScript, String destroyScript, ScriptRecordType scriptRecordType, Map userParams, Boolean onScriptError) {
      super(LOG, "javascript", Groups.JAVASCRIPT.name(), processingMode, script, initScript, destroyScript, userParams, onScriptError);
      this.scriptRecordType = scriptRecordType;
      this.onScriptError = onScriptError;
   }

   public JavaScriptProcessor(ProcessingMode processingMode, String script) {
      this(processingMode, script, "", "", ScriptRecordType.NATIVE_OBJECTS, new HashMap(), false);
   }

   protected ScriptObjectFactory createScriptObjectFactory(Stage.Context context) {
      return ScriptObjectFactoryFactory.getScriptObjectFactory(this.engine, context, this.scriptRecordType);
   }
}
