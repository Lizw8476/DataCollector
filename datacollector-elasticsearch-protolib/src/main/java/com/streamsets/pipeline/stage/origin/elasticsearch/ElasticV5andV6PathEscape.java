package com.streamsets.pipeline.stage.origin.elasticsearch;

import java.net.URISyntaxException;

public class ElasticV5andV6PathEscape extends DefaultPathEscape {
   public String escape(String path) throws URISyntaxException {
      String result = super.escape(path);
      return result.replaceAll("\\+", "%2B");
   }
}
