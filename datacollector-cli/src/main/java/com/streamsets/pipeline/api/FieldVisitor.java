package com.streamsets.pipeline.api;

@FunctionalInterface
public interface FieldVisitor {
   void visit(RecordField var1) throws StageException;
}
