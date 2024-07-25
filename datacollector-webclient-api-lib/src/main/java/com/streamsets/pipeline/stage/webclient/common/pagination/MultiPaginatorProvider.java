package com.streamsets.pipeline.stage.webclient.common.pagination;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class MultiPaginatorProvider implements PaginatorProvider {
   private WebClientRealm realm;
   private Map paginatorMap;

   public MultiPaginatorProvider(WebClientRealm realm) {
      this.realm = realm;
      this.paginatorMap = new ConcurrentHashMap();
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public Map getPaginatorMap() {
      return this.paginatorMap;
   }

   private static String id(Record record) {
      return record.getHeader().getTrackingId();
   }

   public Paginator get(Optional inputRecord) {
      if (inputRecord.isEmpty()) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0064, new Object[0]);
      } else {
         String id = id((Record)inputRecord.get());
         if (!this.paginatorMap.containsKey(id)) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0063, new Object[]{id((Record)inputRecord.get())});
         } else {
            return (Paginator)this.paginatorMap.get(id);
         }
      }
   }

   public Paginator addOrGet(Optional inputRecord) {
      if (inputRecord.isEmpty()) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0064, new Object[0]);
      } else {
         String id = id((Record)inputRecord.get());
         if (this.paginatorMap.containsKey(id)) {
            return (Paginator)this.paginatorMap.get(id);
         } else {
            Paginator paginator = PaginatorFactory.build(this.getRealm());
            this.paginatorMap.put(id, paginator);
            return paginator;
         }
      }
   }

   public void remove(Optional inputRecord) {
      if (inputRecord.isPresent()) {
         String id = id((Record)inputRecord.get());
         this.paginatorMap.remove(id);
      }

   }
}
