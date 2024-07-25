package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import java.util.Optional;

@GenerateResourceBundle
public enum HttpRequestMethodValues implements Label {
   Get("GET", false),
   Post("POST", true),
   Put("PUT", true),
   Delete("DELETE", true),
   Head("HEAD", false),
   Patch("PATCH", true),
   Expression("Expression...", true);

   private final String label;
   private final boolean hasBody;
   private static String expression;
   private static ELEval expressionEval;
   private static ELVars expressionVars;

   private HttpRequestMethodValues(String label, boolean hasBody) {
      this.label = label;
      this.hasBody = hasBody;
   }

   public String getLabel() {
      return this.label;
   }

   public boolean hasBody() {
      return this.hasBody;
   }

   public synchronized HttpRequestMethodValues evaluateMethod(WebClientRealm realm, Optional record) {
      HttpRequestMethodValues method = this;
      if (this.equals(Expression)) {
         this.initExpressionEval(realm);

         try {
            realm.getRecordELLock().lock();
            if (record.isPresent()) {
               RecordEL.setRecordInContext(expressionVars, (Record)record.get());
            }

            String methodName = (String)expressionEval.eval(expressionVars, expression, String.class);
            method = fromString(methodName);
         } finally {
            realm.getRecordELLock().unlock();
         }
      }

      return method;
   }

   public void initExpressionEval(WebClientRealm realm) {
      if (expression == null) {
         expression = realm.getConfiguration().request().methodExpression();
      }

      if (expressionEval == null) {
         expressionEval = realm.getContext().createELEval("Expression Evaluator", new Class[]{RecordEL.class});
      }

      if (expressionVars == null) {
         expressionVars = realm.getContext().createELVars();
      }

   }

   public static HttpRequestMethodValues fromString(String method) {
      HttpRequestMethodValues[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         HttpRequestMethodValues value = var1[var3];
         if (!value.equals(Expression) && value.getLabel().equalsIgnoreCase(method)) {
            return value;
         }
      }

      throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0051, new Object[]{method});
   }

   // $FF: synthetic method
   private static HttpRequestMethodValues[] $values() {
      return new HttpRequestMethodValues[]{Get, Post, Put, Delete, Head, Patch, Expression};
   }
}
