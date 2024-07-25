package com.streamsets.pipeline.stage.webclient.service.loader;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.service.adapter.WebClientAdapter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;
import org.apache.commons.lang3.StringUtils;

public class WebClientAdapterLoader {
   public static WebClientAdapter adapter() {
      List webClientAdapterList = new ArrayList();
      ServiceLoader loader = ServiceLoader.load(WebClientAdapter.class);
      Objects.requireNonNull(webClientAdapterList);
      loader.forEach(webClientAdapterList::add);
      if (webClientAdapterList.isEmpty()) {
         throw new StageException(WebClientError.WEB_CLIENT_LOAD_0000, new Object[0]);
      } else if (webClientAdapterList.size() > 1) {
         throw new StageException(WebClientError.WEB_CLIENT_LOAD_0001, new Object[]{StringUtils.join(webClientAdapterList, " - ")});
      } else {
         return (WebClientAdapter)webClientAdapterList.stream().findFirst().get();
      }
   }
}
