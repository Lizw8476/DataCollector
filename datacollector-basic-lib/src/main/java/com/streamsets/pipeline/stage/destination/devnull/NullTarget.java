package com.streamsets.pipeline.stage.destination.devnull;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseTarget;

public class NullTarget extends BaseTarget {
   public void write(Batch batch) throws StageException {
   }
}
