package com.streamsets.pipeline.stage.util.scripting;

import com.streamsets.pipeline.api.Record;

public class SdcScriptRecord extends ScriptRecord {
   public final Record sdcRecord;

   SdcScriptRecord(Record record) {
      this.sdcRecord = record;
   }
}
