package com.streamsets.datacollector.restapi.rbean.lang;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.impl.Utils;

public abstract class BaseMsg <M extends BaseMsg> {
   private Type type;
   private ErrorCode code;
   private Object[] args;
   private String message;
   private boolean isException;

   protected BaseMsg(Type type, ErrorCode code, Object... args) {
      this.type = (Type)Preconditions.checkNotNull(type, "type cannot be NULL");
      this.code = (ErrorCode)Preconditions.checkNotNull(code, "code cannot be NULL");
      this.args = args;
   }

   public Type getType() {
      return this.type;
   }

   public String getCode() {
      return this.code.getCode();
   }

   public synchronized String getMessage() {
      if (this.message == null) {
         try {
            this.message = Utils.format(this.code.getMessage(), this.args);
         } catch (Exception var2) {
            this.setException();
            this.message = this.getType() + " : " + this.getCode() + " - [Error while generating the message: " + var2.toString() + "]";
         }
      }

      return this.message;
   }

   M setException() {
      this.isException = true;
      return (M) this;
   }

   public boolean isException() {
      return this.isException;
   }

   public String toString() {
      return this.getType() + " : " + this.getCode() + " - " + this.getMessage();
   }

   public static enum Type {
      ERROR,
      WARNING,
      NOTIFICATION;

      // $FF: synthetic method
      private static Type[] $values() {
         return new Type[]{ERROR, WARNING, NOTIFICATION};
      }
   }
}
