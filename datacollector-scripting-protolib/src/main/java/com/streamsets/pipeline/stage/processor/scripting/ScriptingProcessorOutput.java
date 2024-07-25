package com.streamsets.pipeline.stage.processor.scripting;

import com.streamsets.pipeline.stage.util.scripting.ScriptRecord;

public interface ScriptingProcessorOutput {
   void write(ScriptRecord var1);
}
