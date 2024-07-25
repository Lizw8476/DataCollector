package com.streamsets.pipeline.api;

public interface FieldBatch extends FieldOperator {
   boolean next();

   boolean hasNext();
}
