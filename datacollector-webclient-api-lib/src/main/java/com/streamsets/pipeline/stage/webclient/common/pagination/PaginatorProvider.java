package com.streamsets.pipeline.stage.webclient.common.pagination;

import java.util.Optional;

public interface PaginatorProvider {
   Paginator get(Optional var1);

   Paginator addOrGet(Optional var1);

   void remove(Optional var1);
}
