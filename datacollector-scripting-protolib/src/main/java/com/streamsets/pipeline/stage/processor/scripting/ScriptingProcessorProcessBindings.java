package com.streamsets.pipeline.stage.processor.scripting;

import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

public class ScriptingProcessorProcessBindings extends ScriptingProcessorInitDestroyBindings {
   public final ScriptingProcessorOutput output;
   public final Object[] records;

   public ScriptingProcessorProcessBindings(ScriptObjectFactory scriptObjectFactory, Processor.Context context, ErrorRecordHandler errorRecordHandler, Map userParams, Logger log, Object state, ScriptingProcessorOutput output, @NotNull List records) {
      super(scriptObjectFactory, context, errorRecordHandler, userParams, log, state);
      this.output = output;
      this.records = records.toArray(new Object[0]);
   }
}
