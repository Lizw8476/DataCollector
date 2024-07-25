package com.streamsets.pipeline.api.base;

import com.streamsets.pipeline.api.Stage;
import java.util.ArrayList;
import java.util.List;

public abstract class BaseStage implements Stage {
   private Stage.Info info;
   private Stage.Context context;
   private boolean requiresSuperInit;
   private boolean superInitCalled;

   public List init(Stage.Info info, Stage.Context context) {
      List issues = new ArrayList();
      this.info = info;
      this.context = context;
      issues.addAll(this.init());
      if (this.requiresSuperInit && !this.superInitCalled) {
         issues.add(context.createConfigIssue(null, null, Errors.API_20, new Object[0]));
      }

      return issues;
   }

   protected List init() {
      return new ArrayList();
   }

   void setRequiresSuperInit() {
      this.requiresSuperInit = true;
   }

   void setSuperInitCalled() {
      this.superInitCalled = true;
   }

   protected Stage.Info getInfo() {
      return this.info;
   }

   protected Stage.Context getContext() {
      return this.context;
   }

   public void destroy() {
   }
}
