package com.streamsets.pipeline.stage.webclient.common.pagination.link;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.WebClientHeaders;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;

public class LinkInHeaderPaginator extends LinkPaginator {
   public LinkInHeaderPaginator(WebClientRealm realm) {
      super(realm);
   }

   public void paginateLinkInHeaders(WebClientHeaders headers) {
      if (!this.isStopped()) {
         this.extract(headers).stream().map(this::assemble).forEach(this::enqueue);
      }

   }

   public void paginateLinkInBody(Record record) {
      this.evaluate(record);
   }

   public List extract(WebClientHeaders headers) {
      Map headerMap = headers.getMap();
      String headerName = this.getRealm().getConfiguration().response().nextPageLinkHeader();
      if (!headerMap.containsKey(headerName)) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0046, new Object[]{headerName, headers});
      } else {
         List pages = new ArrayList();
         List nextLinks = (List)headerMap.get(headerName);
         if (nextLinks.isEmpty()) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0046, new Object[]{headerName});
         } else {
            Iterator var6 = nextLinks.iterator();

            while(var6.hasNext()) {
               String page = (String)var6.next();
               if (this.continues(page)) {
                  pages.add(page);
               }
            }

            return pages;
         }
      }
   }

   private boolean continues(String field) {
      return !StringUtils.isBlank(field.strip());
   }
}
