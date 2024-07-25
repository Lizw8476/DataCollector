package com.streamsets.pipeline.stage.origin.elasticsearch;

import com.streamsets.pipeline.lib.elasticsearch.PathEscape;
import java.net.URI;
import java.net.URISyntaxException;

public class DefaultPathEscape implements PathEscape {
   public String escape(String path) throws URISyntaxException {
      URI uri = new URI(null, null, null, -1, path, null, null);
      return uri.getRawPath();
   }
}
