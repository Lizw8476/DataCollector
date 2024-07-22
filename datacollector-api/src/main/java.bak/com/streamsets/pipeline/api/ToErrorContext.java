package com.streamsets.pipeline.api;

public interface ToErrorContext {
   void toError(Record var1, Exception var2);

   void toError(Record var1, String var2);

   void toError(Record var1, ErrorCode var2, Object... var3);
}
