package com.streamsets.pipeline.api.el;

import com.streamsets.pipeline.api.impl.Utils;

public abstract class ELEval {
   private static final ThreadLocal VARIABLES_IN_SCOPE_TL = new ThreadLocal();

   public abstract String getConfigName();

   public abstract ELVars createVariables();

   protected abstract Object evaluate(ELVars var1, String var2, Class var3) throws ELEvalException;

   public Object eval(ELVars vars, String el, Class returnType) throws ELEvalException {
      Utils.checkNotNull(vars, "vars");
      Utils.checkNotNull(el, "expression");
      Utils.checkNotNull(returnType, "returnType");
      VARIABLES_IN_SCOPE_TL.set(vars);

      Object var4;
      try {
         var4 = this.evaluate(vars, el, returnType);
      } finally {
         VARIABLES_IN_SCOPE_TL.set(null);
      }

      return var4;
   }

   public static ELVars getVariablesInScope() {
      return (ELVars)VARIABLES_IN_SCOPE_TL.get();
   }
}
