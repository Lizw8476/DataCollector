package com.streamsets.pipeline.stage.processor.javascript;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.config.ScriptRecordType;
import javax.script.ScriptEngine;

public class ScriptObjectFactoryFactory {
   private ScriptObjectFactoryFactory() {
   }

   public static ScriptObjectFactory getScriptObjectFactory(ScriptEngine engine, Stage.Context context, ScriptRecordType scriptRecordType) {
      return new JavaScriptObjectFactory(engine, context, scriptRecordType);
   }
}
