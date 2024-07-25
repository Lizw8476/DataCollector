package com.streamsets.pipeline.api;

public interface FieldOperator extends RecordField {
   void replace(Field var1);

   void drop();
}
