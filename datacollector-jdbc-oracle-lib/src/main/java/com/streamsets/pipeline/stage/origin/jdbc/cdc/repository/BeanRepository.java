package com.streamsets.pipeline.stage.origin.jdbc.cdc.repository;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.BeanLoadTechniqueValues;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.tuple.Pair;

public class BeanRepository {
   private final BeanLoadTechniqueValues technique;
   private final int fields;
   private final Map cache = new HashMap();

   public BeanRepository(BeanLoadTechniqueValues technique, int fields) {
      this.technique = technique;
      this.fields = fields;
      this.setupCache();
   }

   public void setupCache() {
      for(int i = 0; i < this.fields; ++i) {
         Pair pair = this.technique.get(i);
         this.getCache().put((String)pair.getKey(), (String)pair.getValue());
      }

   }

   public BeanLoadTechniqueValues getTechnique() {
      return this.technique;
   }

   public int getFields() {
      return this.fields;
   }

   public Map getCache() {
      return this.cache;
   }
}
