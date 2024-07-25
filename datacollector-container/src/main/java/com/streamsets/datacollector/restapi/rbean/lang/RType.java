package com.streamsets.datacollector.restapi.rbean.lang;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.google.common.base.Preconditions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public abstract class RType<R extends RType> {
   private static final List<BaseMsg> NO_MESSAGES = Collections.emptyList();
   private List<BaseMsg> messages;

   public RType() {
      this.messages = NO_MESSAGES;
   }

   public R addMessage(BaseMsg message) {
      Preconditions.checkNotNull(message, "message cannot be NULL");
      if (this.messages == NO_MESSAGES) {
         this.messages = new ArrayList();
      }

      this.messages.add(message);
      return (R) this;
   }

   protected R addMessages(List messages) {
      Preconditions.checkNotNull(messages, "messages cannot be NULL");
      Iterator var2 = messages.iterator();

      while(var2.hasNext()) {
         BaseMsg message = (BaseMsg)var2.next();
         this.addMessage(message);
      }

      return (R) this;
   }

   @JsonInclude(Include.NON_EMPTY)
   public List<BaseMsg> getMessages() {
      return this.messages;
   }

   public void clearMessages() {
      if (!this.messages.isEmpty()) {
         this.messages.clear();
      }

   }
}
