package com.streamsets.pipeline.stage.webclient.common.pagination;

import java.util.Optional;

public class SinglePaginatorProvider implements PaginatorProvider {
   private final Paginator paginator;

   public SinglePaginatorProvider(Paginator paginator) {
      this.paginator = paginator;
   }

   public Paginator get(Optional inputRecord) {
      return this.paginator;
   }

   public Paginator addOrGet(Optional inputRecord) {
      return this.paginator;
   }

   public void remove(Optional inputRecord) {
   }
}
