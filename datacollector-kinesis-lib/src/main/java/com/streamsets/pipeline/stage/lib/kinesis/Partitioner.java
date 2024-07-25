package com.streamsets.pipeline.stage.lib.kinesis;

public interface Partitioner {
   String partition(Object var1);
}
