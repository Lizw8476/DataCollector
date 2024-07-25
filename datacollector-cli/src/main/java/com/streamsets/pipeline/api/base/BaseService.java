package com.streamsets.pipeline.api.base;

import com.streamsets.pipeline.api.service.Service;
import java.util.ArrayList;
import java.util.List;

public abstract class BaseService implements Service {
   private Service.Context context;

   public List init(Service.Context context) {
      this.context = context;
      return this.init();
   }

   protected List init() {
      return new ArrayList();
   }

   protected Service.Context getContext() {
      return this.context;
   }

   public void destroy() {
   }
}
