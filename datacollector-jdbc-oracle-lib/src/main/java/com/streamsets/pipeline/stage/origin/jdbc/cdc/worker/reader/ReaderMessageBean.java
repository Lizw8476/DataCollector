package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.BeanLoadTechniqueValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.repository.BeanRepository;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.tuple.Pair;

public class ReaderMessageBean extends ReaderMessage {
   private Map data;

   public ReaderMessageBean() {
   }

   public ReaderMessageBean(BeanLoadTechniqueValues technique, int fields, boolean cache, BeanRepository repository) {
      this();
      this.load(technique, fields, cache, repository);
   }

   private void load(BeanLoadTechniqueValues technique, int fields, boolean cache, BeanRepository repository) {
      if (cache) {
         this.loadFromCache(repository);
      } else {
         this.loadFromScratch(technique, fields);
      }

   }

   private void loadFromCache(BeanRepository repository) {
      this.setData(repository.getCache());
   }

   private void loadFromScratch(BeanLoadTechniqueValues technique, int fields) {
      this.setData(new HashMap(fields));

      for(int i = 0; i < fields; ++i) {
         Pair pair = technique.get(i);
         this.getData().put((String)pair.getKey(), (String)pair.getValue());
      }

   }

   public Map getData() {
      return this.data;
   }

   public ReaderMessageBean setData(Map data) {
      this.data = data;
      return this;
   }
}
