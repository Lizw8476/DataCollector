package com.streamsets.pipeline.stage.webclient.common.pagination;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.pagination.increment.OffsetPaginator;
import com.streamsets.pipeline.stage.webclient.common.pagination.increment.PagePaginator;
import com.streamsets.pipeline.stage.webclient.common.pagination.link.LinkInBodyPaginator;
import com.streamsets.pipeline.stage.webclient.common.pagination.link.LinkInHeaderPaginator;

public class PaginatorFactory {
   private PaginatorFactory() {
   }

   public static Paginator build(WebClientRealm realm) {
      Object var10000;
      switch (realm.getConfiguration().response().paginationMode()) {
         case LinkInBody:
            var10000 = new LinkInBodyPaginator(realm);
            break;
         case LinkInHeader:
            var10000 = new LinkInHeaderPaginator(realm);
            break;
         case Offset:
            var10000 = new OffsetPaginator(realm);
            break;
         case Page:
            var10000 = new PagePaginator(realm);
            break;
         case None:
            var10000 = new NoopPaginator(realm);
            break;
         default:
            throw new IncompatibleClassChangeError();
      }

      return (Paginator)var10000;
   }
}
