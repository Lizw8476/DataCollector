package com.streamsets.pipeline.api.service;

import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import java.util.List;

public interface Service extends ProtoConfigurableEntity {
   List init(Context var1);

   void destroy();

   public interface Context extends ProtoConfigurableEntity.Context {
   }
}
