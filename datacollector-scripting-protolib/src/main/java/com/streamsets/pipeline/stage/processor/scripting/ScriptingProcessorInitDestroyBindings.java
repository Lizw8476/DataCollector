package com.streamsets.pipeline.stage.processor.scripting;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.util.scripting.Errors;
import com.streamsets.pipeline.stage.util.scripting.NativeScriptRecord;
import com.streamsets.pipeline.stage.util.scripting.ScriptObjectFactory;
import com.streamsets.pipeline.stage.util.scripting.ScriptRecord;
import com.streamsets.pipeline.stage.util.scripting.ScriptingStageBindings;
import com.streamsets.pipeline.stage.util.scripting.SdcScriptRecord;
import java.util.Map;
import org.slf4j.Logger;

public class ScriptingProcessorInitDestroyBindings extends ScriptingStageBindings {
   public final Object state;
   private final ErrorRecordHandler errorRecordHandler;
   public final Err error;
   public final Processor.Context context;

   public ScriptingProcessorInitDestroyBindings(ScriptObjectFactory scriptObjectFactory, Processor.Context context, ErrorRecordHandler errorRecordHandler, Map userParams, Logger log, Object state) {
      super(scriptObjectFactory, context, userParams, log);
      this.context = context;
      this.state = state;
      this.errorRecordHandler = errorRecordHandler;
      this.error = new Err();
   }

   public void toEvent(ScriptRecord scriptRecord) throws StageException {
      Record record = null;
      if (scriptRecord instanceof SdcScriptRecord) {
         record = ((SdcScriptRecord)scriptRecord).sdcRecord;
      } else {
         record = ((NativeScriptRecord)scriptRecord).sdcRecord;
      }

      if (!(record instanceof EventRecord)) {
         this.log.error("Can't send normal record to event stream: {}", record);
         throw new StageException(Errors.SCRIPTING_07, new Object[]{record.getHeader().getSourceId()});
      } else {
         this.context.toEvent((EventRecord)this.scriptObjectFactory.getRecord(scriptRecord));
      }
   }

   public class Err {
      public void write(ScriptRecord scriptRecord, String errMsg) throws StageException {
         ScriptingProcessorInitDestroyBindings.this.errorRecordHandler.onError(new OnRecordErrorException(ScriptingProcessorInitDestroyBindings.this.scriptObjectFactory.getRecord(scriptRecord), Errors.SCRIPTING_04, new Object[]{errMsg}));
      }
   }
}
