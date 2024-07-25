package com.streamsets.pipeline.stage.origin.kinesis;

import com.amazonaws.services.kinesis.clientlibrary.lib.worker.InitialPositionInStream;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class InitialPositionInStreamChooserValues extends BaseEnumChooserValues {
   public InitialPositionInStreamChooserValues() {
      super(InitialPositionInStream.values());
   }
}
