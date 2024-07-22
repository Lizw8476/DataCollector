package com.streamsets.pipeline.api.ext;

import com.streamsets.pipeline.api.Record;

public interface Sampler {
   boolean sample(Record var1);
}
