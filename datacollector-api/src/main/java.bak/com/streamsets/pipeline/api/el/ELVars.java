package com.streamsets.pipeline.api.el;

public interface ELVars {
   Object getConstant(String var1);

   void addVariable(String var1, Object var2);

   void addContextVariable(String var1, Object var2);

   boolean hasVariable(String var1);

   Object getVariable(String var1);

   boolean hasContextVariable(String var1);

   Object getContextVariable(String var1);
}
